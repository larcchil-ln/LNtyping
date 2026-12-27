package com.example.share

import android.text.Layout
import com.example.model.TypewriterFont

enum class ShareMode {
    QUOTE,
    PAGE,
}

enum class QuoteAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right");

    fun toLayoutAlignment(): Layout.Alignment = when (this) {
        LEFT -> Layout.Alignment.ALIGN_NORMAL
        CENTER -> Layout.Alignment.ALIGN_CENTER
        RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
    }
}

/** Curated cool & professional frame styles for shared quotes and editorial pages. */
enum class ShareFrameTheme(
    val id: String,
    val displayName: String,
) {
    NONE("none", "Minimal"),
    CLASSIC_DOUBLE("double", "Double Rule"),
    VINTAGE_CORNERS("corners", "Corners"),
    GALLERY_MAT("mat", "Gallery Mat"),
    GILDED_FOIL("gilded", "Gilded Foil"),
    MANUSCRIPT_RULE("manuscript", "Margin Rule"),
    STUDIO_FILM("film", "Studio Film"),
    POSTCARD_AIRMAIL("airmail", "Air Mail"),
}

/** Curated cool & professional studio backdrops surrounding floated pages and quote cards. */
enum class ShareBackgroundTheme(
    val id: String,
    val displayName: String,
    val topHex: Long,
    val bottomHex: Long,
    val hasSpotlight: Boolean = false,
    val hasGrain: Boolean = false,
    val floatsSheet: Boolean = true,
) {
    DEFAULT("default", "Studio", 0xFF14120F, 0xFF14120F, floatsSheet = false),
    OBSIDIAN_LAMP("obsidian", "Obsidian", 0xFF1A1712, 0xFF070706, hasSpotlight = true),
    MIDNIGHT_SLATE("slate", "Slate Navy", 0xFF1D2939, 0xFF0C111D),
    WARM_LINEN("linen", "Warm Linen", 0xFFF3ECE0, 0xFFE3D7C3, hasGrain = true),
    ESPRESSO_DESK("espresso", "Espresso", 0xFF2B2018, 0xFF140E0A, hasSpotlight = true),
    SAGE_ATELIER("sage", "Sage Stone", 0xFF2D3A34, 0xFF18221E),
    VELVET_WINE("velvet", "Velvet Ink", 0xFF331C26, 0xFF160B11),
    GOLDEN_DUSK("dusk", "Golden Dusk", 0xFF47332C, 0xFF1D1821, hasSpotlight = true),
    ARCHIVAL_GRAIN("grain", "Parchment", 0xFFEDE2CE, 0xFFD9C7AB, hasGrain = true),
}

enum class QuoteAspectRatio(val id: String, val label: String, val widthRatio: Float, val heightRatio: Float) {
    SQUARE("1:1", "1:1", 1f, 1f),
    PORTRAIT_4_5("4:5", "4:5", 4f, 5f),
    PORTRAIT_9_16("9:16", "9:16", 9f, 16f),
    LANDSCAPE_16_9("16:9", "16:9", 16f, 9f),
    CUSTOM("custom", "Custom", 3f, 4f),
}

enum class QuoteTemplate(
    val id: String,
    val displayName: String,
    val bgHex: Long,
    val textHex: Long,
    val accentHex: Long,
    val font: TypewriterFont,
    val alignment: QuoteAlignment,
    val showTexture: Boolean,
    val spotlight: Boolean = false,
) {
    CLASSIC_TYPEWRITER(
        id = "classic_typewriter",
        displayName = "Classic Typewriter",
        bgHex = 0xFFF5EFE0,
        textHex = 0xFF231F1A,
        accentHex = 0xFF8C6D3F,
        font = TypewriterFont.COURIER_PRIME,
        alignment = QuoteAlignment.LEFT,
        showTexture = true,
    ),
    MIDNIGHT(
        id = "midnight",
        displayName = "Midnight",
        bgHex = 0xFF0B0E14,
        textHex = 0xFFEAE3D5,
        accentHex = 0xFFC5A065,
        font = TypewriterFont.SPECIAL_ELITE,
        alignment = QuoteAlignment.CENTER,
        showTexture = false,
    ),
    SOFT_JOURNAL(
        id = "soft_journal",
        displayName = "Soft Journal",
        bgHex = 0xFFFBF6EA,
        textHex = 0xFF2E2720,
        accentHex = 0xFFA68B64,
        font = TypewriterFont.LIBRE_BASKERVILLE,
        alignment = QuoteAlignment.LEFT,
        showTexture = true,
    ),
    EDITORIAL(
        id = "editorial",
        displayName = "Editorial",
        bgHex = 0xFFECE6D8,
        textHex = 0xFF171512,
        accentHex = 0xFF7D5A2B,
        font = TypewriterFont.PLAYFAIR_DISPLAY,
        alignment = QuoteAlignment.LEFT,
        showTexture = false,
    ),
    MINIMAL_QUOTE(
        id = "minimal_quote",
        displayName = "Minimal Quote",
        bgHex = 0xFF141413,
        textHex = 0xFFF3EFE6,
        accentHex = 0xFFC5A065,
        font = TypewriterFont.IBM_PLEX_MONO,
        alignment = QuoteAlignment.CENTER,
        showTexture = false,
    ),
    VINTAGE_LETTER(
        id = "vintage_letter",
        displayName = "Vintage Letter",
        bgHex = 0xFFEEDEC0,
        textHex = 0xFF2C2015,
        accentHex = 0xFF7D5834,
        font = TypewriterFont.SPECIAL_ELITE,
        alignment = QuoteAlignment.LEFT,
        showTexture = true,
    ),
    DARK_POETRY(
        id = "dark_poetry",
        displayName = "Dark Poetry",
        bgHex = 0xFF060607,
        textHex = 0xFFE5DFD2,
        accentHex = 0xFFB8965E,
        font = TypewriterFont.LIBRE_BASKERVILLE,
        alignment = QuoteAlignment.LEFT,
        showTexture = false,
    ),
    WARM_EVENING(
        id = "warm_evening",
        displayName = "Warm Evening",
        bgHex = 0xFF1E1712,
        textHex = 0xFFF7EBD6,
        accentHex = 0xFFD9A860,
        font = TypewriterFont.COURIER_PRIME,
        alignment = QuoteAlignment.CENTER,
        showTexture = true,
        spotlight = true,
    ),
    CLEAN_WHITE(
        id = "clean_white",
        displayName = "Clean White",
        bgHex = 0xFFFCFCFA,
        textHex = 0xFF161614,
        accentHex = 0xFF5A5248,
        font = TypewriterFont.LIBRE_BASKERVILLE,
        alignment = QuoteAlignment.CENTER,
        showTexture = false,
    ),
    CINEMATIC_SPOTLIGHT(
        id = "cinematic_spotlight",
        displayName = "Cinematic Spotlight",
        bgHex = 0xFF050506,
        textHex = 0xFFF8F1E1,
        accentHex = 0xFFE0B870,
        font = TypewriterFont.SPECIAL_ELITE,
        alignment = QuoteAlignment.CENTER,
        showTexture = true,
        spotlight = true,
    );
}

data class QuoteDesignConfig(
    val template: QuoteTemplate = QuoteTemplate.CLASSIC_TYPEWRITER,
    val quoteText: String = "",
    val authorName: String = "",
    val dateText: String = "",
    val font: TypewriterFont = QuoteTemplate.CLASSIC_TYPEWRITER.font,
    val fontSizeSp: Float = 36f,
    val boldWeight: Boolean = false,
    val alignment: QuoteAlignment = QuoteTemplate.CLASSIC_TYPEWRITER.alignment,
    val textColorHex: Long = QuoteTemplate.CLASSIC_TYPEWRITER.textHex,
    val bgColorHex: Long = QuoteTemplate.CLASSIC_TYPEWRITER.bgHex,
    val accentColorHex: Long = QuoteTemplate.CLASSIC_TYPEWRITER.accentHex,
    val showPaperTexture: Boolean = true,
    val marginPercent: Float = 0.11f,
    val lineSpacingMultiplier: Float = 1.45f,
    val showBranding: Boolean = true,
    val showDate: Boolean = true,
    val aspectRatio: QuoteAspectRatio = QuoteAspectRatio.PORTRAIT_4_5,
    val customWidthRatio: Float = 4f,
    val customHeightRatio: Float = 5f,
    val frameTheme: ShareFrameTheme = ShareFrameTheme.NONE,
    val backgroundTheme: ShareBackgroundTheme = ShareBackgroundTheme.DEFAULT,
) {
    val effectiveAspectRatio: Float
        get() = if (aspectRatio == QuoteAspectRatio.CUSTOM) {
            (customWidthRatio / customHeightRatio.coerceAtLeast(0.5f)).coerceIn(0.4f, 2.5f)
        } else {
            aspectRatio.widthRatio / aspectRatio.heightRatio
        }

    fun applyTemplate(t: QuoteTemplate): QuoteDesignConfig = copy(
        template = t,
        font = t.font,
        alignment = t.alignment,
        textColorHex = t.textHex,
        bgColorHex = t.bgHex,
        accentColorHex = t.accentHex,
        showPaperTexture = t.showTexture,
    )
}

enum class EditorialPageTemplate(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val outerBgHex: Long,
    val paperBgHex: Long,
    val inkHex: Long,
    val accentHex: Long,
    val font: TypewriterFont,
    val titleFont: TypewriterFont,
    val showBorder: Boolean,
    val showHeaderLine: Boolean,
    val showFooterLine: Boolean,
    val showSeparator: Boolean,
    val showTexture: Boolean,
    val isCinematicSurround: Boolean = false,
) {
    TYPEWRITER_MANUSCRIPT(
        id = "typewriter_manuscript",
        displayName = "Typewriter Manuscript",
        subtitle = "Warm ivory · Special Elite",
        outerBgHex = 0xFFF4EDE0,
        paperBgHex = 0xFFF4EDE0,
        inkHex = 0xFF231E18,
        accentHex = 0xFF7B6342,
        font = TypewriterFont.SPECIAL_ELITE,
        titleFont = TypewriterFont.SPECIAL_ELITE,
        showBorder = false,
        showHeaderLine = true,
        showFooterLine = false,
        showSeparator = true,
        showTexture = true,
    ),
    PERSONAL_JOURNAL(
        id = "personal_journal",
        displayName = "Personal Journal",
        subtitle = "Soft cream · intimate date header",
        outerBgHex = 0xFFFCF7EC,
        paperBgHex = 0xFFFCF7EC,
        inkHex = 0xFF2F2821,
        accentHex = 0xFFA38968,
        font = TypewriterFont.COURIER_PRIME,
        titleFont = TypewriterFont.PLAYFAIR_DISPLAY,
        showBorder = false,
        showHeaderLine = false,
        showFooterLine = false,
        showSeparator = true,
        showTexture = true,
    ),
    EDITORIAL_MAGAZINE(
        id = "editorial_magazine",
        displayName = "Editorial Magazine",
        subtitle = "Strong serif hierarchy",
        outerBgHex = 0xFFF8F4EB,
        paperBgHex = 0xFFF8F4EB,
        inkHex = 0xFF161513,
        accentHex = 0xFF8A5D2E,
        font = TypewriterFont.LIBRE_BASKERVILLE,
        titleFont = TypewriterFont.PLAYFAIR_DISPLAY,
        showBorder = false,
        showHeaderLine = true,
        showFooterLine = true,
        showSeparator = true,
        showTexture = false,
    ),
    VINTAGE_LETTER(
        id = "vintage_letter",
        displayName = "Vintage Letter",
        subtitle = "Aged stationery · classic frame",
        outerBgHex = 0xFFECDBBA,
        paperBgHex = 0xFFECDBBA,
        inkHex = 0xFF2E2014,
        accentHex = 0xFF7E5835,
        font = TypewriterFont.SPECIAL_ELITE,
        titleFont = TypewriterFont.PLAYFAIR_DISPLAY,
        showBorder = true,
        showHeaderLine = false,
        showFooterLine = false,
        showSeparator = true,
        showTexture = true,
    ),
    MINIMAL_BOOK_PAGE(
        id = "minimal_book_page",
        displayName = "Minimal Book Page",
        subtitle = "Classic literary book margins",
        outerBgHex = 0xFFFAF6EE,
        paperBgHex = 0xFFFAF6EE,
        inkHex = 0xFF1E1C19,
        accentHex = 0xFF7C705F,
        font = TypewriterFont.LIBRE_BASKERVILLE,
        titleFont = TypewriterFont.LIBRE_BASKERVILLE,
        showBorder = false,
        showHeaderLine = false,
        showFooterLine = false,
        showSeparator = false,
        showTexture = true,
    ),
    MIDNIGHT_MANUSCRIPT(
        id = "midnight_manuscript",
        displayName = "Midnight Manuscript",
        subtitle = "Deep OLED black · ivory ink",
        outerBgHex = 0xFF0A0B0E,
        paperBgHex = 0xFF0A0B0E,
        inkHex = 0xFFECE5D6,
        accentHex = 0xFFC5A065,
        font = TypewriterFont.COURIER_PRIME,
        titleFont = TypewriterFont.PLAYFAIR_DISPLAY,
        showBorder = true,
        showHeaderLine = true,
        showFooterLine = true,
        showSeparator = true,
        showTexture = false,
    ),
    SOFT_AESTHETIC(
        id = "soft_aesthetic",
        displayName = "Soft Aesthetic",
        subtitle = "Warm beige · gentle frame",
        outerBgHex = 0xFFEDE4D6,
        paperBgHex = 0xFFF7F1E7,
        inkHex = 0xFF332B23,
        accentHex = 0xFF9E8466,
        font = TypewriterFont.IBM_PLEX_MONO,
        titleFont = TypewriterFont.PLAYFAIR_DISPLAY,
        showBorder = true,
        showHeaderLine = false,
        showFooterLine = false,
        showSeparator = true,
        showTexture = true,
        isCinematicSurround = true,
    ),
    ACADEMIC_PAPER(
        id = "academic_paper",
        displayName = "Academic Paper",
        subtitle = "Structured title & author header",
        outerBgHex = 0xFFFFFFFF,
        paperBgHex = 0xFFFFFFFF,
        inkHex = 0xFF141414,
        accentHex = 0xFF3D3B38,
        font = TypewriterFont.LIBRE_BASKERVILLE,
        titleFont = TypewriterFont.LIBRE_BASKERVILLE,
        showBorder = false,
        showHeaderLine = true,
        showFooterLine = true,
        showSeparator = true,
        showTexture = false,
    ),
    CINEMATIC_PAPER(
        id = "cinematic_paper",
        displayName = "Cinematic Paper",
        subtitle = "Dark studio · warm spotlight",
        outerBgHex = 0xFF0D0C0A,
        paperBgHex = 0xFFF5EFE0,
        inkHex = 0xFF211C16,
        accentHex = 0xFFC5A065,
        font = TypewriterFont.SPECIAL_ELITE,
        titleFont = TypewriterFont.SPECIAL_ELITE,
        showBorder = false,
        showHeaderLine = false,
        showFooterLine = false,
        showSeparator = true,
        showTexture = true,
        isCinematicSurround = true,
    ),
    MODERN_LITERARY(
        id = "modern_literary",
        displayName = "Modern Literary",
        subtitle = "Minimal asymmetric editorial",
        outerBgHex = 0xFFF6F4EF,
        paperBgHex = 0xFFF6F4EF,
        inkHex = 0xFF1B1A18,
        accentHex = 0xFFB38B4D,
        font = TypewriterFont.IBM_PLEX_MONO,
        titleFont = TypewriterFont.PLAYFAIR_DISPLAY,
        showBorder = false,
        showHeaderLine = false,
        showFooterLine = true,
        showSeparator = true,
        showTexture = false,
    );
}

enum class PageSizePreset(val id: String, val label: String, val baseWidth: Int, val baseHeight: Int) {
    A4("a4", "A4", 1240, 1754),
    A5("a5", "A5", 1050, 1485),
    US_LETTER("letter", "US Letter", 1275, 1650),
    SQUARE("square", "1:1", 1200, 1200),
    PORTRAIT_4_5("4:5", "4:5", 1080, 1350),
    PORTRAIT_9_16("9:16", "9:16", 1080, 1920),
    CUSTOM("custom", "Custom", 1200, 1600),
}

enum class VerticalPosition(val label: String) {
    TOP("Top"),
    CENTER("Center"),
    BOTTOM("Bottom"),
}

data class PageDesignConfig(
    val template: EditorialPageTemplate = EditorialPageTemplate.TYPEWRITER_MANUSCRIPT,
    val title: String = "Untitled Draft",
    val author: String = "",
    val dateText: String = "",
    val content: String = "",
    // Paper
    val paperColorHex: Long = EditorialPageTemplate.TYPEWRITER_MANUSCRIPT.paperBgHex,
    val outerBgHex: Long = EditorialPageTemplate.TYPEWRITER_MANUSCRIPT.outerBgHex,
    val showTexture: Boolean = true,
    val paperBrightness: Float = 1.0f, // 0.7..1.15
    val grainIntensity: Float = 0.28f, // 0..0.7
    // Typography
    val font: TypewriterFont = EditorialPageTemplate.TYPEWRITER_MANUSCRIPT.font,
    val titleFont: TypewriterFont = EditorialPageTemplate.TYPEWRITER_MANUSCRIPT.titleFont,
    val fontSizePx: Float = 28f,
    val boldWeight: Boolean = false,
    val lineHeightMultiplier: Float = 1.62f,
    val letterSpacingEm: Float = 0.01f,
    val inkColorHex: Long = EditorialPageTemplate.TYPEWRITER_MANUSCRIPT.inkHex,
    val accentColorHex: Long = EditorialPageTemplate.TYPEWRITER_MANUSCRIPT.accentHex,
    val alignment: QuoteAlignment = QuoteAlignment.LEFT,
    val titleAlignment: QuoteAlignment? = null,
    // Layout
    val pageSize: PageSizePreset = PageSizePreset.A4,
    val customWidthPx: Int = 1200,
    val customHeightPx: Int = 1600,
    val marginFraction: Float = 0.11f, // 0.06..0.18
    val headerSpacingPx: Float = 44f,
    val footerSpacingPx: Float = 36f,
    val paragraphSpacingPx: Float = 18f,
    val verticalPosition: VerticalPosition = VerticalPosition.TOP,
    // Metadata
    val showTitle: Boolean = true,
    val showAuthor: Boolean = true,
    val showDate: Boolean = true,
    val showPageNumber: Boolean = true,
    val showBranding: Boolean = true,
    // Decoration
    val showBorder: Boolean = false,
    val showSeparator: Boolean = true,
    val showHeaderLine: Boolean = true,
    val showFooterLine: Boolean = false,
    val frameTheme: ShareFrameTheme = ShareFrameTheme.NONE,
    val backgroundTheme: ShareBackgroundTheme = ShareBackgroundTheme.DEFAULT,
) {
    val resolvedWidth: Int
        get() = if (pageSize == PageSizePreset.CUSTOM) customWidthPx.coerceIn(600, 2400) else pageSize.baseWidth

    val resolvedHeight: Int
        get() = if (pageSize == PageSizePreset.CUSTOM) customHeightPx.coerceIn(600, 3200) else pageSize.baseHeight

    fun applyTemplate(t: EditorialPageTemplate): PageDesignConfig = copy(
        template = t,
        outerBgHex = t.outerBgHex,
        paperColorHex = t.paperBgHex,
        inkColorHex = t.inkHex,
        accentColorHex = t.accentHex,
        font = t.font,
        titleFont = t.titleFont,
        showBorder = t.showBorder,
        showHeaderLine = t.showHeaderLine,
        showFooterLine = t.showFooterLine,
        showSeparator = t.showSeparator,
        showTexture = t.showTexture,
    )
}

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    PNG("png", "image/png", "PNG"),
    JPG("jpg", "image/jpeg", "JPG"),
}

enum class ExportResolution(val maxDim: Int, val label: String) {
    R1080(1080, "1080p"),
    R1440(1440, "1440p"),
    R2160(2160, "2160p"),
    R4K(3840, "4K"),
}
