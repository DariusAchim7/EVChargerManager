package com.example.evchargermanager.app.di

import com.example.evchargermanager.data.fake.FakeVehicleEnergyRepository
import com.example.evchargermanager.data.kuksa.KuksaDataBroker
import com.example.evchargermanager.data.kuksa.KuksaVehicleEnergyRepository
import com.example.evchargermanager.domain.repository.VehicleEnergyRepository
import com.example.evchargermanager.domain.usecase.ObserveChargeSchedule
import com.example.evchargermanager.domain.usecase.ObserveCharging
import com.example.evchargermanager.domain.usecase.SetChargeLimit
import com.example.evchargermanager.domain.usecase.SetChargeSchedule
import com.example.evchargermanager.domain.usecase.StartCharging
import com.example.evchargermanager.domain.usecase.StopCharging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** De unde vin datele despre incarcare. */
enum class VehicleDataSource {
    /** Simulatorul din aplicatie. Merge fara nimic pornit pe laptop. */
    SIMULATOR,

    /** KUKSA Databroker (Docker) + simulatorul din tools/kuksa-sim. */
    KUKSA,
}

/**
 * Construieste manual obiectele aplicatiei (fara Hilt). Se creeaza o singura data,
 * in EvChargeApplication, si traieste cat aplicatia.
 */
class AppContainer {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // Aici se alege sursa de date. Restul aplicatiei nu stie care e folosita.
    private val dataSource = VehicleDataSource.KUKSA

    // Simulatorul porneste incarcarea cand e creat, deci il cream doar daca e folosit.
    private val fakeVehicle: FakeVehicleEnergyRepository? =
        if (dataSource == VehicleDataSource.SIMULATOR) FakeVehicleEnergyRepository(appScope) else null

    private val kuksaVehicle: KuksaVehicleEnergyRepository? =
        if (dataSource == VehicleDataSource.KUKSA) {
            KuksaVehicleEnergyRepository(
                broker = KuksaDataBroker(host = KUKSA_HOST, port = KUKSA_PORT),
                scope = appScope,
            )
        } else {
            null
        }

    private val vehicleEnergyRepository: VehicleEnergyRepository =
        fakeVehicle ?: requireNotNull(kuksaVehicle)

    val observeCharging = ObserveCharging(vehicleEnergyRepository)
    val startCharging = StartCharging(vehicleEnergyRepository)
    val stopCharging = StopCharging(vehicleEnergyRepository)
    val setChargeLimit = SetChargeLimit(vehicleEnergyRepository)
    val observeChargeSchedule = ObserveChargeSchedule(vehicleEnergyRepository)
    val setChargeSchedule = SetChargeSchedule(vehicleEnergyRepository)

    // Doar pentru demo (long-press pe ecran): opreste incarcarea ca si cum s-ar fi intrerupt.
    // Cu KUKSA, o intrerupere "reala" se poate face si din tools/kuksa-sim, cu "unplug".
    val simulateInterruption: () -> Unit = {
        fakeVehicle?.simulateInterruption()
        kuksaVehicle?.let { vehicle -> appScope.launch { vehicle.simulateInterruption() } }
    }

    private companion object {
        /** Laptopul vazut din emulatorul Android. Pe un dispozitiv real: IP-ul laptopului. */
        const val KUKSA_HOST = "10.0.2.2"
        const val KUKSA_PORT = 55555
    }
}
