package com.example.evchargermanager.data.kuksa

import android.util.Log
import com.example.evchargermanager.data.cache.ChargeSessionTracker
import com.example.evchargermanager.data.mapper.toChargeSession
import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.domain.model.ChargeSession
import com.example.evchargermanager.domain.repository.VehicleEnergyRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import org.eclipse.kuksa.proto.v2.Types

private const val TAG = "KuksaVehicleEnergyRepo"

/**
 * VehicleEnergyRepository cu date din KUKSA Databroker.
 *
 * [scope] trebuie sa traiasca cat aplicatia si sa fie single-threaded (Dispatchers.Main),
 * pentru ca ChargeSessionTracker nu e sincronizat.
 */
class KuksaVehicleEnergyRepository(
    private val broker: KuksaDataBroker,
    scope: CoroutineScope,
) : VehicleEnergyRepository {

    private val tracker = ChargeSessionTracker()

    // VSS are o singura ora de pornire (Timer.Time), nu zile ale saptamanii,
    // asa ca programarea completa se pastreaza in aplicatie (doar in memorie, deocamdata).
    private val schedule = MutableStateFlow(ChargeSchedule.Default)

    private val charging: Flow<ChargeSession> =
        broker.observe(VssSignals.OBSERVED)
            .map { values -> ChargingReading.from(values) }
            // Pana sosesc primele valori, ecranul ramane cum era.
            .filter { it.hasData }
            .map { reading ->
                val (status, session) = tracker.update(reading)
                reading.toChargeSession(status, session)
            }
            .distinctUntilChanged()
            .shareIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)

    override fun observeCharging(): Flow<ChargeSession> = charging

    override fun observeSchedule(): Flow<ChargeSchedule> = schedule.asStateFlow()

    // Ecranul se schimba doar cand masina confirma (prin valorile publicate),
    // deci o comanda refuzata lasa pe ecran valoarea veche.

    override suspend fun startCharging() {
        command(VssSignals.START_STOP, stringValue("START"))
    }

    override suspend fun stopCharging() {
        tracker.onStopRequested()
        command(VssSignals.START_STOP, stringValue("STOP"))
    }

    /**
     * Doar pentru demo (long-press pe ecran): cere masinii sa opreasca incarcarea, dar fara
     * sa anunte trackerul ca e oprirea utilizatorului. Oprirea apare deci ca INTERRUPTED,
     * iar cablul ramane conectat, ca Retry sa poata porni incarcarea din nou.
     */
    suspend fun simulateInterruption() {
        command(VssSignals.START_STOP, stringValue("STOP"))
    }

    override suspend fun setChargeLimit(limitPercent: Int) {
        command(VssSignals.CHARGE_LIMIT, uint32Value(limitPercent.coerceIn(0, 100)))
    }

    override suspend fun setSchedule(schedule: ChargeSchedule) {
        this.schedule.value = schedule

        val nextStart = if (schedule.enabled) schedule.nextStart() else null
        if (nextStart == null) {
            command(VssSignals.TIMER_MODE, stringValue("INACTIVE"))
        } else {
            command(VssSignals.TIMER_TIME, stringValue(DateTimeFormatter.ISO_INSTANT.format(nextStart)))
            command(VssSignals.TIMER_MODE, stringValue("START_TIME"))
        }
    }

    private suspend fun command(path: String, value: Types.Value) {
        if (!broker.actuate(path, value)) {
            Log.w(TAG, "Masina nu a acceptat comanda pentru $path")
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val DAYS_IN_WEEK = 7L
    }

    /** Urmatorul moment din zilele alese, la ora aleasa, in ora locala. Null daca nu e aleasa nicio zi. */
    private fun ChargeSchedule.nextStart(
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Instant? {
        val today = LocalDate.now(zone)
        return (0..DAYS_IN_WEEK)
            .map { today.plusDays(it) }
            .filter { it.dayOfWeek in days }
            .map { it.atTime(startTime).atZone(zone).toInstant() }
            .firstOrNull { it.isAfter(now) }
    }
}
