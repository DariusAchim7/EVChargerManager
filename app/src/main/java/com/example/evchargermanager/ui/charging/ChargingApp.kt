package com.example.evchargermanager.ui.charging

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.evchargermanager.domain.model.ChargingStatus
import com.example.evchargermanager.ui.charging.dialogs.ChargeLimitDialog
import com.example.evchargermanager.ui.charging.dialogs.ChargingCompletedDialog
import com.example.evchargermanager.ui.charging.dialogs.ChargingInterruptedDialog
import com.example.evchargermanager.ui.charging.dialogs.ScheduledChargingDialog
import com.example.evchargermanager.ui.charging.dialogs.StopChargingDialog

/** Dialogul afisat in acest moment peste ecranul principal. */
private enum class ChargingDialog {
    NONE,
    STOP_CONFIRM,
    COMPLETED,
    INTERRUPTED,
    CHARGE_LIMIT,
    SCHEDULED_CHARGING,
}

/**
 * Leaga ecranul de ViewModel si decide ce dialog e deschis.
 * [ChargingScreen] ramane fara stare proprie, ca sa poata fi desenat in Preview.
 */
@Composable
fun ChargingApp(viewModel: ChargingViewModel) {
    val state by viewModel.uiState.collectAsState()
    var dialog by rememberSaveable { mutableStateOf(ChargingDialog.NONE) }

    // Cand incarcarea ajunge la limita sau se intrerupe, anuntam utilizatorul.
    LaunchedEffect(state.status) {
        when (state.status) {
            ChargingStatus.COMPLETED -> dialog = ChargingDialog.COMPLETED
            ChargingStatus.INTERRUPTED -> dialog = ChargingDialog.INTERRUPTED
            else -> Unit
        }
    }

    ChargingScreen(
        state = state,
        onStopChargingClick = { dialog = ChargingDialog.STOP_CONFIRM },
        onStartChargingClick = viewModel::startCharging,
        onChargeLimitClick = { dialog = ChargingDialog.CHARGE_LIMIT },
        onScheduledChargingClick = { dialog = ChargingDialog.SCHEDULED_CHARGING },
        onSimulateInterruption = viewModel::simulateInterruption,
    )

    when (dialog) {
        ChargingDialog.NONE -> Unit

        ChargingDialog.STOP_CONFIRM -> StopChargingDialog(
            onDismiss = { dialog = ChargingDialog.NONE },
            onConfirm = {
                viewModel.stopCharging()
                dialog = ChargingDialog.NONE
            }
        )

        ChargingDialog.COMPLETED -> ChargingCompletedDialog(
            onDismiss = { dialog = ChargingDialog.NONE }
        )

        ChargingDialog.INTERRUPTED -> ChargingInterruptedDialog(
            onDismiss = { dialog = ChargingDialog.NONE },
            onRetry = {
                viewModel.startCharging()
                dialog = ChargingDialog.NONE
            }
        )

        ChargingDialog.CHARGE_LIMIT -> ChargeLimitDialog(
            currentLimit = state.chargeLimitPercent,
            onDismiss = { dialog = ChargingDialog.NONE },
            onSave = { newLimit ->
                viewModel.setChargeLimit(newLimit)
                dialog = ChargingDialog.NONE
            }
        )

        ChargingDialog.SCHEDULED_CHARGING -> ScheduledChargingDialog(
            schedule = state.schedule,
            onDismiss = { dialog = ChargingDialog.NONE },
            onSave = { newSchedule ->
                viewModel.setChargeSchedule(newSchedule)
                dialog = ChargingDialog.NONE
            }
        )
    }
}
