package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LNtypingTheme(
    darkTheme: Boolean = true,
    accentColor: Color = WarmBrass,
    backgroundColor: Color = if (darkTheme) DeskCharcoal else DeskStoneLight,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF1A1610),
            primaryContainer = accentColor.copy(alpha = 0.18f),
            onPrimaryContainer = WarmBrassLight,
            secondary = InkMutedDark,
            onSecondary = DeskCharcoal,
            background = backgroundColor,
            onBackground = PaperIvory,
            surface = DeskSurfaceDark,
            onSurface = PaperIvory,
            surfaceVariant = DeskElevatedDark,
            onSurfaceVariant = InkMutedDark,
            outline = PaperIvory.copy(alpha = 0.14f),
            outlineVariant = PaperIvory.copy(alpha = 0.08f),
            error = DestructiveRed,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFFFAF6EE),
            primaryContainer = accentColor.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF3E2D13),
            secondary = InkMutedLight,
            onSecondary = Color.White,
            background = backgroundColor,
            onBackground = InkEspresso,
            surface = DeskSurfaceLight,
            onSurface = InkEspresso,
            surfaceVariant = DeskElevatedLight,
            onSurfaceVariant = InkMutedLight,
            outline = InkEspresso.copy(alpha = 0.14f),
            outlineVariant = InkEspresso.copy(alpha = 0.08f),
            error = DestructiveRed,
            onError = Color.White,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = {
            // Inside MaterialTheme, which would otherwise set the plain ripple again.
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.foundation.LocalIndication provides com.example.ui.components.SmoothIndication,
                content = content,
            )
        },
    )
}
