package com.example.evchargermanager.ui.charging.dialogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.evchargermanager.ui.theme.EvColors

private val DialogBackground = Color(0xFFF4F5F7)
internal val DialogPanel = Color(0xFFFBFCFD)

private val PrimaryButton = Color(0xFF0B0B0C)

@Composable
internal fun EvDialog(
    onDismiss: () -> Unit,
    width: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .width(width)
                .clip(RoundedCornerShape(20.dp))
                .background(DialogBackground)
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
internal fun DialogTitleBar(
    title: String,
    onClose: () -> Unit,
    closeOnRight: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = EvColors.TextPrimary,
            modifier = Modifier.align(Alignment.Center)
        )
        Box(
            modifier = Modifier
                .align(if (closeOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            CloseIcon(modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun DialogButtons(
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        DialogButton(
            label = secondaryLabel,
            background = EvColors.ButtonNeutral,
            textColor = EvColors.TextPrimary,
            onClick = onSecondaryClick,
            modifier = Modifier.weight(1f)
        )
        DialogButton(
            label = primaryLabel,
            background = PrimaryButton,
            textColor = Color.White,
            onClick = onPrimaryClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DialogButton(
    label: String,
    background: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun CloseIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val w = s * 0.11f
        drawLine(
            color = color,
            start = Offset(s * 0.12f, s * 0.12f),
            end = Offset(s * 0.88f, s * 0.88f),
            strokeWidth = w,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(s * 0.88f, s * 0.12f),
            end = Offset(s * 0.12f, s * 0.88f),
            strokeWidth = w,
            cap = StrokeCap.Round
        )
    }
}
