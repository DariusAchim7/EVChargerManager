package com.example.evchargermanager.data.kuksa

import org.eclipse.kuksa.proto.v2.Types

/**
 * Valorile brute primite de la Databroker, in unitatile din VSS (W, m, secunde).
 * O valoare e null cat timp nu a fost publicata. Conversia in unitatile aplicatiei
 * se face in ChargingMapper.
 */
data class ChargingReading(
    val stateOfChargePercent: Float?,
    val currentEnergyKwh: Float?,
    val currentPowerW: Float?,
    val rangeMeters: Float?,
    val isCharging: Boolean?,
    val secondsToComplete: Float?,
    val cableConnected: Boolean?,
    val chargeLimitPercent: Float?,
) {
    /** False pana cand brokerul a trimis macar starea bateriei si daca se incarca. */
    val hasData: Boolean
        get() = stateOfChargePercent != null && isCharging != null

    companion object {
        fun from(values: Map<String, Types.Value>) = ChargingReading(
            stateOfChargePercent = values[VssSignals.STATE_OF_CHARGE]?.asFloat(),
            currentEnergyKwh = values[VssSignals.CURRENT_ENERGY]?.asFloat(),
            currentPowerW = values[VssSignals.CURRENT_POWER]?.asFloat(),
            rangeMeters = values[VssSignals.RANGE]?.asFloat(),
            isCharging = values[VssSignals.IS_CHARGING]?.asBoolean(),
            secondsToComplete = values[VssSignals.TIME_TO_COMPLETE]?.asFloat(),
            cableConnected = values[VssSignals.CABLE_CONNECTED]?.asBoolean(),
            chargeLimitPercent = values[VssSignals.CHARGE_LIMIT]?.asFloat(),
        )
    }
}
