package com.example.evchargermanager.data.cache

import com.example.evchargermanager.data.kuksa.ChargingReading
import com.example.evchargermanager.domain.model.ChargingStatus
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Ce afiseaza cardul "Charging Session". Masina nu trimite aceste valori, se calculeaza aici. */
data class SessionInfo(
    val startedAt: LocalTime,
    val energyAddedKwh: Float = 0f,
    val durationMinutes: Int = 0,
    val averagePowerKw: Float = 0f,
)

/**
 * Tine minte sesiunea de incarcare si decide starea pentru ecran.
 *
 * Masina spune doar daca se incarca sau nu. Cand incarcarea se opreste, de aici se decide de ce:
 * - bateria a ajuns la limita -> COMPLETED
 * - utilizatorul a cerut oprirea (vezi [onStopRequested]) -> STOPPED
 * - altfel (cablu scos, eroare) -> INTERRUPTED
 *
 * Nu e thread-safe: se apeleaza dintr-o singura corutina (dispatcher-ul Main).
 */
class ChargeSessionTracker(
    private val now: () -> Instant = { Instant.now() },
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private var wasCharging = false
    private var status = ChargingStatus.STOPPED
    private var stopRequestedAt: Instant? = null

    private var startInstant: Instant? = null
    private var startEnergyKwh: Float? = null
    private var powerSamplesKw = 0f
    private var powerSampleCount = 0
    private var info = SessionInfo(startedAt = LocalTime.now(zone))

    /** Apelat cand utilizatorul apasa Stop, ca oprirea sa nu fie vazuta ca intrerupere. */
    fun onStopRequested() {
        stopRequestedAt = now()
    }

    fun update(reading: ChargingReading): Pair<ChargingStatus, SessionInfo> {
        val charging = reading.isCharging == true

        if (charging) {
            if (!wasCharging) startSession(reading)
            updateSession(reading)
            status = ChargingStatus.CHARGING
        } else if (wasCharging) {
            status = whyChargingStopped(reading)
        }
        // Daca nu se incarca nici inainte, starea ramane cea de dinainte (de ex. INTERRUPTED).

        wasCharging = charging
        return status to info
    }

    private fun whyChargingStopped(reading: ChargingReading): ChargingStatus {
        val soc = reading.stateOfChargePercent
        val limit = reading.chargeLimitPercent
        val requested = stopRequestedAt
        return when {
            soc != null && limit != null && soc >= limit - LIMIT_TOLERANCE_PERCENT -> ChargingStatus.COMPLETED
            requested != null && Duration.between(requested, now()) < STOP_REQUEST_VALIDITY -> ChargingStatus.STOPPED
            else -> ChargingStatus.INTERRUPTED
        }
    }

    private fun startSession(reading: ChargingReading) {
        val start = now()
        startInstant = start
        startEnergyKwh = reading.currentEnergyKwh
        powerSamplesKw = 0f
        powerSampleCount = 0
        info = SessionInfo(startedAt = start.atZone(zone).toLocalTime())
    }

    private fun updateSession(reading: ChargingReading) {
        if (startEnergyKwh == null) startEnergyKwh = reading.currentEnergyKwh // a sosit dupa start

        val startEnergy = startEnergyKwh
        val energy = reading.currentEnergyKwh
        val added = if (startEnergy != null && energy != null) {
            (energy - startEnergy).coerceAtLeast(0f)
        } else {
            info.energyAddedKwh
        }

        // Media puterilor primite. Din energie / durata ar iesi gresit cu simulatorul,
        // care incarca mai repede decat trece timpul real.
        reading.currentPowerW?.let {
            powerSamplesKw += it.coerceAtLeast(0f) / WATTS_PER_KILOWATT
            powerSampleCount++
        }
        val average = if (powerSampleCount > 0) powerSamplesKw / powerSampleCount else 0f

        val minutes = startInstant?.let { Duration.between(it, now()).toMinutes().toInt() } ?: 0

        info = info.copy(
            energyAddedKwh = added,
            durationMinutes = minutes,
            averagePowerKw = average,
        )
    }

    private companion object {
        const val WATTS_PER_KILOWATT = 1_000f
        const val LIMIT_TOLERANCE_PERCENT = 0.5f
        val STOP_REQUEST_VALIDITY: Duration = Duration.ofSeconds(10)
    }
}
