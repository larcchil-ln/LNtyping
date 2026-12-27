package com.example.model

/** Per-document title look, stored as a short string in the documents table. */
data class TitleStyle(
    val sizePercent: Int = 120,
    val spacingPercent: Int = 5,
    val bold: Boolean = true,
    val italic: Boolean = false,
    val underline: Boolean = false,
    /** Empty means the same font as the body text. */
    val fontId: String = "",
    /** ARGB; 0 means the theme ink colour. */
    val colorHex: Long = 0L,
) {
    fun encode(): String =
        "s=$sizePercent;l=$spacingPercent;b=${if (bold) 1 else 0};i=${if (italic) 1 else 0};" +
            "u=${if (underline) 1 else 0};f=$fontId;c=$colorHex"

    companion object {
        fun decode(raw: String): TitleStyle {
            val map = raw.split(';').associate { it.substringBefore('=') to it.substringAfter('=', "") }
            val d = TitleStyle()
            return TitleStyle(
                sizePercent = map["s"]?.toIntOrNull()?.coerceIn(100, 260) ?: d.sizePercent,
                spacingPercent = map["l"]?.toIntOrNull()?.coerceIn(0, 40) ?: d.spacingPercent,
                bold = map["b"]?.let { it == "1" } ?: d.bold,
                italic = map["i"] == "1",
                underline = map["u"] == "1",
                fontId = map["f"].orEmpty(),
                colorHex = map["c"]?.toLongOrNull() ?: 0L,
            )
        }
    }
}
