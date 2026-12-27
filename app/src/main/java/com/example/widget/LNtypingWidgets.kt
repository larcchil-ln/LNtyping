package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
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

data class NoteWidgetData(
    val text: String = "",
    val background: WidgetBackground = WidgetBackground.AGED,
    val font: WidgetFont = WidgetFont.TYPEWRITER,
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
        )
    }

    fun save(context: Context, id: Int, data: NoteWidgetData) {
        prefs(context).edit()
            .putString("text_$id", data.text)
            .putString("bg_$id", data.background.name)
            .putString("font_$id", data.font.name)
            .apply()
    }

    fun delete(context: Context, id: Int) {
        prefs(context).edit().remove("text_$id").remove("bg_$id").remove("font_$id").apply()
    }
}

private const val ACTION_PREVIOUS = "com.example.widget.PREVIOUS_BACKGROUND"
private const val ACTION_NEXT = "com.example.widget.NEXT_BACKGROUND"
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

class NoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { render(context, appWidgetManager, it) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { NoteWidgetStore.delete(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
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
            manager.updateAppWidget(id, views)
        }
    }
}
