package com.example.util

import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.BackgroundColorSpan
import androidx.compose.ui.unit.em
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
    val layout: ImageLayout = ImageLayout(),
) {
    val isGif: Boolean
        get() = path.lowercase(Locale.ROOT).substringBefore('?').endsWith(".gif")
}

/** Placement of a floating image. x and width are fractions of the page, y is in dp. */
data class ImageLayout(
    val width: Float = 0.7f,
    val x: Float = 0.15f,
    val y: Int? = null,
    val crop: Int = 0,
) {
    fun encode(): String =
        "w=${(width * 1000).toInt()}&x=${(x * 1000).toInt()}&c=$crop" + (y?.let { "&y=$it" } ?: "")

    companion object {
        fun decode(raw: String): ImageLayout {
            val map = raw.split('&').mapNotNull {
                val key = it.substringBefore('=')
                val value = it.substringAfter('=', "").toIntOrNull()
                if (value == null) null else key to value
            }.toMap()
            return ImageLayout(
                width = ((map["w"] ?: 700) / 1000f).coerceIn(0.25f, 1f),
                x = ((map["x"] ?: 150) / 1000f).coerceIn(0f, 0.75f),
                y = map["y"],
                crop = (map["c"] ?: 0).coerceIn(0, 3),
            )
        }
    }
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
    private val x0Regex = Regex("""\^\^(?=\S)([^\^\n]+)(?<=\S)\^\^""")
    private val x1Regex = Regex("""~~(?=\S)([^~\n]+)(?<=\S)~~""")
    private val x2Regex = Regex("""==(?=\S)([^=\n]+)(?<=\S)==""")
    private val x3Regex = Regex(""",,(?=\S)([^,\n]+)(?<=\S),,""")
    private val sizeRegex = Regex("""\^(\d{1,2})\^(?=\S)(.+?)(?<=\S)\^\1\^""")
    private val attachmentRegex = Regex("""!\[([^\]\n]*)\]\(([^)\s\n]+)\)""")
    private val linkRegex = Regex("""(?<!\!)\[([^\]\n]+)\]\(([^)\s\n]+)\)""")

    private fun String.isSize() = length > 2 && startsWith('^') && endsWith('^') && this[1].isDigit()

    fun maxFontSize(text: String): Int =
        parse(text).spans.filter { it.kind.isSize() }.maxOfOrNull { it.kind.trim('^').toInt() } ?: 0

    fun fontSizeAt(value: TextFieldValue): Int? = parse(value.text).spans
        .firstOrNull { it.kind.isSize() && it.start < value.selection.max && value.selection.min < it.end }
        ?.kind?.trim('^')?.toInt()

    /** Gives only the selected characters a point size; text outside keeps its old size. */
    fun setFontSize(value: TextFieldValue, size: Int): TextFieldValue {
        val text = value.text
        val from = value.selection.min
        val to = value.selection.max
        if (from == to) return value
        val markup = parse(text)
        val sizes = markup.spans.filter { it.kind.isSize() }
        val drop = BooleanArray(text.length)
        sizes.forEach {
            for (i in it.open until it.start) drop[i] = true
            for (i in it.end until it.close) drop[i] = true
        }
        // Size wanted for every character, then markers are written again from that.
        val wanted = arrayOfNulls<String>(text.length)
        sizes.forEach { for (i in it.start until it.end) wanted[i] = it.kind }
        for (i in from until to) if (!markup.hidden[i]) wanted[i] = "^${size.coerceIn(3, 72)}^"
        val out = StringBuilder()
        var open: String? = null
        var pending = 0 // trailing spaces stay outside the markers
        var start = -1
        var end = -1
        fun closeRun() {
            open?.let { out.insert(out.length - pending, it) }
            open = null
        }
        for (i in text.indices) {
            if (drop[i]) continue
            val c = text[i]
            val space = c.isWhitespace()
            if (c == '\n' || (!space && wanted[i] != open)) closeRun()
            if (!space && open == null && wanted[i] != null && !markup.hidden[i]) {
                open = wanted[i]
                out.append(open)
            }
            if (i >= from && i < to && !markup.hidden[i]) {
                if (start < 0) start = out.length
                end = out.length + 1
            }
            out.append(c)
            pending = if (space) pending + 1 else 0
        }
        closeRun()
        if (start < 0) return value
        return TextFieldValue(out.toString(), TextRange(start, end))
    }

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

    /** A formatted region. open until start and end until close are hidden markers. */
    private data class Span(val kind: String, val open: Int, val start: Int, val end: Int, val close: Int)

    private class Markup(val hidden: BooleanArray, val spans: List<Span>)

    private const val LINK = "link"
    private val linePrefixRegex = Regex("""^(• |☐ |☑ |> |# |\d+\. )""")

    private fun parse(text: String): Markup {
        val hidden = BooleanArray(text.length)
        val spans = mutableListOf<Span>()
        val work = text.toCharArray()
        fun hide(from: Int, to: Int) {
            for (i in from until to) {
                hidden[i] = true
                work[i] = '\u0001'
            }
        }
        // Attachments and link URLs go first: their paths may contain '_' or '*'.
        attachmentRegex.findAll(text).forEach { m ->
            var to = m.range.last + 1
            if (to < text.length && text[to] == '\n') to++
            hide(m.range.first, to)
        }
        linkRegex.findAll(String(work)).forEach { m ->
            val label = m.groups[1]!!.range
            spans += Span(LINK, m.range.first, label.first, label.last + 1, m.range.last + 1)
            hide(m.range.first, label.first)
            hide(label.last + 1, m.range.last + 1)
        }
        // Point sizes go before the other markers: "^12^text^12^".
        sizeRegex.findAll(String(work)).toList().forEach { m ->
            val marker = "^${m.groupValues[1]}^"
            val open = m.range.first
            val close = m.range.last + 1
            spans += Span(marker, open, open + marker.length, close - marker.length, close)
            hide(open, open + marker.length)
            hide(close - marker.length, close)
        }
        // Repeat until stable so nested and stacked markers are all consumed.
        var changed = true
        while (changed) {
            changed = false
            for ((marker, regex) in listOf("**" to boldRegex, "__" to underlineRegex, "*" to italicRegex, "^^" to x0Regex, "~~" to x1Regex, "==" to x2Regex, ",," to x3Regex)) {
                regex.findAll(String(work)).toList().forEach { m ->
                    val open = m.range.first
                    val close = m.range.last + 1
                    spans += Span(marker, open, open + marker.length, close - marker.length, close)
                    hide(open, open + marker.length)
                    hide(close - marker.length, close)
                    changed = true
                }
            }
        }
        return Markup(hidden, spans)
    }

    /** Markup plus the empty marker pair currently being typed into at the cursor. */
    private fun hiddenAt(text: String, cursor: Int, markup: Markup): BooleanArray {
        val hidden = markup.hidden.copyOf()
        for (marker in listOf("**", "__", "*", "^^", "~~", "==", ",,")) {
            val n = marker.length
            if (cursor - n >= 0 && cursor + n <= text.length &&
                text.substring(cursor - n, cursor + n) == marker + marker &&
                (cursor - n until cursor + n).none { hidden[it] }
            ) {
                for (i in cursor - n until cursor + n) hidden[i] = true
                break
            }
        }
        return hidden
    }

    /** Converts a raw text offset to the offset in the marker-free text shown on screen. */
    fun visibleOffset(text: String, offset: Int): Int {
        val hidden = hiddenAt(text, offset, parse(text))
        return (0 until offset.coerceIn(0, text.length)).count { !hidden[it] }
    }

    /** Text without formatting markers or attachment tokens, for previews and counters. */
    fun toPlain(text: String): String {
        val hidden = parse(text).hidden
        return buildString { text.forEachIndexed { i, c -> if (!hidden[i]) append(c) } }
    }

    private fun trimRange(text: String, hidden: BooleanArray, from: Int, to: Int): Pair<Int, Int> {
        var s = from
        var e = to
        while (s < e && (hidden[s] || text[s].isWhitespace())) s++
        while (e > s && (hidden[e - 1] || text[e - 1].isWhitespace())) e--
        return s to e
    }

    private fun lineRanges(text: String, from: Int, to: Int): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        var s = from
        for (i in from until to) {
            if (text[i] == '\n') {
                result += s to i
                s = i + 1
            }
        }
        result += s to to
        return result
    }

    /** Toggles Bold / Italic / Underline on the selection, or on the word / position at the cursor. */
    fun toggleInlineWrap(value: TextFieldValue, marker: String): TextFieldValue {
        var text = value.text
        val n = marker.length
        var from = value.selection.min.coerceIn(0, text.length)
        var to = value.selection.max.coerceIn(0, text.length)

        if (from == to) {
            if (from - n >= 0 && from + n <= text.length &&
                text.substring(from - n, from + n) == marker + marker
            ) {
                return TextFieldValue(text.removeRange(from - n, from + n), TextRange(from - n))
            }
            val span = parse(text).spans.firstOrNull { it.kind == marker && from >= it.start && from <= it.end }
            if (span != null) {
                // At the end of a formatted run: step outside so typing continues unformatted.
                if (from == span.end) return value.copy(selection = TextRange(span.close), composition = null)
                val next = text.removeRange(span.end, span.close).removeRange(span.open, span.start)
                return TextFieldValue(next, TextRange(from - n))
            }
            val midWord = from > 0 && from < text.length &&
                text[from - 1].isLetterOrDigit() && text[from].isLetterOrDigit()
            if (!midWord) {
                val next = text.substring(0, from) + marker + marker + text.substring(from)
                return TextFieldValue(next, TextRange(from + n))
            }
            while (from > 0 && text[from - 1].isLetterOrDigit()) from--
            while (to < text.length && text[to].isLetterOrDigit()) to++
        }

        val first = parse(text)
        val lines = lineRanges(text, from, to)
            .map { trimRange(text, first.hidden, it.first, it.second) }
            .filter { it.first < it.second }
        if (lines.isEmpty()) return value
        val removing = lines.all { (s, e) ->
            first.spans.any { it.kind == marker && it.start <= s && e <= it.end }
        }

        var newStart = -1
        var newEnd = -1
        // Back to front so earlier offsets stay valid.
        for ((s0, e0) in lines.asReversed()) {
            val markup = parse(text)
            var s = s0
            var e = e0
            val replacement: String
            var cutFrom: Int
            var cutTo: Int
            var selOffset: Int
            var selLength: Int
            if (removing) {
                val span = markup.spans.firstOrNull { it.kind == marker && it.start <= s && e <= it.end } ?: continue
                fun wrap(part: String): String {
                    val core = part.trim()
                    if (core.isEmpty()) return part
                    return part.takeWhile { it.isWhitespace() } + marker + core + marker +
                        part.takeLastWhile { it.isWhitespace() }
                }
                val left = wrap(text.substring(span.start, s))
                val right = wrap(text.substring(e, span.end))
                replacement = left + text.substring(s, e) + right
                cutFrom = span.open
                cutTo = span.close
                selOffset = left.length
                selLength = e - s
            } else {
                // Grow the range so new markers never cross existing ones.
                var grown = true
                while (grown) {
                    grown = false
                    markup.spans.forEach {
                        val overlaps = it.open < e && s < it.close
                        val contains = it.start <= s && e <= it.end
                        val inside = s <= it.open && it.close <= e
                        if (overlaps && !contains && !inside) {
                            s = minOf(s, it.open)
                            e = maxOf(e, it.close)
                            grown = true
                        }
                    }
                }
                val drop = BooleanArray(text.length)
                markup.spans.filter { it.kind == marker && it.open >= s && it.close <= e }.forEach {
                    for (i in it.open until it.start) drop[i] = true
                    for (i in it.end until it.close) drop[i] = true
                }
                val inner = buildString { for (i in s until e) if (!drop[i]) append(text[i]) }
                replacement = marker + inner + marker
                cutFrom = s
                cutTo = e
                selOffset = n
                selLength = inner.length
            }
            val delta = replacement.length - (cutTo - cutFrom)
            text = text.substring(0, cutFrom) + replacement + text.substring(cutTo)
            if (newEnd == -1) newEnd = cutFrom + selOffset + selLength else newEnd += delta
            newStart = cutFrom + selOffset
        }
        return TextFieldValue(text, TextRange(newStart.coerceIn(0, text.length), newEnd.coerceIn(0, text.length)))
    }

    /** True when the cursor or selection sits inside the given formatting. */
    fun isFormatActive(value: TextFieldValue, marker: String): Boolean {
        val text = value.text
        val markup = parse(text)
        var s = value.selection.min.coerceIn(0, text.length)
        var e = value.selection.max.coerceIn(0, text.length)
        if (s != e) {
            val trimmed = trimRange(text, markup.hidden, s, e)
            s = trimmed.first
            e = trimmed.second
        }
        return markup.spans.any { it.kind == marker && it.start <= s && e <= it.end }
    }

    /**
     * Fixes up single keystrokes so hidden markers never break: backspace skips them,
     * Enter stays outside them, and lists continue on the next line.
     */
    fun adjustEdit(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
        if (!old.selection.collapsed || !new.selection.collapsed) return new
        val a = old.text
        val b = new.text
        val cursor = new.selection.start
        if (b.length == a.length - 1 && old.selection.start == cursor + 1 &&
            a.removeRange(cursor, cursor + 1) == b
        ) {
            val c = old.selection.start
            for (marker in listOf("**", "__", "*", "^^", "~~", "==", ",,")) {
                val n = marker.length
                if (c - n >= 0 && c + n <= a.length && a.substring(c - n, c + n) == marker + marker) {
                    return TextFieldValue(a.removeRange(c - n, c + n), TextRange(c - n))
                }
            }
            val markup = parse(a)
            var target = cursor
            while (target >= 0 && markup.hidden[target]) target--
            if (target < 0) return old
            var from = target
            var to = target + 1
            var grown = true
            while (grown) {
                grown = false
                markup.spans.firstOrNull { it.start == from && it.end == to }?.let {
                    from = it.open
                    to = it.close
                    grown = true
                }
            }
            return TextFieldValue(a.removeRange(from, to), TextRange(from))
        }
        // Plain insertion (typing, Enter, paste) at the old cursor.
        val at = old.selection.start
        val added = b.length - a.length
        if (added > 0 && at >= 0 && at <= a.length && cursor in at..(at + added) &&
            b.startsWith(a.substring(0, at)) && b.substring(at + added) == a.substring(at)
        ) {
            val inserted = b.substring(at, at + added)
            val target = linkExit(a, at, inserted)
            if (inserted == "\n") return handleReturn(a, target)
            if (target != at) {
                return TextFieldValue(
                    a.substring(0, target) + inserted + a.substring(target),
                    TextRange(target + (cursor - at)),
                )
            }
        }
        return new
    }

    /** Text typed at the edge of a link goes outside it; a line break never splits a link. */
    private fun linkExit(text: String, at: Int, inserted: String): Int {
        val link = parse(text).spans.firstOrNull { it.kind == LINK && at >= it.start && at < it.close }
            ?: return at
        return when {
            at >= link.end -> link.close
            '\n' in inserted -> if (at == link.start) link.open else link.close
            at == link.start -> link.open
            else -> at
        }
    }

    private class Atom(
        val raw: String,
        val from: Int,
        val visibleFrom: Int,
        var marks: Set<String>,
    )

    private val formatOrder = listOf("__", "**", "*", "^^", "~~", "==", ",,")

    /**
     * "Normal" button: removes Bold / Italic / Underline from the selection. With only a cursor,
     * it steps out of the formatted run being typed, or clears the run the cursor is in.
     */
    fun clearFormatting(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val from = value.selection.min.coerceIn(0, text.length)
        val to = value.selection.max.coerceIn(0, text.length)
        val markup = parse(text)
        val formats = markup.spans.filter { it.kind != LINK }
        var s = from
        var e = to
        if (from == to) {
            for (marker in formatOrder) {
                val n = marker.length
                if (from - n >= 0 && from + n <= text.length &&
                    text.substring(from - n, from + n) == marker + marker &&
                    (from - n until from + n).none { markup.hidden[it] }
                ) {
                    return TextFieldValue(text.removeRange(from - n, from + n), TextRange(from - n))
                }
            }
            var out = from
            while (true) {
                out = formats.firstOrNull { it.end == out }?.close ?: break
            }
            if (out != from) return value.copy(selection = TextRange(out), composition = null)
            val around = formats.filter { from >= it.start && from <= it.end }
            if (around.isEmpty()) return value
            s = around.minOf { it.start }
            e = around.maxOf { it.end }
        }
        if (formats.none { it.open < e && s < it.close }) return value

        // Widen to whole formatted runs so no marker is left without its partner.
        var regionStart = s
        var regionEnd = e
        var grown = true
        while (grown) {
            grown = false
            markup.spans.forEach {
                if (it.open < regionEnd && regionStart < it.close &&
                    (it.open < regionStart || it.close > regionEnd)
                ) {
                    regionStart = minOf(regionStart, it.open)
                    regionEnd = maxOf(regionEnd, it.close)
                    grown = true
                }
            }
        }

        val attachments = attachmentRegex.findAll(text).associateBy { it.range.first }
        val links = markup.spans.filter { it.kind == LINK }.associateBy { it.open }
        val atoms = mutableListOf<Atom>()
        var i = regionStart
        while (i < regionEnd) {
            val link = links[i]
            val attachment = attachments[i]
            when {
                attachment != null -> {
                    atoms += Atom(attachment.value, i, i, emptySet())
                    i = attachment.range.last + 1
                }
                link != null -> {
                    val marks = formats.filter { it.start <= link.open && link.close <= it.end }
                        .map { it.kind }.toSet()
                    var raw = text.substring(link.open, link.close)
                    if (link.start < e && s < link.end) {
                        val label = (link.start until link.end).filter { !markup.hidden[it] }
                            .joinToString("") { text[it].toString() }
                        raw = "[" + label + text.substring(link.end, link.close)
                    }
                    atoms += Atom(raw, link.open, link.start, marks)
                    i = link.close
                }
                markup.hidden[i] && text[i] != '\n' -> i++
                else -> {
                    val marks = formats.filter { i >= it.start && i < it.end }.map { it.kind }.toSet()
                    atoms += Atom(text[i].toString(), i, i, marks)
                    i++
                }
            }
        }
        atoms.forEach { if (it.visibleFrom >= s && it.visibleFrom < e) it.marks = emptySet() }

        val out = StringBuilder()
        val starts = IntArray(atoms.size)
        val order = formatOrder + atoms.flatMap { it.marks }.filter { it.isSize() }.distinct()
        fun emit(first: Int, last: Int, level: Int) {
            if (level == order.size) {
                for (k in first until last) {
                    starts[k] = out.length
                    out.append(atoms[k].raw)
                }
                return
            }
            val mark = order[level]
            var k = first
            while (k < last) {
                val on = mark in atoms[k].marks
                var next = k + 1
                while (next < last && (mark in atoms[next].marks) == on) next++
                if (on) out.append(mark)
                emit(k, next, level + 1)
                if (on) out.append(mark)
                k = next
            }
        }
        emit(0, atoms.size, 0)

        fun moved(offset: Int): Int {
            val k = atoms.indexOfLast { it.from <= offset }
            if (k < 0) return regionStart
            val inside = (offset - atoms[k].from).coerceAtMost(atoms[k].raw.length)
            return regionStart + starts[k] + inside
        }

        fun movedEnd(offset: Int): Int {
            val k = atoms.indexOfLast { it.from < offset }
            if (k < 0) return regionStart
            val inside = (offset - atoms[k].from).coerceAtMost(atoms[k].raw.length)
            return regionStart + starts[k] + inside
        }

        val result = text.substring(0, regionStart) + out + text.substring(regionEnd)
        val selection = if (from == to) TextRange(moved(from)) else TextRange(moved(s), movedEnd(e))
        return TextFieldValue(result, selection)
    }

    private fun handleReturn(text: String, cursor: Int): TextFieldValue {
        val spans = parse(text).spans.filter { it.kind != LINK }
        var at = cursor
        while (true) {
            at = spans.firstOrNull { it.end == at }?.close ?: break
        }
        val around = spans.filter { it.start < at && at < it.end }.sortedBy { it.open }
        val closing = around.asReversed().joinToString("") { it.kind }
        val opening = around.joinToString("") { it.kind }

        val lineStart = text.lastIndexOf('\n', at - 1).let { if (at == 0) 0 else it + 1 }
        val line = text.substring(lineStart, at)
        val prefix = linePrefixRegex.find(line)?.value ?: ""
        val isList = prefix.isNotEmpty() && prefix != "# " && prefix != "> "
        if (isList && line.length == prefix.length) {
            return TextFieldValue(text.removeRange(lineStart, at), TextRange(lineStart))
        }
        val nextPrefix = when {
            !isList -> ""
            prefix.first().isDigit() -> "${(prefix.dropLast(2).toIntOrNull() ?: 0) + 1}. "
            prefix == "☑ " -> "☐ "
            else -> prefix
        }
        val insert = closing + "\n" + nextPrefix + opening
        return TextFieldValue(
            text.substring(0, at) + insert + text.substring(at),
            TextRange(at + insert.length),
        )
    }

    /** Adds or removes a list / quote / heading prefix on every selected line. */
    fun toggleLinePrefix(value: TextFieldValue, kind: String): TextFieldValue {
        val text = value.text
        val from = value.selection.min.coerceIn(0, text.length)
        val to = value.selection.max.coerceIn(0, text.length)
        val first = if (from == 0) 0 else text.lastIndexOf('\n', from - 1) + 1
        val last = text.indexOf('\n', to).let { if (it < 0) text.length else it }
        val lines = text.substring(first, last).split('\n')
        fun has(line: String): Boolean = when (kind) {
            "1. " -> Regex("""^\d+\. """).containsMatchIn(line)
            "☐ " -> line.startsWith("☐ ") || line.startsWith("☑ ")
            else -> line.startsWith(kind)
        }
        val all = lines.all(::has)
        // Checklist cycles: unchecked, checked, removed.
        val check = kind == "☐ " && all && lines.any { it.startsWith("☐ ") }
        val result = lines.mapIndexed { i, line ->
            val body = line.replaceFirst(linePrefixRegex, "")
            when {
                check -> "☑ $body"
                all -> body
                kind == "1. " -> "${i + 1}. $body"
                else -> kind + body
            }
        }.joinToString("\n")
        val next = text.substring(0, first) + result + text.substring(last)
        val selection = if (from == to) {
            val delta = result.length - (last - first)
            TextRange((from + delta).coerceIn(first, next.length))
        } else {
            TextRange(first, first + result.length)
        }
        return TextFieldValue(next, selection)
    }

    /** Rewrites one attachment token with new size, position and crop. */
    fun updateAttachment(text: String, item: RichAttachment, layout: ImageLayout): String {
        val token = "![${item.label}](${item.path}#${layout.encode()})"
        return text.replaceFirst(item.rawToken, token)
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
                path = m.groupValues[2].substringBefore('#'),
                layout = ImageLayout.decode(m.groupValues[2].substringAfter('#', "")),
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

        val markup = parse(source)
        val builder = SpannableStringBuilder()
        val map = IntArray(source.length + 1)
        source.forEachIndexed { i, c ->
            map[i] = builder.length
            if (!markup.hidden[i]) builder.append(c)
        }
        map[source.length] = builder.length
        markup.spans.forEach {
            val from = map[it.start]
            val to = map[it.end]
            val styles: List<Any> = when (it.kind) {
                "**" -> listOf(StyleSpan(Typeface.BOLD))
                "*" -> listOf(StyleSpan(Typeface.ITALIC))
                "__" -> listOf(UnderlineSpan())
                "^^" -> listOf(RelativeSizeSpan(1.35f))
                ",," -> listOf(RelativeSizeSpan(0.8f))
                "~~" -> listOf(StrikethroughSpan())
                "==" -> listOf(BackgroundColorSpan(0x66FFD54F))
                else -> if (it.kind.isSize()) {
                    listOf(RelativeSizeSpan(it.kind.trim('^').toInt() / 17f))
                } else listOf(ForegroundColorSpan(accentColor), UnderlineSpan())
            }
            styles.forEach { style -> builder.setSpan(style, from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        }
        return builder
    }

    /** Shows formatting without its markers, mapping cursor offsets between raw and shown text. */
    fun visualTransformation(
        accentColor: Color,
        cursor: Int,
    ): VisualTransformation = VisualTransformation { original ->
        val text = original.text
        val markup = parse(text)
        val hidden = hiddenAt(text, cursor, markup)
        val toShown = IntArray(text.length + 1)
        val shownToRaw = ArrayList<Int>()
        val shown = StringBuilder()
        text.forEachIndexed { i, c ->
            toShown[i] = shown.length
            if (!hidden[i]) {
                shown.append(c)
                shownToRaw.add(i)
            }
        }
        toShown[text.length] = shown.length
        val annotated = AnnotatedString.Builder(shown.toString())
        // Underline and link decorations are merged so one does not replace the other.
        val underlined = markup.spans.filter { it.kind == "__" || it.kind == LINK }
        markup.spans.forEach {
            val style = when (it.kind) {
                "**" -> SpanStyle(fontWeight = FontWeight.Bold)
                "*" -> SpanStyle(fontStyle = FontStyle.Italic)
                LINK -> SpanStyle(color = accentColor)
                "^^" -> SpanStyle(fontSize = 1.35.em)
                ",," -> SpanStyle(fontSize = 0.8.em)
                "==" -> SpanStyle(background = Color(0x66FFD54F))
                else -> if (it.kind.isSize()) SpanStyle(fontSize = it.kind.trim('^').toInt().sp) else null
            }
            if (style != null) annotated.addStyle(style, toShown[it.start], toShown[it.end])
        }
        underlined.forEach {
            annotated.addStyle(SpanStyle(textDecoration = TextDecoration.Underline), toShown[it.start], toShown[it.end])
        }
        markup.spans.filter { it.kind == "~~" }.forEach { strike ->
            val from = toShown[strike.start]
            val to = toShown[strike.end]
            annotated.addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), from, to)
            underlined.forEach {
                val a = maxOf(from, toShown[it.start])
                val b = minOf(to, toShown[it.end])
                if (a < b) annotated.addStyle(
                    SpanStyle(textDecoration = TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))), a, b,
                )
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = toShown[offset.coerceIn(0, text.length)]

            override fun transformedToOriginal(offset: Int): Int = when {
                shownToRaw.isEmpty() -> 0
                offset <= 0 -> shownToRaw[0]
                else -> shownToRaw[(offset - 1).coerceAtMost(shownToRaw.lastIndex)] + 1
            }
        }
        TransformedText(annotated.toAnnotatedString(), mapping)
    }
}
