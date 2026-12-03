package com.example.evchargermanager.ui.charging.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.ui.components.ChevronDownIcon
import com.example.evchargermanager.ui.components.ChevronUpIcon
import com.example.evchargermanager.ui.components.EvSwitch
import com.example.evchargermanager.ui.components.InfoIcon
import com.example.evchargermanager.ui.theme.EvColors
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Locale

private const val MINUTE_STEP = 5
private const val DISABLED_ALPHA = 0.4f

private val PickerBackground = Color(0xFFE3E6EA)
private val TimeFieldWidth = 72.dp
private val SeparatorWidth = 28.dp
private val MeridiemWidth = 96.dp

private val WeekDays = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
)

/** Programarea incarcarii: pornire la o ora fixa, in zilele alese. */
@Composable
fun ScheduledChargingDialog(
    schedule: ChargeSchedule,
    onDismiss: () -> Unit,
    onSave: (ChargeSchedule) -> Unit,
) {
    var enabled by remember { mutableStateOf(schedule.enabled) }
    var hour12 by remember { mutableIntStateOf(toHour12(schedule.startTime.hour)) }
    var minute by remember { mutableIntStateOf(schedule.startTime.minute) }
    var isPm by remember { mutableStateOf(schedule.startTime.hour >= 12) }
    var days by remember { mutableStateOf(schedule.days) }

    EvDialog(onDismiss = onDismiss, width = 720.dp) {
        DialogTitleBar(title = "Scheduled Charging", onClose = onDismiss)

        // Continutul deruleaza daca nu incape pe inaltimea ecranului.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Schedule when your vehicle starts charging. " +
                    "Charging will begin at the selected time when plugged in.",
                fontSize = 15.sp,
                color = EvColors.TextSecondary
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DialogPanel)
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Scheduled Charging",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = EvColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                EvSwitch(checked = enabled, onCheckedChange = { enabled = it })
            }

            Spacer(Modifier.height(8.dp))

            // Ora si zilele se estompeaza cand programarea e oprita.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (enabled) 1f else DISABLED_ALPHA)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DialogPanel)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Start Charging At",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = EvColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TimePicker(
                        hour12 = hour12,
                        minute = minute,
                        isPm = isPm,
                        enabled = enabled,
                        onHourChange = { hour12 = it },
                        onMinuteChange = { minute = it },
                        onMeridiemToggle = { isPm = !isPm },
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Repeat",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = EvColors.TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (day in WeekDays) {
                        DayChip(
                            day = day,
                            selected = day in days,
                            enabled = enabled,
                            onClick = { days = if (day in days) days - day else days + day },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Top) {
                InfoIcon(
                    modifier = Modifier.size(24.dp),
                    color = EvColors.TextSecondary
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Good to know",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = EvColors.TextPrimary
                    )
                    Text(
                        text = "Charging starts at the scheduled time when plugged in. " +
                            "You can still charge manually at any time.",
                        fontSize = 14.sp,
                        color = EvColors.TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        DialogButtons(
            secondaryLabel = "Cancel",
            onSecondaryClick = onDismiss,
            primaryLabel = "Save",
            onPrimaryClick = {
                onSave(
                    ChargeSchedule(
                        enabled = enabled,
                        startTime = LocalTime.of(toHour24(hour12, isPm), minute),
                        days = days,
                    )
                )
            }
        )
    }
}

/** Selector de ora: sageti sus/jos pentru ora si minut, atingere pe AM/PM pentru a-l comuta. */
@Composable
private fun TimePicker(
    hour12: Int,
    minute: Int,
    isPm: Boolean,
    enabled: Boolean,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onMeridiemToggle: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(
                up = true,
                enabled = enabled,
                onClick = { onHourChange(if (hour12 == 12) 1 else hour12 + 1) },
                modifier = Modifier.width(TimeFieldWidth)
            )
            Spacer(Modifier.width(SeparatorWidth))
            StepButton(
                up = true,
                enabled = enabled,
                onClick = { onMinuteChange((minute + MINUTE_STEP) % 60) },
                modifier = Modifier.width(TimeFieldWidth)
            )
            Spacer(Modifier.width(MeridiemWidth))
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(PickerBackground),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimeText(text = hour12.toString(), modifier = Modifier.width(TimeFieldWidth))
            TimeText(text = ":", modifier = Modifier.width(SeparatorWidth))
            TimeText(
                text = minute.toString().padStart(2, '0'),
                modifier = Modifier.width(TimeFieldWidth)
            )
            TimeText(
                text = if (isPm) "PM" else "AM",
                modifier = Modifier
                    .width(MeridiemWidth)
                    .clickable(enabled = enabled, onClick = onMeridiemToggle)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(
                up = false,
                enabled = enabled,
                onClick = { onHourChange(if (hour12 == 1) 12 else hour12 - 1) },
                modifier = Modifier.width(TimeFieldWidth)
            )
            Spacer(Modifier.width(SeparatorWidth))
            StepButton(
                up = false,
                enabled = enabled,
                onClick = { onMinuteChange((minute - MINUTE_STEP + 60) % 60) },
                modifier = Modifier.width(TimeFieldWidth)
            )
            Spacer(Modifier.width(MeridiemWidth))
        }
    }
}

@Composable
private fun TimeText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.height(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium,
            color = EvColors.TextPrimary
        )
    }
}

@Composable
private fun StepButton(
    up: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (up) {
            ChevronUpIcon(modifier = Modifier.size(22.dp), color = EvColors.TextSecondary)
        } else {
            ChevronDownIcon(modifier = Modifier.size(22.dp), color = EvColors.TextSecondary)
        }
    }
}

@Composable
private fun DayChip(
    day: DayOfWeek,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) EvColors.GreenDark else PickerBackground)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH),
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) Color.White else EvColors.TextSecondary
        )
    }
}

/** 0 -> 12, 13 -> 1, 23 -> 11 */
private fun toHour12(hour24: Int): Int = (hour24 + 11) % 12 + 1

/** (12, AM) -> 0, (12, PM) -> 12, (11, PM) -> 23 */
private fun toHour24(hour12: Int, isPm: Boolean): Int = hour12 % 12 + if (isPm) 12 else 0
