package com.example.evchargermanager.app.di

import com.example.evchargermanager.data.fake.FakeVehicleEnergyRepository
import com.example.evchargermanager.data.kuksa.KuksaDataBroker
import com.example.evchargermanager.data.kuksa.KuksaVehicleEnergyRepository
import com.example.evchargermanager.domain.repository.VehicleEnergyRepository
import com.example.evchargermanager.domain.usecase.ObserveChargeSchedule
import com.example.evchargermanager.domain.usecase.ObserveConnection
import com.example.evchargermanager.domain.usecase.ObserveCharging
import com.example.evchargermanager.domain.usecase.SetChargeLimit
import com.example.evchargermanager.domain.usecase.SetChargeSchedule
import com.example.evchargermanager.domain.usecase.StartCharging
import com.example.evchargermanager.domain.usecase.StopCharging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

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

    private val vehicleEnergyRepository: VehicleEnergyRepository =
        fakeVehicle ?: KuksaVehicleEnergyRepository(
            broker = KuksaDataBroker(host = KUKSA_HOST, port = KUKSA_PORT),
            scope = appScope,
        )

    val observeCharging = ObserveCharging(vehicleEnergyRepository)
    val startCharging = StartCharging(vehicleEnergyRepository)
    val stopCharging = StopCharging(vehicleEnergyRepository)
    val setChargeLimit = SetChargeLimit(vehicleEnergyRepository)
    val observeChargeSchedule = ObserveChargeSchedule(vehicleEnergyRepository)
    val setChargeSchedule = SetChargeSchedule(vehicleEnergyRepository)
    val observeConnection = ObserveConnection(vehicleEnergyRepository)

    // Long-press pe ecran: intrerupere de demo, doar cu simulatorul din aplicatie.
    // Cu KUKSA, intreruperea vine de la masina (in tools/kuksa-sim: comanda "unplug").
    val simulateInterruption: () -> Unit = { fakeVehicle?.simulateInterruption() }

    private companion object {
        /** Laptopul vazut din emulatorul Android. Pe un dispozitiv real: IP-ul laptopului. */
        const val KUKSA_HOST = "10.0.2.2"
        const val KUKSA_PORT = 55555
    }
}
