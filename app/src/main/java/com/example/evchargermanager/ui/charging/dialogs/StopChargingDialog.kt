package com.example.evchargermanager.ui.charging.dialogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargermanager.ui.theme.EvColors

private val Danger = Color(0xFFE5393F)

/** Confirmare inainte de oprirea incarcarii. */
@Composable
fun StopChargingDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    EvDialog(onDismiss = onDismiss, width = 620.dp) {
        DialogTitleBar(title = "Stop Charging", onClose = onDismiss)
        Spacer(Modifier.height(10.dp))
        StopChargingBadge(modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Are you sure you want to stop charging?",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = EvColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Charging will stop now. You can resume charging\nat any time by tapping Start Charging.",
            fontSize = 18.sp,
            color = EvColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        DialogButtons(
            secondaryLabel = "Cancel",
            onSecondaryClick = onDismiss,
            primaryLabel = "Stop Charging",
            onPrimaryClick = onConfirm
        )
    }
}

/** Cerc rosu cu fulger si un mic semn de pauza. */
@Composable
private fun StopChargingBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        drawCircle(
            color = Danger,
            radius = s * 0.44f,
            style = Stroke(width = s * 0.03f)
        )
        val bolt = Path().apply {
            moveTo(s * 0.54f, s * 0.22f)
            lineTo(s * 0.36f, s * 0.54f)
            lineTo(s * 0.49f, s * 0.54f)
            lineTo(s * 0.45f, s * 0.78f)
            lineTo(s * 0.64f, s * 0.44f)
            lineTo(s * 0.51f, s * 0.44f)
            close()
        }
        drawPath(path = bolt, color = Danger.copy(alpha = 0.75f))

        val pauseCenter = Offset(s * 0.76f, s * 0.78f)
        drawCircle(color = Danger, radius = s * 0.15f, center = pauseCenter)
        drawLine(
            color = Color.White,
            start = Offset(pauseCenter.x - s * 0.045f, pauseCenter.y - s * 0.06f),
            end = Offset(pauseCenter.x - s * 0.045f, pauseCenter.y + s * 0.06f),
            strokeWidth = s * 0.04f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(pauseCenter.x + s * 0.045f, pauseCenter.y - s * 0.06f),
            end = Offset(pauseCenter.x + s * 0.045f, pauseCenter.y + s * 0.06f),
            strokeWidth = s * 0.04f,
            cap = StrokeCap.Round
        )
    }
}
