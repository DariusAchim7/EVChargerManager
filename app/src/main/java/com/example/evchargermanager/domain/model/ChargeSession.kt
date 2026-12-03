package com.example.evchargermanager.domain.model

import java.time.LocalTime

/**
 * Starea curenta a incarcarii, in unitati usor de folosit (kW, kWh, minute, km).
 * Conversia din valorile brute ale masinii (Wh, mW, secunde) se face in stratul data.
 */
data class ChargeSession(
    val status: ChargingStatus,
    val batteryPercent: Int,
    val chargeLimitPercent: Int,
    val minutesRemaining: Int,
    val chargingPowerKw: Int,
    val energyAddedKwh: Int,
    val estimatedRangeKm: Int,
    val startedAt: LocalTime,
    val durationMinutes: Int,
    val averagePowerKw: Int,
)
