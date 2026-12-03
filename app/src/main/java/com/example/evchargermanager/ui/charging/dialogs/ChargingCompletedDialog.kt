package com.example.evchargermanager.ui.charging.dialogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargermanager.ui.theme.EvColors

/** Apare cand bateria a ajuns la limita setata. */
@Composable
fun ChargingCompletedDialog(
    onDismiss: () -> Unit,
) {
    EvDialog(onDismiss = onDismiss, width = 580.dp) {
        DialogTitleBar(title = "", onClose = onDismiss, closeOnRight = true)
        CompletedBadge(modifier = Modifier.size(92.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Charging completed",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = EvColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your vehicle has reached the set charge limit.\nYou can now unplug the charging cable.",
            fontSize = 18.sp,
            color = EvColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        DialogButtons(
            secondaryLabel = "Close",
            onSecondaryClick = onDismiss,
            primaryLabel = "OK",
            onPrimaryClick = onDismiss
        )
    }
}

/** Cerc verde cu bifa alba. */
@Composable
private fun CompletedBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        drawCircle(color = EvColors.GreenDark, radius = s * 0.48f)
        val check = Path().apply {
            moveTo(s * 0.30f, s * 0.52f)
            lineTo(s * 0.44f, s * 0.66f)
            lineTo(s * 0.71f, s * 0.37f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
