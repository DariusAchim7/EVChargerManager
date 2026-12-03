package com.example.evchargermanager.domain.usecase

import com.example.evchargermanager.domain.repository.VehicleEnergyRepository

class StartCharging(
    private val repository: VehicleEnergyRepository,
) {
    suspend operator fun invoke() = repository.startCharging()
}
