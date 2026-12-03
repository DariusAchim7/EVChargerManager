package com.example.evchargermanager.domain.usecase

import com.example.evchargermanager.domain.repository.VehicleEnergyRepository

class StopCharging(
    private val repository: VehicleEnergyRepository,
) {
    suspend operator fun invoke() = repository.stopCharging()
}
