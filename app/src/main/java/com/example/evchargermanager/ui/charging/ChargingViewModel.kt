package com.example.evchargermanager.ui.charging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.domain.model.ChargeSession
import com.example.evchargermanager.domain.usecase.ObserveChargeSchedule
import com.example.evchargermanager.domain.usecase.ObserveCharging
import com.example.evchargermanager.domain.usecase.ObserveConnection
import com.example.evchargermanager.domain.usecase.SetChargeLimit
import com.example.evchargermanager.domain.usecase.SetChargeSchedule
import com.example.evchargermanager.domain.usecase.StartCharging
import com.example.evchargermanager.domain.usecase.StopCharging
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Tine starea ecranului. Nu stie de unde vin datele (simulator, masina, KUKSA):
 * le primeste prin use case-uri si le transforma in [ChargingUiState].
 */
class ChargingViewModel(
    observeChargingUseCase: ObserveCharging,
    private val startChargingUseCase: StartCharging,
    private val stopChargingUseCase: StopCharging,
    private val setChargeLimitUseCase: SetChargeLimit,
    observeChargeScheduleUseCase: ObserveChargeSchedule,
    private val setChargeScheduleUseCase: SetChargeSchedule,
    observeConnectionUseCase: ObserveConnection,
    private val simulateInterruptionAction: () -> Unit = {},
) : ViewModel() {

    val uiState: StateFlow<ChargingUiState> = combine(
        // null pana la primele date, ca starea conexiunii sa se vada si cand masina nu raspunde deloc.
        observeChargingUseCase().map<ChargeSession, ChargeSession?> { it }.onStart { emit(null) },
        observeChargeScheduleUseCase(),
        observeConnectionUseCase(),
    ) { session, schedule, connected ->
        val state = session?.toUiState(schedule) ?: ChargingUiState(schedule = schedule)
        state.copy(connected = connected)
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ChargingUiState(),
        )

    fun startCharging() {
        viewModelScope.launch { startChargingUseCase() }
    }

    fun stopCharging() {
        viewModelScope.launch { stopChargingUseCase() }
    }

    fun setChargeLimit(limitPercent: Int) {
        viewModelScope.launch { setChargeLimitUseCase(limitPercent) }
    }

    fun setChargeSchedule(schedule: ChargeSchedule) {
        viewModelScope.launch { setChargeScheduleUseCase(schedule) }
    }

    /** Doar pentru demo cu simulatorul; cu date reale nu face nimic. */
    fun simulateInterruption() {
        simulateInterruptionAction()
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
