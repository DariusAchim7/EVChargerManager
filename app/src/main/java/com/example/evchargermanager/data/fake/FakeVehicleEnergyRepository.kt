package com.example.evchargermanager.data.fake

import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.domain.model.ChargeSession
import com.example.evchargermanager.domain.model.ChargingStatus
import com.example.evchargermanager.domain.repository.VehicleEnergyRepository
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Masina simulata, pentru emulator si teste: simuleaza o sesiune de incarcare ca POC-ul
 * sa fie "viu" fara date reale. Cand legam aplicatia la masina (sau la KUKSA),
 * se inlocuieste doar aceasta clasa, in AppContainer; restul aplicatiei ramane neschimbat.
 *
 * Simularea ruleaza in [scope], deci continua cat timp traieste aplicatia, indiferent de ecran.
 * [scope] trebuie sa fie single-threaded (ex. Dispatchers.Main), pentru ca starea nu e sincronizata.
 */
class FakeVehicleEnergyRepository(
    private val scope: CoroutineScope,
) : VehicleEnergyRepository {

    private val state = MutableStateFlow(
        ChargeSession(
            status = ChargingStatus.CHARGING,
            batteryPercent = 62,
            chargeLimitPercent = 80,
            minutesRemaining = 34,
            chargingPowerKw = 125,
            energyAddedKwh = 28,
            estimatedRangeKm = 310,
            startedAt = LocalTime.of(9, 50),
            durationMinutes = 34,
            averagePowerKw = 122,
        )
    )

    // Programarea se pastreaza si se afiseaza, dar simulatorul nu porneste incarcarea la ora programata.
    private val schedule = MutableStateFlow(ChargeSchedule.Default)

    // Valorile exacte ale simularii. In stare ajung rotunjite.
    private var batteryPercent = 62f
    private var energyAddedKwh = 28f
    private var sessionMinutes = 34f
    private var averagePowerKw = 122f

    private var simulationJob: Job? = null

    init {
        launchSimulation()
    }

    override fun observeCharging(): Flow<ChargeSession> = state.asStateFlow()

    override fun observeSchedule(): Flow<ChargeSchedule> = schedule.asStateFlow()

    // Masina simulata e in aplicatie, deci legatura nu poate cadea.
    override fun observeConnection(): Flow<Boolean> = flowOf(true)

    override suspend fun setSchedule(schedule: ChargeSchedule) {
        this.schedule.value = schedule
    }

    override suspend fun startCharging() {
        launchSimulation()
    }

    override suspend fun stopCharging() {
        if (state.value.status != ChargingStatus.CHARGING) return
        simulationJob?.cancel()
        simulationJob = null
        publish(ChargingStatus.STOPPED)
    }

    /** Doar pentru simulator: opreste incarcarea ca si cum s-ar fi intrerupt (cablu, retea). */
    fun simulateInterruption() {
        if (state.value.status != ChargingStatus.CHARGING) return
        simulationJob?.cancel()
        simulationJob = null
        publish(ChargingStatus.INTERRUPTED)
    }

    /**
     * Schimba limita de incarcare. Daca noua limita e deja atinsa, incarcarea se incheie;
     * daca incarcarea era incheiata si limita a crescut, porneste din nou.
     */
    override suspend fun setChargeLimit(limitPercent: Int) {
        val previousStatus = state.value.status
        state.value = state.value.copy(chargeLimitPercent = limitPercent)

        when (previousStatus) {
            ChargingStatus.CHARGING ->
                if (batteryPercent >= limitPercent) {
                    simulationJob?.cancel()
                    simulationJob = null
                    publish(ChargingStatus.COMPLETED)
                } else {
                    publish(ChargingStatus.CHARGING)
                }

            ChargingStatus.COMPLETED ->
                if (batteryPercent < limitPercent) launchSimulation()

            ChargingStatus.STOPPED, ChargingStatus.INTERRUPTED -> Unit
        }
    }

    private fun launchSimulation() {
        if (simulationJob?.isActive == true) return
        if (batteryPercent >= currentLimit()) return

        simulationJob = scope.launch {
            publish(ChargingStatus.CHARGING)
            while (isActive) {
                delay(TICK_MILLIS)
                advanceOneTick()
                if (batteryPercent >= currentLimit()) {
                    publish(ChargingStatus.COMPLETED)
                    break
                }
                publish(ChargingStatus.CHARGING)
            }
        }
    }

    private fun currentLimit(): Float = state.value.chargeLimitPercent.toFloat()

    /** Avanseaza simularea cu [SIM_MINUTES_PER_TICK] minute de incarcare. */
    private fun advanceOneTick() {
        val power = powerAt(batteryPercent)
        val gained = SIM_MINUTES_PER_TICK / MINUTES_PER_PERCENT * (power / MAX_POWER_KW)
        val newPercent = (batteryPercent + gained).coerceAtMost(currentLimit())

        energyAddedKwh += (newPercent - batteryPercent) * KWH_PER_PERCENT
        averagePowerKw = (averagePowerKw * sessionMinutes + power * SIM_MINUTES_PER_TICK) /
            (sessionMinutes + SIM_MINUTES_PER_TICK)
        sessionMinutes += SIM_MINUTES_PER_TICK
        batteryPercent = newPercent
    }

    /** Puterea scade treptat peste 80%, ca la o incarcare reala. */
    private fun powerAt(percent: Float): Float =
        if (percent < TAPER_START_PERCENT) {
            MAX_POWER_KW
        } else {
            val progress = (percent - TAPER_START_PERCENT) / (100f - TAPER_START_PERCENT)
            MAX_POWER_KW - progress * (MAX_POWER_KW - MIN_POWER_KW)
        }

    private fun publish(status: ChargingStatus) {
        val charging = status == ChargingStatus.CHARGING
        val power = if (charging) powerAt(batteryPercent) else 0f
        val percentLeft = (currentLimit() - batteryPercent).coerceAtLeast(0f)
        val minutesLeft = if (charging) {
            (percentLeft * MINUTES_PER_PERCENT * (MAX_POWER_KW / power)).roundToInt()
        } else {
            0
        }

        state.value = state.value.copy(
            status = status,
            batteryPercent = batteryPercent.toInt(),
            minutesRemaining = minutesLeft,
            chargingPowerKw = power.roundToInt(),
            energyAddedKwh = energyAddedKwh.roundToInt(),
            estimatedRangeKm = (batteryPercent * RANGE_KM_PER_PERCENT).roundToInt(),
            durationMinutes = sessionMinutes.roundToInt(),
            averagePowerKw = averagePowerKw.roundToInt(),
        )
    }

    private companion object {
        /** O secunda reala = un minut de incarcare simulata. */
        const val TICK_MILLIS = 1000L
        const val SIM_MINUTES_PER_TICK = 1f


        const val MINUTES_PER_PERCENT = 34f / 18f
        const val RANGE_KM_PER_PERCENT = 5f
        const val KWH_PER_PERCENT = 0.75f

        const val MAX_POWER_KW = 125f
        const val MIN_POWER_KW = 50f
        const val TAPER_START_PERCENT = 80f
    }
}
