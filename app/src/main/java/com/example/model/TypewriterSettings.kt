package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.R

enum class EditorTextAlignment(val id: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right");

    fun toComposeTextAlign(): TextAlign = when (this) {
        LEFT -> TextAlign.Left
        CENTER -> TextAlign.Center
        RIGHT -> TextAlign.Right
    }

    fun next(): EditorTextAlignment = when (this) {
        LEFT -> CENTER
        CENTER -> RIGHT
        RIGHT -> LEFT
    }

    companion object {
        fun fromId(id: String): EditorTextAlignment =
            entries.firstOrNull { it.id == id } ?: LEFT
    }
}

enum class TypewriterFont(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val fontRes: Int,
) {
    SPECIAL_ELITE(
        id = "special_elite",
        displayName = "Special Elite",
        subtitle = "Distressed vintage ribbon",
        fontRes = R.font.special_elite,
    ),
    COURIER_PRIME(
        id = "courier_prime",
        displayName = "Courier Prime",
        subtitle = "Classic screenplay typewriter",
        fontRes = R.font.courier_prime,
    ),
    IBM_PLEX_MONO(
        id = "ibm_plex_mono",
        displayName = "IBM Plex Mono",
        subtitle = "Editorial modernist mono",
        fontRes = R.font.ibm_plex_mono,
    ),
    JETBRAINS_MONO(
        id = "jetbrains_mono",
        displayName = "JetBrains Mono",
        subtitle = "Crisp precision monospaced",
        fontRes = R.font.jetbrains_mono,
    ),
    LIBRE_BASKERVILLE(
        id = "libre_baskerville",
        displayName = "Libre Baskerville",
        subtitle = "Warm literary book serif",
        fontRes = R.font.libre_baskerville,
    ),
    PLAYFAIR_DISPLAY(
        id = "playfair_display",
        displayName = "Playfair Display",
        subtitle = "High-contrast editorial display",
        fontRes = R.font.playfair_display,
    ),
    CRIMSON_TEXT(
        id = "crimson_text",
        displayName = "Crimson Text",
        subtitle = "Klasik, buku lama",
        fontRes = R.font.crimson_text,
    ),
    LORA(
        id = "lora",
        displayName = "Lora",
        subtitle = "Klasik modern",
        fontRes = R.font.lora,
    ),
    GELASIO(
        id = "gelasio",
        displayName = "Gelasio",
        subtitle = "Mirip Georgia",
        fontRes = R.font.gelasio,
    ),
    LIBERATION_SERIF(
        id = "liberation_serif",
        displayName = "Liberation Serif",
        subtitle = "Normal, mirip Times New Roman",
        fontRes = R.font.liberation_serif,
    ),
    LIBERATION_SANS(
        id = "liberation_sans",
        displayName = "Liberation Sans",
        subtitle = "Normal, mirip Arial",
        fontRes = R.font.liberation_sans,
    ),
    CARLITO(
        id = "carlito",
        displayName = "Carlito",
        subtitle = "Normal, mirip Calibri",
        fontRes = R.font.carlito,
    ),
    OPEN_SANS(
        id = "open_sans",
        displayName = "Open Sans",
        subtitle = "Normal, bersih",
        fontRes = R.font.open_sans,
    );

    fun toFontFamily(): FontFamily = FontFamily(Font(fontRes, FontWeight.Normal))

    companion object {
        fun fromId(id: String): TypewriterFont =
            entries.firstOrNull { it.id == id } ?: COURIER_PRIME
    }
}

/**
 * Five unified LNtyping V3.1 themes (retaining existing v1 preset IDs so saved settings migrate cleanly).
 */
enum class TypewriterPreset(
    val id: String,
    val displayName: String,
    val backgroundColorHex: Long,
    val paperColorHex: Long,
    val inkColorHex: Long,
    val spotlightTintHex: Long,
    val accentHex: Long,
    val isDarkAppearance: Boolean,
    val spotlightIntensity: Float,
    val spotlightWarmth: Float,
) {
    MIDNIGHT_TYPEWRITER(
        id = "midnight_writer",
        displayName = "Midnight Typewriter",
        backgroundColorHex = 0xFF0A0D12,
        paperColorHex = 0xFF171B22,
        inkColorHex = 0xFFEAE3D5,
        spotlightTintHex = 0xFFFFDFAB,
        accentHex = 0xFFC5A065,
        isDarkAppearance = true,
        spotlightIntensity = 0.40f,
        spotlightWarmth = 0.65f,
    ),
    VINTAGE_STUDIO(
        id = "vintage_paper",
        displayName = "Vintage Studio",
        backgroundColorHex = 0xFF1A140F,
        paperColorHex = 0xFFEFE1C4,
        inkColorHex = 0xFF2D2117,
        spotlightTintHex = 0xFFFFDA94,
        accentHex = 0xFFC89B5B,
        isDarkAppearance = true,
        spotlightIntensity = 0.48f,
        spotlightWarmth = 0.85f,
    ),
    SOFT_CREAM(
        id = "minimal_cream",
        displayName = "Soft Cream",
        backgroundColorHex = 0xFFE9E3D8,
        paperColorHex = 0xFFFDFBF6,
        inkColorHex = 0xFF1E1D1B,
        spotlightTintHex = 0xFFFFF1D0,
        accentHex = 0xFF8C6D3F,
        isDarkAppearance = false,
        spotlightIntensity = 0.18f,
        spotlightWarmth = 0.45f,
    ),
    PURE_OLED(
        id = "oled_black",
        displayName = "Pure OLED",
        backgroundColorHex = 0xFF000000,
        paperColorHex = 0xFF09090B,
        inkColorHex = 0xFFEAE4D7,
        spotlightTintHex = 0xFFF6D696,
        accentHex = 0xFFC5A065,
        isDarkAppearance = true,
        spotlightIntensity = 0.44f,
        spotlightWarmth = 0.72f,
    ),
    WARM_EVENING(
        id = "classic_typewriter",
        displayName = "Warm Evening",
        backgroundColorHex = 0xFF0F0E0C,
        paperColorHex = 0xFFF5EFE0,
        inkColorHex = 0xFF231F1A,
        spotlightTintHex = 0xFFFFE2AC,
        accentHex = 0xFFC9A362,
        isDarkAppearance = true,
        spotlightIntensity = 0.45f,
        spotlightWarmth = 0.78f,
    );

    companion object {
        fun fromId(id: String): TypewriterPreset =
            entries.firstOrNull { it.id == id } ?: WARM_EVENING
    }
}

data class TypewriterSettings(
    val presetId: String = TypewriterPreset.WARM_EVENING.id,
    val backgroundColorHex: Long = TypewriterPreset.WARM_EVENING.backgroundColorHex,
    val paperColorHex: Long = TypewriterPreset.WARM_EVENING.paperColorHex,
    val inkColorHex: Long = TypewriterPreset.WARM_EVENING.inkColorHex,
    val spotlightTintHex: Long = TypewriterPreset.WARM_EVENING.spotlightTintHex,
    val accentColorHex: Long = TypewriterPreset.WARM_EVENING.accentHex,
    val isDarkAppearance: Boolean = true,
    val fontFamily: TypewriterFont = TypewriterFont.COURIER_PRIME,
    val fontSizeSp: Float = 17f,
    val lineSpacingMultiplier: Float = 1.65f,
    val paperWidthDp: Float = 680f,
    val textAlignment: EditorTextAlignment = EditorTextAlignment.LEFT,
    val titleAlignment: EditorTextAlignment = EditorTextAlignment.LEFT,
    val spotlightEnabled: Boolean = false,
    val spotlightIntensity: Float = 0.45f,
    val spotlightSizeDp: Float = 260f,
    val spotlightWarmth: Float = 0.78f,
    val carriageEnabled: Boolean = true,
    val typingSoundEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val typewriterAnimationEnabled: Boolean = true,
    val autoCenterLineEnabled: Boolean = true,
    val bookLinesEnabled: Boolean = true,
    val showVirtualKeyboard: Boolean = false,
    val defaultAuthorName: String = "",
    val lastDocumentId: Long = -1L,
    val hasCompletedWelcome: Boolean = false,
) {
    val backgroundColor: Color get() = Color(backgroundColorHex)
    val paperColor: Color get() = Color(paperColorHex)
    val inkColor: Color get() = Color(inkColorHex)
    val accentColor: Color get() = Color(accentColorHex)

    /** Dynamically blends spotlight tint between cool tungsten white and warm golden amber based on warmth slider. */
    val spotlightTintColor: Color
        get() {
            val w = spotlightWarmth.coerceIn(0f, 1f)
            val r = (0xF7 + (0xFF - 0xF7) * w).toInt().coerceIn(0, 255)
            val g = (0xF4 + (0xD2 - 0xF4) * w).toInt().coerceIn(0, 255)
            val b = (0xEC + (0x85 - 0xEC) * w).toInt().coerceIn(0, 255)
            return Color(red = r, green = g, blue = b)
        }

    val isPaperDark: Boolean
        get() {
            val r = ((paperColorHex shr 16) and 0xFF) / 255f
            val g = ((paperColorHex shr 8) and 0xFF) / 255f
            val b = (paperColorHex and 0xFF) / 255f
            return (0.299f * r + 0.587f * g + 0.114f * b) < 0.45f
        }

    fun withPreset(preset: TypewriterPreset): TypewriterSettings = copy(
        presetId = preset.id,
        backgroundColorHex = preset.backgroundColorHex,
        paperColorHex = preset.paperColorHex,
        inkColorHex = preset.inkColorHex,
        spotlightTintHex = preset.spotlightTintHex,
        accentColorHex = preset.accentHex,
        isDarkAppearance = preset.isDarkAppearance,
        spotlightIntensity = preset.spotlightIntensity,
        spotlightWarmth = preset.spotlightWarmth,
    )
}

object ColorSwatches {
    val paperOptions = listOf(
        "Warm Ivory" to 0xFFF5EFE0L,
        "Crisp Cream" to 0xFFFDFBF6L,
        "Aged Parchment" to 0xFFEFE1C4L,
        "Soft Linen" to 0xFFEDE7DBL,
        "Night Slate" to 0xFF171B22L,
        "Pure Obsidian" to 0xFF09090BL,
    )

    val backgroundOptions = listOf(
        "OLED Black" to 0xFF000000L,
        "Charcoal" to 0xFF0F0E0CL,
        "Walnut" to 0xFF1A140FL,
        "Midnight" to 0xFF0A0D12L,
        "Warm Stone" to 0xFFE9E3D8L,
        "Soft Mist" to 0xFFF4F1EBL,
    )

    val inkOptions = listOf(
        "Espresso" to 0xFF231F1AL,
        "Sepia" to 0xFF3E2C1EL,
        "Charcoal" to 0xFF141414L,
        "Ivory" to 0xFFF5EFE0L,
        "Warm Cream" to 0xFFEAE3D5L,
        "Brass" to 0xFFC5A065L,
    )

    fun inkForPaper(paperHex: Long): Long {
        val r = ((paperHex shr 16) and 0xFF) / 255f
        val g = ((paperHex shr 8) and 0xFF) / 255f
        val b = (paperHex and 0xFF) / 255f
        val luminance = 0.299f * r + 0.587f * g + 0.114f * b
        return if (luminance < 0.45f) 0xFFEAE3D5L else 0xFF231F1AL
    }
}
