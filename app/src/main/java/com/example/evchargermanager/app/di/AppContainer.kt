package com.example.evchargermanager.app.di

import com.example.evchargermanager.data.fake.FakeVehicleEnergyRepository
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

/**
 * Construieste manual obiectele aplicatiei (fara Hilt). Se creeaza o singura data,
 * in EvChargeApplication, si traieste cat aplicatia.
 */
class AppContainer {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // Aici se alege sursa de date: masina simulata acum, mai tarziu Car API sau KUKSA.
    private val fakeVehicle = FakeVehicleEnergyRepository(appScope)
    private val vehicleEnergyRepository: VehicleEnergyRepository = fakeVehicle

    val observeCharging = ObserveCharging(vehicleEnergyRepository)
    val startCharging = StartCharging(vehicleEnergyRepository)
    val stopCharging = StopCharging(vehicleEnergyRepository)
    val setChargeLimit = SetChargeLimit(vehicleEnergyRepository)
    val observeChargeSchedule = ObserveChargeSchedule(vehicleEnergyRepository)
    val setChargeSchedule = SetChargeSchedule(vehicleEnergyRepository)

    // Doar pentru demo: declanseaza o intrerupere in simulator. Se scoate la trecerea pe date reale.
    val simulateInterruption: () -> Unit = fakeVehicle::simulateInterruption
}
