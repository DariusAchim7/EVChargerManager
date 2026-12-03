package com.example.evchargermanager.domain.usecase

import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.domain.repository.VehicleEnergyRepository

class SetChargeSchedule(
    private val repository: VehicleEnergyRepository,
) {
    suspend operator fun invoke(schedule: ChargeSchedule) = repository.setSchedule(schedule)
}
