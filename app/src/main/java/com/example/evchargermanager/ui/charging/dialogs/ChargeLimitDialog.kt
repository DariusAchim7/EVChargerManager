package com.example.evchargermanager.ui.charging.dialogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargermanager.ui.components.InfoIcon
import com.example.evchargermanager.ui.theme.EvColors
import kotlin.math.roundToInt


private val BadgeBackground = Color(0xFFD9F5E3)

/** Alegerea nivelului maxim de incarcare (50% - 100%). */
@Composable
fun ChargeLimitDialog(
    currentLimit: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var selected by remember { mutableIntStateOf(currentLimit.coerceIn(50, 100)) }

    val caption = when {
        selected <= 80 -> "Recommended for daily use"
        selected <= 90 -> "Recommended for long trips"
        else -> "Use for maximum range"
    }

    EvDialog(onDismiss = onDismiss, width = 720.dp) {
        DialogTitleBar(title = "Charge Limit", onClose = onDismiss)

        // Continutul deruleaza daca nu incape pe inaltimea ecranului.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Set the maximum charge level for your battery. " +
                    "Charging will stop automatically when the selected limit is reached.",
                fontSize = 16.sp,
                color = EvColors.TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row {
                Text(
                    text = "$selected%",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = EvColors.TextPrimary,
                    modifier = Modifier.alignByBaseline()
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = caption,
                    fontSize = 17.sp,
                    color = EvColors.TextSecondary,
                    modifier = Modifier.alignByBaseline()
                )
            }

            // Pasi de 5%: 50, 55, ... 100
            Slider(
                value = selected.toFloat(),
                onValueChange = { selected = it.roundToInt() },
                valueRange = 50f..100f,
                steps = 9,
                colors = SliderDefaults.colors(
                    thumbColor = EvColors.TextPrimary,
                    activeTrackColor = EvColors.Green,
                    inactiveTrackColor = EvColors.Divider,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (mark in 50..100 step 10) {
                    val isCurrent = mark == selected
                    Text(
                        text = "$mark%",
                        fontSize = 15.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) EvColors.TextPrimary else EvColors.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DialogPanel)
            ) {
                LimitOption(
                    title = "50–80%",
                    subtitle = "Recommended for daily driving",
                    badge = "Best for battery health",
                    selected = selected <= 80,
                    onClick = { selected = 80 }
                )
                OptionDivider()
                LimitOption(
                    title = "90%",
                    subtitle = "Recommended for long trips",
                    badge = null,
                    selected = selected in 81..90,
                    onClick = { selected = 90 }
                )
                OptionDivider()
                LimitOption(
                    title = "100%",
                    subtitle = "Use for maximum range (e.g., before a road trip)",
                    badge = null,
                    selected = selected > 90,
                    onClick = { selected = 100 }
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                InfoIcon(
                    modifier = Modifier.size(22.dp),
                    color = EvColors.TextSecondary
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Keeping your charge limit at 80% can help extend battery lifespan over time.",
                    fontSize = 15.sp,
                    color = EvColors.TextSecondary
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        DialogButtons(
            secondaryLabel = "Cancel",
            onSecondaryClick = onDismiss,
            primaryLabel = "Save",
            onPrimaryClick = { onSave(selected) }
        )
    }
}

@Composable
private fun LimitOption(
    title: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = EvColors.TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 15.sp,
                color = EvColors.TextSecondary
            )
        }
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BadgeBackground)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = badge,
                    fontSize = 14.sp,
                    color = EvColors.GreenDark
                )
            }
            Spacer(Modifier.width(24.dp))
        }
        RadioMark(selected = selected, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun OptionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(1.dp)
            .background(EvColors.Divider)
    )
}

@Composable
private fun RadioMark(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        drawCircle(
            color = if (selected) EvColors.TextPrimary else EvColors.TextSecondary,
            radius = s * 0.44f,
            style = Stroke(width = s * 0.08f)
        )
        if (selected) {
            drawCircle(color = EvColors.TextPrimary, radius = s * 0.22f)
        }
    }
}
