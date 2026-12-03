package com.example.evchargermanager.domain.usecase

import com.example.evchargermanager.domain.repository.VehicleEnergyRepository

/** Seteaza limita de incarcare. Regula "50% - 100%" e a domeniului, nu a UI-ului sau a masinii. */
class SetChargeLimit(
    private val repository: VehicleEnergyRepository,
) {
    suspend operator fun invoke(limitPercent: Int) {
        repository.setChargeLimit(limitPercent.coerceIn(MIN_LIMIT_PERCENT, MAX_LIMIT_PERCENT))
    }

    companion object {
        const val MIN_LIMIT_PERCENT = 50
        const val MAX_LIMIT_PERCENT = 100
    }
}
