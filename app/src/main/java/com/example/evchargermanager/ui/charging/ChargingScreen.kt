package com.example.evchargermanager.ui.charging

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargermanager.domain.model.ChargingStatus
import com.example.evchargermanager.ui.components.CalendarIcon
import com.example.evchargermanager.ui.components.CarIllustration
import com.example.evchargermanager.ui.components.ClockIcon
import com.example.evchargermanager.ui.components.SessionCard
import com.example.evchargermanager.ui.components.SettingRow
import com.example.evchargermanager.ui.components.StatDivider
import com.example.evchargermanager.ui.components.StatItem
import com.example.evchargermanager.ui.theme.EvColors
import com.example.evchargermanager.util.formatDuration

@Composable
fun ChargingScreen(
    state: ChargingUiState,
    modifier: Modifier = Modifier,
    onStopChargingClick: () -> Unit = {},
    onStartChargingClick: () -> Unit = {},
    onChargeLimitClick: () -> Unit = {},
    onScheduledChargingClick: () -> Unit = {},
    onSessionClick: () -> Unit = {},
    onSimulateInterruption: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EvColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 32.dp, vertical = 20.dp)
    ) {
        // Zona de sus: masina in spate, textele si butonul deasupra ei.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            CarIllustration(
                batteryPercent = state.batteryPercent,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                carWidthFraction = 0.62f,
                // Cablul ajunge pana la marginea ecranului, peste paddingul orizontal.
                cableOverflow = 32.dp
            )
            ChargingHeader(
                state = state,
                modifier = Modifier.align(Alignment.TopStart)
            )
            BatteryPercentLabel(
                percent = state.batteryPercent,
                // Doar pentru demo cu simulatorul: apasare lunga pe procent simuleaza o intrerupere.
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .pointerInput(onSimulateInterruption) {
                        detectTapGestures(onLongPress = { onSimulateInterruption() })
                    }
            )
            ChargingActionButton(
                status = state.status,
                onStopClick = onStopChargingClick,
                onStartClick = onStartChargingClick,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }

        Spacer(Modifier.height(12.dp))

        StatsRow(state = state)

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsCard(
                state = state,
                onChargeLimitClick = onChargeLimitClick,
                onScheduledChargingClick = onScheduledChargingClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            SessionCard(
                startedAt = state.sessionStartedAt,
                duration = formatDuration(state.sessionDurationMin),
                energyAdded = "${state.energyAddedKwh} kWh",
                averagePower = "${state.averagePowerKw} kW",
                onClick = onSessionClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ChargingHeader(
    state: ChargingUiState,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Charging",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = EvColors.TextPrimary
            )
            Spacer(Modifier.width(16.dp))
            ConnectionBadge(connected = state.connected)
        }
        Spacer(Modifier.height(8.dp))
        when (state.status) {
            ChargingStatus.CHARGING -> {
                Row {
                    Text(
                        text = "${state.minutesRemaining}",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = EvColors.TextPrimary,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        text = " min remaining",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EvColors.TextPrimary,
                        modifier = Modifier.alignByBaseline()
                    )
                }
                HeaderSubtitle(text = "to reach ${state.chargeLimitPercent}%")
            }

            ChargingStatus.STOPPED, ChargingStatus.INTERRUPTED -> {
                HeaderStatusLine(text = "Charging stopped")
                HeaderSubtitle(text = "Tap Start Charging to resume.")
            }

            ChargingStatus.COMPLETED -> {
                HeaderStatusLine(text = "Charging complete")
                HeaderSubtitle(text = "Your vehicle is ready to drive.")
            }
        }
    }
}

/** Arata daca datele vin de la masina (KUKSA) sau daca legatura lipseste. */
@Composable
private fun ConnectionBadge(
    connected: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = if (connected) EvColors.Green else EvColors.Red
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (connected) "Vehicle connected" else "Vehicle disconnected",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun HeaderStatusLine(text: String) {
    Text(
        text = text,
        fontSize = 30.sp,
        fontWeight = FontWeight.SemiBold,
        color = EvColors.TextPrimary
    )
}

@Composable
private fun HeaderSubtitle(text: String) {
    Text(
        text = text,
        fontSize = 20.sp,
        color = EvColors.TextSecondary
    )
}

@Composable
private fun BatteryPercentLabel(
    percent: Int,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        Text(
            text = "$percent",
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = EvColors.TextPrimary,
            modifier = Modifier.alignByBaseline()
        )
        Text(
            text = " %",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = EvColors.TextPrimary,
            modifier = Modifier.alignByBaseline()
        )
    }
}

@Composable
private fun ChargingActionButton(
    status: ChargingStatus,
    onStopClick: () -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val charging = status == ChargingStatus.CHARGING
    Box(
        modifier = modifier
            .widthIn(min = 280.dp)
            .height(60.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(EvColors.ButtonNeutral)
            .clickable(onClick = if (charging) onStopClick else onStartClick)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (charging) "Stop Charging" else "Start Charging",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = EvColors.TextPrimary
        )
    }
}

@Composable
private fun StatsRow(
    state: ChargingUiState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatItem(
            value = "${state.chargingPowerKw} kW",
            label = "Charging Power",
            modifier = Modifier.weight(1f)
        )
        StatDivider()
        StatItem(
            value = "+ ${state.energyAddedKwh} kWh",
            label = "Energy Added",
            modifier = Modifier
                .weight(1f)
                .padding(start = 40.dp)
        )
        StatDivider()
        StatItem(
            value = "${state.minutesRemaining} min",
            label = "Time Remaining",
            modifier = Modifier
                .weight(1f)
                .padding(start = 40.dp)
        )
        StatDivider()
        StatItem(
            value = "${state.estimatedRangeKm} km",
            label = "Estimated Range",
            showInfo = true,
            modifier = Modifier
                .weight(1f)
                .padding(start = 40.dp)
        )
    }
}

@Composable
private fun SettingsCard(
    state: ChargingUiState,
    onChargeLimitClick: () -> Unit,
    onScheduledChargingClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(EvColors.Card)
    ) {
        SettingRow(
            icon = { ClockIcon(modifier = Modifier.size(34.dp)) },
            title = "Charge Limit",
            subtitle = "Set the maximum charge level",
            value = "${state.chargeLimitPercent}%",
            onClick = onChargeLimitClick,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(1.dp)
                .background(EvColors.Divider)
        )
        SettingRow(
            icon = { CalendarIcon(modifier = Modifier.size(34.dp)) },
            title = "Scheduled Charging",
            subtitle = "Charge during off-peak hours",
            value = if (state.schedule.enabled) "On" else "Off",
            onClick = onScheduledChargingClick,
            modifier = Modifier.weight(1f)
        )
    }
}

// Dimensiunea aproximativa a zonei dintre barele de sistem pe emulatorul 1408 x 792.
@Preview(name = "Charging - in curs", widthDp = 1408, heightDp = 620, showBackground = true)
@Composable
private fun ChargingScreenPreview() {
    ChargingScreen(state = ChargingUiState())
}

@Preview(name = "Charging - fara conexiune", widthDp = 1408, heightDp = 620, showBackground = true)
@Composable
private fun ChargingScreenDisconnectedPreview() {
    ChargingScreen(state = ChargingUiState(connected = false))
}

@Preview(name = "Charging - oprit", widthDp = 1408, heightDp = 620, showBackground = true)
@Composable
private fun ChargingScreenStoppedPreview() {
    ChargingScreen(
        state = ChargingUiState(
            status = ChargingStatus.STOPPED,
            minutesRemaining = 0,
            chargingPowerKw = 0,
        )
    )
}

@Preview(name = "Charging - complet", widthDp = 1408, heightDp = 620, showBackground = true)
@Composable
private fun ChargingScreenCompletedPreview() {
    ChargingScreen(
        state = ChargingUiState(
            status = ChargingStatus.COMPLETED,
            batteryPercent = 100,
            chargeLimitPercent = 100,
            minutesRemaining = 0,
            chargingPowerKw = 0,
            energyAddedKwh = 68,
            estimatedRangeKm = 520,
            sessionStartedAt = "8:15 AM",
            sessionDurationMin = 102,
            averagePowerKw = 120,
        )
    )
}
