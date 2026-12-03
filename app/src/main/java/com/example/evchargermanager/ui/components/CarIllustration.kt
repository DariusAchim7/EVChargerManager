package com.example.evchargermanager.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.evchargermanager.R
import kotlin.math.roundToInt

// Imaginea (car_ev_side.png) are 1300 x 346 px. Coordonatele de mai jos sunt in pixelii ei.
private const val CAR_IMAGE_WIDTH = 1300f
private const val CAR_IMAGE_HEIGHT = 346f

// Suprafata bateriei din imagine, ca trapez: stanga-sus, dreapta-sus, dreapta-jos, stanga-jos.
// Desenul de mai jos acopera bateria din imagine (care are un nivel fix) cu una care se umple dinamic.
private val PackTopLeft = Offset(396f, 185f)
private val PackTopRight = Offset(722f, 185f)
private val PackBottomRight = Offset(742f, 257f)
private val PackBottomLeft = Offset(358f, 257f)

private val PackEmpty = Color(0xFF2A2D31)
private val ChargeFill = Color(0xFF11E272)
private val ChargeFillEdge = Color(0xFF1E8A5C)

// Cablul iese din imagine pe marginea dreapta, intre y = 292 si y = 297 (in pixelii imaginii).
// De acolo il prelungim cu o linie, pana la marginea ecranului.
private const val CABLE_TOP = 292f
private const val CABLE_BOTTOM = 297f
private val CableTopColor = Color(0xFF17C675)
private val CableMidColor = Color(0xFF0AB95A)
private val CableBottomColor = Color(0xFF0D683A)

/**
 * Masina din lateral, cu bateria vizibila dedesubt, centrata pe latimea primita.
 * Imaginea e decupata din mockup; bateria o desenam noi, umpluta verde pana la
 * [batteryPercent]. [carWidthFraction] e partea din latime ocupata de masina.
 * Cablul se prelungeste pana la marginea zonei, plus [cableOverflow] (de obicei paddingul ecranului).
 */
@Composable
fun CarIllustration(
    batteryPercent: Int,
    modifier: Modifier = Modifier,
    carWidthFraction: Float = 0.62f,
    cableOverflow: Dp = 0.dp,
) {
    val image = ImageBitmap.imageResource(R.drawable.car_ev_side)

    // Umplerea bateriei aluneca lin intre doua valori, in loc sa sara.
    val fraction by animateFloatAsState(
        targetValue = batteryPercent.coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 900, easing = LinearEasing),
        label = "batteryFill"
    )

    // Inaltimea canvasului = inaltimea masinii, deci raportul depinde de fractia aleasa.
    val aspect = CAR_IMAGE_WIDTH / (carWidthFraction * CAR_IMAGE_HEIGHT)

    Canvas(modifier = modifier.aspectRatio(aspect)) {
        val carWidth = size.width * carWidthFraction
        val carLeft = (size.width - carWidth) / 2f
        val scale = carWidth / CAR_IMAGE_WIDTH

        drawImage(
            image = image,
            dstOffset = IntOffset(carLeft.roundToInt(), 0),
            dstSize = IntSize(carWidth.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.High
        )
        drawCableExtension(carLeft + carWidth, scale, cableOverflow.toPx())
        drawBattery(fraction, carLeft, scale)
    }
}

private fun DrawScope.drawCableExtension(startX: Float, scale: Float, overflow: Float) {
    val top = CABLE_TOP * scale
    val height = (CABLE_BOTTOM - CABLE_TOP) * scale
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(CableTopColor, CableMidColor, CableBottomColor),
            startY = top,
            endY = top + height
        ),
        // Pornim cu un pixel inainte, ca sa nu ramana o linie fina intre imagine si prelungire.
        topLeft = Offset(startX - 1f, top),
        size = Size(size.width - startX + overflow + 1f, height)
    )
}

private fun DrawScope.drawBattery(fraction: Float, carLeft: Float, scale: Float) {
    fun toCanvas(p: Offset) = Offset(carLeft + p.x * scale, p.y * scale)

    val topLeft = toCanvas(PackTopLeft)
    val topRight = toCanvas(PackTopRight)
    val bottomRight = toCanvas(PackBottomRight)
    val bottomLeft = toCanvas(PackBottomLeft)

    // Fundalul bateriei: acopera si umplerea fixa din imagine.
    val pack = Path().apply {
        moveTo(topLeft.x, topLeft.y)
        lineTo(topRight.x, topRight.y)
        lineTo(bottomRight.x, bottomRight.y)
        lineTo(bottomLeft.x, bottomLeft.y)
        close()
    }
    drawPath(path = pack, color = PackEmpty)

    if (fraction <= 0f) return

    val fillTop = lerp(topLeft, topRight, fraction)
    val fillBottom = lerp(bottomLeft, bottomRight, fraction)
    val fill = Path().apply {
        moveTo(topLeft.x, topLeft.y)
        lineTo(fillTop.x, fillTop.y)
        lineTo(fillBottom.x, fillBottom.y)
        lineTo(bottomLeft.x, bottomLeft.y)
        close()
    }
    // Verde plin, cu o margine mai inchisa spre capatul umplerii.
    drawPath(
        path = fill,
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to ChargeFill,
                0.85f to ChargeFill,
                1f to ChargeFillEdge,
            ),
            startX = bottomLeft.x,
            endX = maxOf(fillTop.x, fillBottom.x)
        )
    )
}
