package com.example.evchargermanager.app.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.evchargermanager.ui.charging.ChargingViewModel

/** Creeaza ChargingViewModel cu use case-urile din [AppContainer]. */
class ChargingViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ChargingViewModel::class.java)) {
            "ViewModel necunoscut: ${modelClass.name}"
        }
        return ChargingViewModel(
            observeChargingUseCase = container.observeCharging,
            startChargingUseCase = container.startCharging,
            stopChargingUseCase = container.stopCharging,
            setChargeLimitUseCase = container.setChargeLimit,
            observeChargeScheduleUseCase = container.observeChargeSchedule,
            setChargeScheduleUseCase = container.setChargeSchedule,
            observeConnectionUseCase = container.observeConnection,
            simulateInterruptionAction = container.simulateInterruption,
        ) as T
    }
}
