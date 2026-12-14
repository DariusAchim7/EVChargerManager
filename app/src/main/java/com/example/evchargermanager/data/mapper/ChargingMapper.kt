package com.example.evchargermanager.data.mapper

import com.example.evchargermanager.data.cache.SessionInfo
import com.example.evchargermanager.data.kuksa.ChargingReading
import com.example.evchargermanager.domain.model.ChargeSession
import com.example.evchargermanager.domain.model.ChargingStatus
import kotlin.math.roundToInt

// Din unitatile VSS in unitatile aplicatiei. Singurul loc unde se face conversia.
private const val WATTS_PER_KILOWATT = 1_000f
private const val METERS_PER_KILOMETER = 1_000f
private const val SECONDS_PER_MINUTE = 60f
private const val DEFAULT_CHARGE_LIMIT = 80

fun ChargingReading.toChargeSession(status: ChargingStatus, session: SessionInfo): ChargeSession {
    val charging = status == ChargingStatus.CHARGING

    return ChargeSession(
        status = status,
        batteryPercent = (stateOfChargePercent ?: 0f).toInt().coerceIn(0, 100),
        chargeLimitPercent = chargeLimitPercent?.roundToInt()?.coerceIn(0, 100) ?: DEFAULT_CHARGE_LIMIT,
        minutesRemaining = if (charging) {
            ((secondsToComplete ?: 0f) / SECONDS_PER_MINUTE).roundToInt()
        } else {
            0
        },
        // Valoare negativa = bateria se descarca; pe ecranul de incarcare afisam 0.
        chargingPowerKw = if (charging) {
            ((currentPowerW ?: 0f).coerceAtLeast(0f) / WATTS_PER_KILOWATT).roundToInt()
        } else {
            0
        },
        energyAddedKwh = session.energyAddedKwh.roundToInt(),
        estimatedRangeKm = ((rangeMeters ?: 0f) / METERS_PER_KILOMETER).roundToInt(),
        startedAt = session.startedAt,
        durationMinutes = session.durationMinutes,
        averagePowerKw = session.averagePowerKw.roundToInt(),
    )
}
