package com.example.util

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import java.util.Locale

data class RichAttachment(
    val rawToken: String,
    val label: String,
    val path: String,
) {
    val isGif: Boolean
        get() = path.lowercase(Locale.ROOT).substringBefore('?').endsWith(".gif")
}

data class RichLink(
    val rawToken: String,
    val label: String,
    val url: String,
)

/**
 * Lightweight inline markup helper for LNtyping supporting Bold (**x**), Italic (*x*),
 * Underline (__x__), Links ([label](https://...)), and Image/GIF attachments (![label](path)).
 * Preserves exact plain-text compatibility with Room, undo/redo, widgets, and TXT/MD exports.
 */
object RichTextHelper {

    private val boldRegex = Regex("""\*\*([^*\n]+)\*\*""")
    private val italicRegex = Regex("""(?<!\*)\*([^*\n]+)\*(?!\*)""")
    private val underlineRegex = Regex("""__([^_\n]+)__""")
    private val attachmentRegex = Regex("""!\[([^\]\n]*)\]\(([^)\s\n]+)\)""")
    private val linkRegex = Regex("""(?<!\!)\[([^\]\n]+)\]\(([^)\s\n]+)\)""")

    /** Safely normalizes user-entered URLs, rejecting unsafe schemes such as javascript:. */
    fun sanitizeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed
        }
        if (lower.contains("://") || lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) {
            return null
        }
        return if (trimmed.contains('.')) "https://$trimmed" else null
    }

    /** Toggles an inline marker pair around the current selection or inserts an empty pair at cursor. */
    fun toggleInlineWrap(value: TextFieldValue, marker: String): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val mLen = marker.length

        if (start == end) {
            val inserted = marker + marker
            val next = text.substring(0, start) + inserted + text.substring(end)
            return value.copy(
                text = next,
                selection = TextRange(start + mLen),
            )
        }

        val selected = text.substring(start, end)
        // Case 1: Selection itself starts and ends with marker
        if (selected.length >= mLen * 2 &&
            selected.startsWith(marker) &&
            selected.endsWith(marker) &&
            !(marker == "*" && selected.startsWith("**") && selected.endsWith("**"))
        ) {
            val inner = selected.substring(mLen, selected.length - mLen)
            val next = text.substring(0, start) + inner + text.substring(end)
            return value.copy(
                text = next,
                selection = TextRange(start, start + inner.length),
            )
        }

        // Case 2: Text directly outside the selection is wrapped in marker
        val hasBefore = start >= mLen && text.substring(start - mLen, start) == marker
        val hasAfter = end + mLen <= text.length && text.substring(end, end + mLen) == marker
        val outsideIsBoldInsteadOfItalic = marker == "*" &&
            start >= 2 && text.substring(start - 2, start) == "**" &&
            end + 2 <= text.length && text.substring(end, end + 2) == "**"

        if (hasBefore && hasAfter && !outsideIsBoldInsteadOfItalic) {
            val next = text.substring(0, start - mLen) + selected + text.substring(end + mLen)
            val newStart = start - mLen
            return value.copy(
                text = next,
                selection = TextRange(newStart, newStart + selected.length),
            )
        }

        // Case 3: Wrap selected text with marker
        val wrapped = marker + selected + marker
        val next = text.substring(0, start) + wrapped + text.substring(end)
        return value.copy(
            text = next,
            selection = TextRange(start + mLen, start + mLen + selected.length),
        )
    }

    /** Returns true if cursor/selection currently sits inside the given formatting marker. */
    fun isFormatActive(value: TextFieldValue, marker: String): Boolean {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val mLen = marker.length
        if (start != end) {
            val sel = text.substring(start, end)
            if (sel.length >= mLen * 2 && sel.startsWith(marker) && sel.endsWith(marker)) {
                return !(marker == "*" && sel.startsWith("**") && sel.endsWith("**"))
            }
        }
        val before = start >= mLen && text.substring(start - mLen, start) == marker
        val after = end + mLen <= text.length && text.substring(end, end + mLen) == marker
        if (!before || !after) return false
        if (marker == "*" && start >= 2 && text.substring(start - 2, start) == "**") return false
        return true
    }

    fun insertLinkToken(value: TextFieldValue, label: String, safeUrl: String): TextFieldValue {
        val cleanLabel = label.trim().ifEmpty {
            safeUrl.removePrefix("https://").removePrefix("http://").substringBefore('/').take(28)
        }
        val token = "[$cleanLabel]($safeUrl)"
        return insertAtSelection(value, token)
    }

    fun insertAttachmentToken(value: TextFieldValue, label: String, path: String): TextFieldValue {
        val cleanLabel = label.trim().ifEmpty { "Image" }
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val prefix = if (start > 0 && text[start - 1] != '\n') "\n" else ""
        val end = value.selection.max.coerceIn(0, text.length)
        val suffix = if (end < text.length && text[end] != '\n') "\n" else "\n"
        return insertAtSelection(value, "$prefix![$cleanLabel]($path)$suffix")
    }

    fun insertAtSelection(value: TextFieldValue, insertion: String): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val next = text.substring(0, start) + insertion + text.substring(end)
        return value.copy(
            text = next,
            selection = TextRange(start + insertion.length),
        )
    }

    fun extractAttachments(text: String): List<RichAttachment> =
        attachmentRegex.findAll(text).map { m ->
            RichAttachment(
                rawToken = m.value,
                label = m.groupValues[1].ifBlank { "Image" },
                path = m.groupValues[2],
            )
        }.toList()

    fun extractLinks(text: String): List<RichLink> =
        linkRegex.findAll(text).mapNotNull { m ->
            val safe = sanitizeUrl(m.groupValues[2]) ?: return@mapNotNull null
            RichLink(
                rawToken = m.value,
                label = m.groupValues[1],
                url = safe,
            )
        }.toList()

    fun removeToken(text: String, token: String): String {
        val updated = text.replaceFirst(token, "")
        return updated.replace(Regex("\n{3,}"), "\n\n")
    }

    /** Estimates page count in the editor for live multi-page badge feedback. */
    fun estimatePageCount(text: String, fontSizeSp: Float = 17f): Int {
        if (text.isBlank()) return 1
        val charsPerPage = (980f * (17f / fontSizeSp.coerceIn(13f, 26f))).toInt().coerceAtLeast(320)
        val lines = text.split('\n').sumOf { line ->
            ((line.length / 44) + 1).coerceAtLeast(1)
        }
        val byChars = (text.length / charsPerPage) + 1
        val byLines = ((lines - 1) / 22) + 1
        return maxOf(1, maxOf(byChars, byLines))
    }

    /**
     * Converts LNtyping inline markup into a clean Android SpannableStringBuilder with
     * real Bold, Italic, Underline, and accent-colored Links for Share Studio & image exports.
     */
    fun toSpannable(
        raw: String,
        baseTypeface: Typeface,
        accentColor: Int,
        stripAttachmentTokens: Boolean = true,
    ): SpannableStringBuilder {
        val source = if (stripAttachmentTokens) {
            attachmentRegex.replace(raw, "").replace(Regex("\n{3,}"), "\n\n").trimEnd('\n')
        } else raw

        val builder = SpannableStringBuilder()
        var idx = 0
        val len = source.length
        while (idx < len) {
            // Bold **...**
            val boldMatch = boldRegex.matchAt(source, idx)
            if (boldMatch != null) {
                val startOut = builder.length
                builder.append(boldMatch.groupValues[1])
                builder.setSpan(StyleSpan(Typeface.BOLD), startOut, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                idx = boldMatch.range.last + 1
                continue
            }
            // Underline __...__
            val underMatch = underlineRegex.matchAt(source, idx)
            if (underMatch != null) {
                val startOut = builder.length
                builder.append(underMatch.groupValues[1])
                builder.setSpan(UnderlineSpan(), startOut, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                idx = underMatch.range.last + 1
                continue
            }
            // Italic *...*
            val italicMatch = italicRegex.matchAt(source, idx)
            if (italicMatch != null) {
                val startOut = builder.length
                builder.append(italicMatch.groupValues[1])
                builder.setSpan(StyleSpan(Typeface.ITALIC), startOut, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                idx = italicMatch.range.last + 1
                continue
            }
            // Link [label](url)
            val linkMatch = linkRegex.matchAt(source, idx)
            if (linkMatch != null) {
                val startOut = builder.length
                builder.append(linkMatch.groupValues[1])
                builder.setSpan(ForegroundColorSpan(accentColor), startOut, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                builder.setSpan(UnderlineSpan(), startOut, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                idx = linkMatch.range.last + 1
                continue
            }
            builder.append(source[idx])
            idx++
        }
        return builder
    }

    /**
     * Identity-offset VisualTransformation rendering Bold, Italic, Underline, Links, and muted
     * media markers live inside BasicTextField without disrupting cursor, selection, or undo offsets.
     */
    fun visualTransformation(
        accentColor: Color,
        inkColor: Color,
    ): VisualTransformation = VisualTransformation { original ->
        val text = original.text
        if (text.isEmpty()) {
            return@VisualTransformation TransformedText(original, OffsetMapping.Identity)
        }
        val markerStyle = SpanStyle(color = inkColor.copy(alpha = 0.24f), fontSize = 11.sp)
        val annotated = AnnotatedString.Builder(text)

        boldRegex.findAll(text).forEach { m ->
            val innerStart = m.range.first + 2
            val innerEnd = m.range.last - 1
            annotated.addStyle(markerStyle, m.range.first, innerStart)
            annotated.addStyle(SpanStyle(fontWeight = FontWeight.Bold), innerStart, innerEnd)
            annotated.addStyle(markerStyle, innerEnd, m.range.last + 1)
        }

        italicRegex.findAll(text).forEach { m ->
            val innerStart = m.range.first + 1
            val innerEnd = m.range.last
            annotated.addStyle(markerStyle, m.range.first, innerStart)
            annotated.addStyle(SpanStyle(fontStyle = FontStyle.Italic), innerStart, innerEnd)
            annotated.addStyle(markerStyle, innerEnd, m.range.last + 1)
        }

        underlineRegex.findAll(text).forEach { m ->
            val innerStart = m.range.first + 2
            val innerEnd = m.range.last - 1
            annotated.addStyle(markerStyle, m.range.first, innerStart)
            annotated.addStyle(SpanStyle(textDecoration = TextDecoration.Underline), innerStart, innerEnd)
            annotated.addStyle(markerStyle, innerEnd, m.range.last + 1)
        }

        linkRegex.findAll(text).forEach { m ->
            val labelGroup = m.groups[1] ?: return@forEach
            val urlStart = labelGroup.range.last + 1
            annotated.addStyle(markerStyle, m.range.first, m.range.first + 1)
            annotated.addStyle(
                SpanStyle(color = accentColor, textDecoration = TextDecoration.Underline),
                labelGroup.range.first,
                labelGroup.range.last + 1,
            )
            annotated.addStyle(markerStyle, urlStart, m.range.last + 1)
        }

        attachmentRegex.findAll(text).forEach { m ->
            annotated.addStyle(
                SpanStyle(color = accentColor.copy(alpha = 0.58f), fontSize = 11.sp),
                m.range.first,
                m.range.last + 1,
            )
        }

        TransformedText(annotated.toAnnotatedString(), OffsetMapping.Identity)
    }
}
