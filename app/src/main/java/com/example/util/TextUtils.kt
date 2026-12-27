package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

data class TextStats(
    val words: Int,
    val characters: Int,
    val charactersNoSpaces: Int,
    val lines: Int,
    val readingMinutes: Int,
) {
    val readingTimeLabel: String
        get() = when {
            words == 0 -> "0 min read"
            readingMinutes <= 1 -> "1 min read"
            else -> "$readingMinutes min read"
        }

    companion object {
        fun compute(raw: String): TextStats {
            val text = RichTextHelper.toPlain(raw)
            if (text.isEmpty()) return TextStats(0, 0, 0, 1, 0)
            val trimmed = text.trim()
            val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
            val chars = text.length
            val charsNoSpaces = text.count { !it.isWhitespace() }
            val lines = text.count { it == '\n' } + 1
            val readingMinutes = if (words == 0) 0 else ceil(words / 200.0).toInt()
            return TextStats(words, chars, charsNoSpaces, lines, readingMinutes)
        }
    }
}

object DateFormatter {
    private val sameDayFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    fun formatModified(timestampMs: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestampMs
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "Today, ${sameDayFormat.format(Date(timestampMs))}"
            diff < 172_800_000L -> "Yesterday"
            else -> shortDateFormat.format(Date(timestampMs))
        }
    }
}

/**
 * Bounded undo/redo stack for the active document editor.
 */
class UndoRedoHistory(private val maxSize: Int = 80) {
    private val undoStack = ArrayDeque<Pair<String, Int>>()
    private val redoStack = ArrayDeque<Pair<String, Int>>()
    private var lastPushTime = 0L

    fun reset(initialText: String, cursor: Int = initialText.length) {
        undoStack.clear()
        redoStack.clear()
        undoStack.addLast(initialText to cursor)
        lastPushTime = System.currentTimeMillis()
    }

    fun record(text: String, cursor: Int, forceSnapshot: Boolean = false) {
        val last = undoStack.lastOrNull()
        if (last != null && last.first == text) return
        val now = System.currentTimeMillis()
        val isBoundary = forceSnapshot || (now - lastPushTime > 700L) ||
            text.endsWith(" ") || text.endsWith("\n")
        if (isBoundary || undoStack.size <= 1) {
            undoStack.addLast(text to cursor)
            if (undoStack.size > maxSize) undoStack.removeFirst()
            lastPushTime = now
        } else {
            // Coalesce rapid character edits into top frame
            if (undoStack.size >= 2) {
                undoStack.removeLast()
            }
            undoStack.addLast(text to cursor)
        }
        redoStack.clear()
    }

    val canUndo: Boolean get() = undoStack.size > 1
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun undo(): Pair<String, Int>? {
        if (undoStack.size <= 1) return null
        val current = undoStack.removeLast()
        redoStack.addLast(current)
        return undoStack.lastOrNull()
    }

    fun redo(): Pair<String, Int>? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(next)
        return next
    }
}
