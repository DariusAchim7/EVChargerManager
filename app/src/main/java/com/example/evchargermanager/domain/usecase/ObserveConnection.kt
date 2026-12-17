package com.example.evchargermanager.domain.usecase

import com.example.evchargermanager.domain.repository.VehicleEnergyRepository
import kotlinx.coroutines.flow.Flow

class ObserveConnection(
    private val repository: VehicleEnergyRepository,
) {
    operator fun invoke(): Flow<Boolean> = repository.observeConnection()
}
