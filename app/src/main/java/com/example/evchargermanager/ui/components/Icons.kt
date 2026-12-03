package com.example.evchargermanager.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.evchargermanager.ui.theme.EvColors

// Iconite desenate in cod, ca sa nu depindem de biblioteca material-icons.

@Composable
fun ClockIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val w = s * 0.09f
        drawCircle(color = color, radius = s * 0.42f, style = Stroke(width = w))
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, center.y - s * 0.24f),
            strokeWidth = w,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x + s * 0.16f, center.y + s * 0.10f),
            strokeWidth = w,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CalendarIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val w = s * 0.09f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.12f, s * 0.18f),
            size = Size(s * 0.76f, s * 0.70f),
            cornerRadius = CornerRadius(s * 0.10f, s * 0.10f),
            style = Stroke(width = w)
        )
        drawLine(
            color = color,
            start = Offset(s * 0.12f, s * 0.40f),
            end = Offset(s * 0.88f, s * 0.40f),
            strokeWidth = w
        )
        drawLine(
            color = color,
            start = Offset(s * 0.32f, s * 0.08f),
            end = Offset(s * 0.32f, s * 0.24f),
            strokeWidth = w,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(s * 0.68f, s * 0.08f),
            end = Offset(s * 0.68f, s * 0.24f),
            strokeWidth = w,
            cap = StrokeCap.Round
        )
        val dot = s * 0.045f
        drawCircle(color = color, radius = dot, center = Offset(s * 0.36f, s * 0.57f))
        drawCircle(color = color, radius = dot, center = Offset(s * 0.50f, s * 0.57f))
        drawCircle(color = color, radius = dot, center = Offset(s * 0.64f, s * 0.57f))
        drawCircle(color = color, radius = dot, center = Offset(s * 0.36f, s * 0.72f))
        drawCircle(color = color, radius = dot, center = Offset(s * 0.50f, s * 0.72f))
    }
}

@Composable
fun ChevronRightIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val path = Path().apply {
            moveTo(s * 0.36f, s * 0.20f)
            lineTo(s * 0.64f, s * 0.50f)
            lineTo(s * 0.36f, s * 0.80f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun InfoIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val w = s * 0.09f
        drawCircle(color = color, radius = s * 0.42f, style = Stroke(width = w))
        drawLine(
            color = color,
            start = Offset(s * 0.50f, s * 0.46f),
            end = Offset(s * 0.50f, s * 0.70f),
            strokeWidth = w,
            cap = StrokeCap.Round
        )
        drawCircle(color = color, radius = s * 0.055f, center = Offset(s * 0.50f, s * 0.31f))
    }
}

@Composable
fun TrendIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val path = Path().apply {
            moveTo(s * 0.10f, s * 0.74f)
            lineTo(s * 0.38f, s * 0.42f)
            lineTo(s * 0.56f, s * 0.60f)
            lineTo(s * 0.90f, s * 0.24f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = s * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ChevronUpIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val path = Path().apply {
            moveTo(s * 0.20f, s * 0.64f)
            lineTo(s * 0.50f, s * 0.36f)
            lineTo(s * 0.80f, s * 0.64f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ChevronDownIcon(
    modifier: Modifier = Modifier,
    color: Color = EvColors.TextPrimary,
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val path = Path().apply {
            moveTo(s * 0.20f, s * 0.36f)
            lineTo(s * 0.50f, s * 0.64f)
            lineTo(s * 0.80f, s * 0.36f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
