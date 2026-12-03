package com.example.evchargermanager.domain.usecase

import com.example.evchargermanager.domain.model.ChargeSession
import com.example.evchargermanager.domain.repository.VehicleEnergyRepository
import kotlinx.coroutines.flow.Flow

class ObserveCharging(
    private val repository: VehicleEnergyRepository,
) {
    operator fun invoke(): Flow<ChargeSession> = repository.observeCharging()
}
