package com.example.evchargermanager.ui.charging

import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.domain.model.ChargeSession
import com.example.evchargermanager.domain.model.ChargingStatus
import com.example.evchargermanager.util.formatClockTime

/**
 * Tot ce afiseaza ecranul "Charging".
 * Valorile implicite sunt cele din mockup, ca ecranul sa poata fi desenat fara date reale.
 */
data class ChargingUiState(
    val status: ChargingStatus = ChargingStatus.CHARGING,
    val batteryPercent: Int = 62,
    val chargeLimitPercent: Int = 80,
    val minutesRemaining: Int = 34,
    val chargingPowerKw: Int = 125,
    val energyAddedKwh: Int = 28,
    val estimatedRangeKm: Int = 310,
    val schedule: ChargeSchedule = ChargeSchedule.Default,
    val sessionStartedAt: String = "9:50 AM",
    val sessionDurationMin: Int = 34,
    val averagePowerKw: Int = 122,
    /** False cand nu exista legatura cu masina; valorile de pe ecran pot fi vechi. */
    val connected: Boolean = true,
)

/** Transforma starea din domeniu in ce afiseaza ecranul. */
internal fun ChargeSession.toUiState(schedule: ChargeSchedule): ChargingUiState = ChargingUiState(
    status = status,
    batteryPercent = batteryPercent,
    chargeLimitPercent = chargeLimitPercent,
    minutesRemaining = minutesRemaining,
    chargingPowerKw = chargingPowerKw,
    energyAddedKwh = energyAddedKwh,
    estimatedRangeKm = estimatedRangeKm,
    schedule = schedule,
    sessionStartedAt = formatClockTime(startedAt),
    sessionDurationMin = durationMinutes,
    averagePowerKw = averagePowerKw,
)
