package com.example.evchargermanager.data.kuksa

/**
 * Semnalele VSS (versiunea 6.0, cea incarcata de Databroker) folosite de aplicatie.
 * Sunt aceleasi pe care le publica simulatorul din tools/kuksa-sim.
 */
object VssSignals {
    private const val BATTERY = "Vehicle.Powertrain.TractionBattery"
    private const val CHARGING = "$BATTERY.Charging"

    // Senzori: doar se citesc.
    const val STATE_OF_CHARGE = "$BATTERY.StateOfCharge.Current"         // float, procent
    const val CURRENT_ENERGY = "$BATTERY.StateOfCharge.CurrentEnergy"    // float, kWh
    const val CURRENT_POWER = "$BATTERY.CurrentPower"                    // float, W (pozitiv = intra in baterie)
    const val RANGE = "$BATTERY.Range"                                   // uint32, metri
    const val IS_CHARGING = "$CHARGING.IsCharging"                       // bool
    const val TIME_TO_COMPLETE = "$CHARGING.TimeToComplete"              // uint32, secunde
    const val CABLE_CONNECTED = "$CHARGING.ChargingPort.AnyPosition.IsChargingCableConnected" // bool

    // Actuatoare: se citesc si se comanda.
    const val CHARGE_LIMIT = "$CHARGING.ChargeLimit"                     // uint8, procent
    const val START_STOP = "$CHARGING.StartStopCharging"                 // string: START / STOP
    const val TIMER_MODE = "$CHARGING.Timer.Mode"                        // string: INACTIVE / START_TIME / END_TIME
    const val TIMER_TIME = "$CHARGING.Timer.Time"                        // string, ISO 8601 (UTC)

    /** Semnalele la care se aboneaza aplicatia. */
    val OBSERVED: List<String> = listOf(
        STATE_OF_CHARGE,
        CURRENT_ENERGY,
        CURRENT_POWER,
        RANGE,
        IS_CHARGING,
        TIME_TO_COMPLETE,
        CABLE_CONNECTED,
        CHARGE_LIMIT,
    )
}
