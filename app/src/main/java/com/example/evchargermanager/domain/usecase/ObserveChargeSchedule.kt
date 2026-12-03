package com.example.evchargermanager.domain.usecase

import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.domain.repository.VehicleEnergyRepository
import kotlinx.coroutines.flow.Flow

class ObserveChargeSchedule(
    private val repository: VehicleEnergyRepository,
) {
    operator fun invoke(): Flow<ChargeSchedule> = repository.observeSchedule()
}
