package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/**
 * Pure vector-rendered horizontal mechanical typewriter carriage rail.
 * Synchronizes smoothly with the real editor caret horizontal position and line changes.
 */
@Composable
fun MechanicalCarriageRail(
    caretProgressX: Float, // 0f..1f normalized across writing line width
    keystrokePulse: Long,
    isReturnPulse: Boolean,
    isSaving: Boolean,
    isDarkDesk: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val smoothedX by animateFloatAsState(
        targetValue = caretProgressX.coerceIn(0f, 1f),
        animationSpec = spring(
            stiffness = if (isReturnPulse) Spring.StiffnessLow else Spring.StiffnessMedium,
            dampingRatio = if (isReturnPulse) 0.72f else 0.88f,
        ),
        label = "carriage_head_x",
    )

    val strikeGlow = remember { Animatable(0f) }
    LaunchedEffect(keystrokePulse) {
        if (keystrokePulse > 0L) {
            strikeGlow.snapTo(1f)
            strikeGlow.animateTo(0f, tween(if (isReturnPulse) 420 else 190))
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
    ) {
        val w = size.width
        val h = size.height
        val endCapW = 14.dp.toPx()
        val railLeft = endCapW
        val railRight = w - endCapW
        val railWidth = (railRight - railLeft).coerceAtLeast(24f)
        val railCenterY = h * 0.50f

        // 1. Subtle cast shadow below mechanical rail
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = if (isDarkDesk) 0.55f else 0.22f),
                    Color.Transparent,
                ),
                startY = railCenterY + 2f,
                endY = h,
            ),
            topLeft = Offset(railLeft - 4f, railCenterY + 2f),
            size = Size(railWidth + 8f, h * 0.42f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // 2. Dark rear recessed slot housing
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A0908),
                    Color(0xFF211E1A),
                    Color(0xFF14120F),
                ),
                startY = railCenterY - 7.dp.toPx(),
                endY = railCenterY + 7.dp.toPx(),
            ),
            topLeft = Offset(railLeft, railCenterY - 6.dp.toPx()),
            size = Size(railWidth, 12.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )

        // 3. Brushed metallic horizontal steel guide rod
        val rodHeight = 4.5.dp.toPx()
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF565148),
                    Color(0xFFE6DEC8),
                    Color(0xFFA29988),
                    Color(0xFF3E3A34),
                ),
                startY = railCenterY - rodHeight / 2f,
                endY = railCenterY + rodHeight / 2f,
            ),
            topLeft = Offset(railLeft, railCenterY - rodHeight / 2f),
            size = Size(railWidth, rodHeight),
            cornerRadius = CornerRadius(rodHeight / 2f, rodHeight / 2f),
        )

        // 4. Fine ruler tick marks engraved across rail
        val tickCount = 24
        for (i in 0..tickCount) {
            val tx = railLeft + (railWidth * i / tickCount)
            val isMajor = i % 4 == 0
            drawLine(
                color = Color(0xFFD6CCB6).copy(alpha = if (isMajor) 0.45f else 0.20f),
                start = Offset(tx, railCenterY + 7.dp.toPx()),
                end = Offset(tx, railCenterY + if (isMajor) 11.dp.toPx() else 9.dp.toPx()),
                strokeWidth = if (isMajor) 1.4f else 0.9f,
                cap = StrokeCap.Round,
            )
        }

        // 5. Left & right machined brass carriage end-caps
        val capHeight = 18.dp.toPx()
        val capBrush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF4F4028),
                Color(0xFFD2AF72),
                Color(0xFF9F7E48),
                Color(0xFF3A2E1B),
            ),
            startY = railCenterY - capHeight / 2f,
            endY = railCenterY + capHeight / 2f,
        )
        drawRoundRect(
            brush = capBrush,
            topLeft = Offset(0f, railCenterY - capHeight / 2f),
            size = Size(endCapW, capHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
        drawRoundRect(
            brush = capBrush,
            topLeft = Offset(w - endCapW, railCenterY - capHeight / 2f),
            size = Size(endCapW, capHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )

        // Left carriage return lever knob hint
        drawCircle(
            color = accentColor.copy(alpha = 0.72f),
            radius = 2.6.dp.toPx(),
            center = Offset(endCapW / 2f, railCenterY),
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.72f),
            radius = 2.6.dp.toPx(),
            center = Offset(w - endCapW / 2f, railCenterY),
        )

        // 6. Sliding Ivory & Metallic Carriage Head synced directly to caret
        val headWidth = 36.dp.toPx()
        val headHeight = 20.dp.toPx()
        val minHeadX = railLeft + 2.dp.toPx()
        val maxHeadX = (railRight - headWidth - 2.dp.toPx()).coerceAtLeast(minHeadX)
        val headLeft = minHeadX + (maxHeadX - minHeadX) * smoothedX
        val headTop = railCenterY - headHeight / 2f
        val headCenterX = headLeft + headWidth / 2f

        // Carriage head drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = Offset(headLeft + 1.5.dp.toPx(), headTop + 3.dp.toPx()),
            size = Size(headWidth, headHeight),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )

        // Warm ivory body housing
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFAF5E8),
                    Color(0xFFE7DEC9),
                    Color(0xFFBEB39B),
                ),
                startY = headTop,
                endY = headTop + headHeight,
            ),
            topLeft = Offset(headLeft, headTop),
            size = Size(headWidth, headHeight),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )

        // Fine dark metallic collar band across carriage head
        drawRoundRect(
            color = Color(0xFF2B2721),
            topLeft = Offset(headLeft + 3.dp.toPx(), railCenterY - 2.5.dp.toPx()),
            size = Size(headWidth - 6.dp.toPx(), 5.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )

        // Downward precision caret pointer triangle
        val pointerY = headTop + headHeight
        drawLine(
            color = accentColor,
            start = Offset(headCenterX, pointerY - 2.dp.toPx()),
            end = Offset(headCenterX, pointerY + 5.dp.toPx()),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Small status indicator LEDs on carriage head
        val ledColor = when {
            isReturnPulse && strikeGlow.value > 0.1f -> Color(0xFFFFC15E)
            isSaving -> Color(0xFFE0A458)
            else -> Color(0xFF7CA87A)
        }
        // Subtle glow halo when striking keys
        if (strikeGlow.value > 0.05f) {
            drawCircle(
                color = accentColor.copy(alpha = 0.45f * strikeGlow.value),
                radius = 5.5.dp.toPx(),
                center = Offset(headLeft + 9.dp.toPx(), railCenterY),
            )
        }
        // Left LED (keystrike / autosave pulse)
        drawCircle(
            color = ledColor,
            radius = 2.1.dp.toPx(),
            center = Offset(headLeft + 9.dp.toPx(), railCenterY),
        )
        // Right brass indicator pin
        drawCircle(
            color = accentColor.copy(alpha = 0.55f + 0.45f * strikeGlow.value),
            radius = 1.9.dp.toPx(),
            center = Offset(headLeft + headWidth - 9.dp.toPx(), railCenterY),
        )
    }
}
