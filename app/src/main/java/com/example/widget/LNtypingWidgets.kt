package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

object LNtypingWidgetActions {
    const val EXTRA_ACTION_TYPE = "lntyping_widget_action"
    const val ACTION_QUICK_WRITE = "quick_write"
    const val ACTION_OPEN_DOCUMENT = "open_document"
    const val EXTRA_DOCUMENT_ID = "lntyping_document_id"
}

enum class WidgetBackground(val label: String, val drawable: Int, val ink: Long) {
    AGED("Kertas tua", R.drawable.widget_bg_aged, 0xFF3A2A18),
    KRAFT("Kraft", R.drawable.widget_bg_kraft, 0xFF24170B),
    LINED("Bergaris", R.drawable.widget_bg_lined, 0xFF2E261C),
    AIRMAIL("Pos udara", R.drawable.widget_bg_airmail, 0xFF22344F),
    LEDGER("Buku kas", R.drawable.widget_bg_ledger, 0xFF23301F),
    NIGHT("Malam", R.drawable.widget_bg_night, 0xFFF1E6CC),
}

enum class WidgetFont(val label: String, val viewId: Int) {
    TYPEWRITER("Mesin tik", R.id.widget_text_type),
    SERIF("Klasik", R.id.widget_text_serif),
    SCRIPT("Tulisan tangan", R.id.widget_text_script),
}

enum class WidgetMode(val label: String) {
    NOTE("Catatan"), CHECK("Centang"), NUMBER("Nomor"), LINES("Garis")
}

fun noteItems(text: String): List<String> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }

data class NoteWidgetData(
    val text: String = "",
    val background: WidgetBackground = WidgetBackground.AGED,
    val font: WidgetFont = WidgetFont.TYPEWRITER,
    val mode: WidgetMode = WidgetMode.NOTE,
    val done: Set<Int> = emptySet(),
)

/** One small record per widget placed on the home screen. */
object NoteWidgetStore {
    private fun prefs(context: Context) = context.getSharedPreferences("note_widgets", Context.MODE_PRIVATE)

    fun load(context: Context, id: Int): NoteWidgetData {
        val p = prefs(context)
        return NoteWidgetData(
            text = p.getString("text_$id", "").orEmpty(),
            background = WidgetBackground.entries.firstOrNull { it.name == p.getString("bg_$id", null) }
                ?: WidgetBackground.AGED,
            font = WidgetFont.entries.firstOrNull { it.name == p.getString("font_$id", null) }
                ?: WidgetFont.TYPEWRITER,
            mode = WidgetMode.entries.firstOrNull { it.name == p.getString("mode_$id", null) }
                ?: WidgetMode.NOTE,
            done = p.getStringSet("done_$id", null).orEmpty().mapNotNull { it.toIntOrNull() }.toSet(),
        )
    }

    fun save(context: Context, id: Int, data: NoteWidgetData) {
        prefs(context).edit()
            .putString("text_$id", data.text)
            .putString("bg_$id", data.background.name)
            .putString("font_$id", data.font.name)
            .putString("mode_$id", data.mode.name)
            .putStringSet("done_$id", data.done.map { it.toString() }.toSet())
            .apply()
    }

    fun delete(context: Context, id: Int) {
        prefs(context).edit().remove("text_$id").remove("bg_$id").remove("font_$id").remove("mode_$id").remove("done_$id").apply()
    }
}

private const val ACTION_PREVIOUS = "com.example.widget.PREVIOUS_BACKGROUND"
private const val ACTION_NEXT = "com.example.widget.NEXT_BACKGROUND"
private const val ACTION_TOGGLE = "com.example.widget.TOGGLE_ITEM"
private const val EXTRA_ITEM = "item"
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

class NoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { render(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        render(context, manager, id)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { NoteWidgetStore.delete(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val item = intent.getIntExtra(EXTRA_ITEM, -1)
            if (id == AppWidgetManager.INVALID_APPWIDGET_ID || item < 0) return
            val data = NoteWidgetStore.load(context, id)
            val done = if (item in data.done) data.done - item else data.done + item
            NoteWidgetStore.save(context, id, data.copy(done = done))
            render(context, AppWidgetManager.getInstance(context), id)
            return
        }
        val step = when (intent.action) {
            ACTION_PREVIOUS -> -1
            ACTION_NEXT -> 1
            else -> return super.onReceive(context, intent)
        }
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val data = NoteWidgetStore.load(context, id)
        val all = WidgetBackground.entries
        val next = all[(data.background.ordinal + step + all.size) % all.size]
        NoteWidgetStore.save(context, id, data.copy(background = next))
        render(context, AppWidgetManager.getInstance(context), id)
    }

    companion object {
        fun ids(context: Context): IntArray = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, NoteWidgetProvider::class.java))

        fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val data = NoteWidgetStore.load(context, id)
            val ink = data.background.ink.toInt()
            val views = RemoteViews(context.packageName, R.layout.widget_note)
            views.setImageViewResource(R.id.widget_bg, data.background.drawable)
            WidgetFont.entries.forEach { font ->
                views.setViewVisibility(font.viewId, if (font == data.font) View.VISIBLE else View.GONE)
                views.setTextViewText(font.viewId, data.text.ifBlank { "Ketuk untuk menulis…" })
                views.setTextColor(font.viewId, ink)
            }
            listOf(R.id.widget_prev, R.id.widget_edit, R.id.widget_new, R.id.widget_next)
                .forEach { views.setTextColor(it, ink) }

            val edit = Intent(context, WidgetEditActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .setData(Uri.parse("lntyping://widget/$id/edit"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            val editIntent = PendingIntent.getActivity(context, id, edit, FLAGS)
            WidgetFont.entries.forEach { views.setOnClickPendingIntent(it.viewId, editIntent) }
            views.setOnClickPendingIntent(R.id.widget_edit, editIntent)

            val write = Intent(context, MainActivity::class.java)
                .putExtra(LNtypingWidgetActions.EXTRA_ACTION_TYPE, LNtypingWidgetActions.ACTION_QUICK_WRITE)
                .setData(Uri.parse("lntyping://widget/$id/new"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            views.setOnClickPendingIntent(R.id.widget_new, PendingIntent.getActivity(context, id, write, FLAGS))

            fun slide(action: String): PendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                Intent(context, NoteWidgetProvider::class.java)
                    .setAction(action)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .setData(Uri.parse("lntyping://widget/$id/$action")),
                FLAGS,
            )
            views.setOnClickPendingIntent(R.id.widget_prev, slide(ACTION_PREVIOUS))
            views.setOnClickPendingIntent(R.id.widget_next, slide(ACTION_NEXT))
            renderList(context, manager, id, data, views, editIntent)
            manager.updateAppWidget(id, views)
        }

        /** Notebook rows: margin marker, red margin rule, text. Unfinished items come first. */
        private fun renderList(
            context: Context, manager: AppWidgetManager, id: Int,
            data: NoteWidgetData, views: RemoteViews, editIntent: PendingIntent,
        ) {
            views.removeAllViews(R.id.widget_list)
            val items = noteItems(data.text)
            val asList = data.mode != WidgetMode.NOTE && items.isNotEmpty()
            views.setViewVisibility(R.id.widget_list, if (asList) View.VISIBLE else View.GONE)
            if (!asList) return
            WidgetFont.entries.forEach { views.setViewVisibility(it.viewId, View.GONE) }

            val ink = data.background.ink.toInt()
            val faded = (ink and 0x00FFFFFF) or 0x70000000
            val height = manager.getAppWidgetOptions(id)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val space = ((height - 56) / 28).coerceIn(1, 12)
            val order = items.indices.sortedBy { it in data.done }
            val visible = if (items.size > space) (space - 1).coerceAtLeast(1) else space

            order.take(visible).forEach { i ->
                val done = i in data.done
                val row = RemoteViews(context.packageName, R.layout.widget_row)
                val marker = when (data.mode) {
                    WidgetMode.CHECK -> if (done) "[✕]" else "[  ]"
                    WidgetMode.NUMBER -> "${i + 1}."
                    else -> if (done) "✓" else ""
                }
                val label = SpannableString(items[i])
                if (done) label.setSpan(StrikethroughSpan(), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                row.setTextViewText(R.id.row_marker, marker)
                row.setTextColor(R.id.row_marker, ink)
                WidgetFont.entries.forEach { font ->
                    val view = when (font) {
                        WidgetFont.TYPEWRITER -> R.id.row_type
                        WidgetFont.SERIF -> R.id.row_serif
                        WidgetFont.SCRIPT -> R.id.row_script
                    }
                    row.setViewVisibility(view, if (font == data.font) View.VISIBLE else View.GONE)
                    row.setTextViewText(view, label)
                    row.setTextColor(view, if (done) faded else ink)
                }
                row.setInt(R.id.row_rule, "setBackgroundColor", (ink and 0x00FFFFFF) or 0x30000000)
                val toggle = Intent(context, NoteWidgetProvider::class.java)
                    .setAction(ACTION_TOGGLE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(EXTRA_ITEM, i)
                    .setData(Uri.parse("lntyping://widget/$id/item/$i"))
                row.setOnClickPendingIntent(R.id.row_root, PendingIntent.getBroadcast(context, id, toggle, FLAGS))
                views.addView(R.id.widget_list, row)
            }
            val done = data.done.count { it in items.indices }
            val footer = RemoteViews(context.packageName, R.layout.widget_row)
            footer.setTextViewText(R.id.row_marker, "")
            val more = items.size - visible
            footer.setTextViewText(R.id.row_type, (if (more > 0) "+$more lagi · " else "") + "$done/${items.size} selesai")
            footer.setTextColor(R.id.row_type, faded)
            footer.setOnClickPendingIntent(R.id.row_root, editIntent)
            if (more > 0 || (data.mode == WidgetMode.CHECK && items.size < space)) {
                views.addView(R.id.widget_list, footer)
            }
        }
    }
}
