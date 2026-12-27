package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.WidgetPreferences
import com.example.data.WidgetPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

object LNtypingWidgetActions {
    const val EXTRA_ACTION_TYPE = "lntyping_widget_action"
    const val ACTION_QUICK_WRITE = "quick_write"
    const val ACTION_OPEN_DOCUMENT = "open_document"
    const val EXTRA_DOCUMENT_ID = "lntyping_document_id"
}

private fun buildPendingIntent(
    context: Context,
    requestCode: Int,
    actionType: String,
    documentId: Long = -1L,
): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(LNtypingWidgetActions.EXTRA_ACTION_TYPE, actionType)
        if (documentId > 0L) {
            putExtra(LNtypingWidgetActions.EXTRA_DOCUMENT_ID, documentId)
        }
    }
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getActivity(context, requestCode, intent, flags)
}

object WidgetSyncHelper {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val curatedDailyQuotes = listOf(
        "Every great page begins with a single quiet keystroke." to "LNtyping Studio",
        "Write without editing. Shape it only after the ink dries." to "LNtyping Studio",
        "Simplicity is the hardest sentence to leave untouched." to "LNtyping Studio",
        "A dark desk and a warm lamp turn silence into language." to "LNtyping Studio",
        "Your draft does not need to be finished to be honest." to "LNtyping Studio",
    )

    fun refreshAll(context: Context) {
        scope.launch {
            val manager = AppWidgetManager.getInstance(context)
            val appCtx = context.applicationContext
            val db = AppDatabase.getInstance(appCtx)
            val prefs = WidgetPreferencesRepository(appCtx).getSnapshot()
            val docs = db.documentDao().getAllSnapshot()
            val favQuotes = db.quoteDao().getFavoritesSnapshot()

            val targetDoc = docs.firstOrNull { it.id == prefs.selectedDocumentId } ?: docs.firstOrNull()
            val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val dailyQuote = if (favQuotes.isNotEmpty()) {
                val q = favQuotes[dayIdx % favQuotes.size]
                q.text to (q.author.ifBlank { q.sourceTitle.ifBlank { "Saved Quote" } })
            } else {
                curatedDailyQuotes[dayIdx % curatedDailyQuotes.size]
            }

            val favoriteQuote = favQuotes.firstOrNull { it.id == prefs.selectedQuoteId }
                ?: favQuotes.firstOrNull()

            // 1. Daily Quote
            val dqIds = manager.getAppWidgetIds(ComponentName(appCtx, DailyQuoteWidgetProvider::class.java))
            dqIds.forEach { id ->
                manager.updateAppWidget(
                    id,
                    buildDailyQuoteViews(appCtx, id, prefs, dailyQuote.first, dailyQuote.second),
                )
            }

            // 2. My Writing
            val mwIds = manager.getAppWidgetIds(ComponentName(appCtx, MyWritingWidgetProvider::class.java))
            mwIds.forEach { id ->
                manager.updateAppWidget(
                    id,
                    buildMyWritingViews(appCtx, id, prefs, targetDoc?.id ?: -1L, targetDoc?.title, targetDoc?.content?.let { com.example.util.RichTextHelper.toPlain(it) }, targetDoc?.wordCount ?: 0),
                )
            }

            // 3. Quick Write
            val qwIds = manager.getAppWidgetIds(ComponentName(appCtx, QuickWriteWidgetProvider::class.java))
            qwIds.forEach { id ->
                manager.updateAppWidget(id, buildQuickWriteViews(appCtx, id, prefs))
            }

            // 4. Favorite Quote
            val fqIds = manager.getAppWidgetIds(ComponentName(appCtx, FavoriteQuoteWidgetProvider::class.java))
            fqIds.forEach { id ->
                val text = favoriteQuote?.text ?: "Save any passage from the editor or Share Studio to pin it here."
                val author = favoriteQuote?.author?.ifBlank { favoriteQuote.sourceTitle } ?: "LNtyping"
                manager.updateAppWidget(id, buildFavoriteQuoteViews(appCtx, id, prefs, text, author))
            }

            // 5. Writing Clock
            val wcIds = manager.getAppWidgetIds(ComponentName(appCtx, WritingClockWidgetProvider::class.java))
            wcIds.forEach { id ->
                val excerpt = targetDoc?.content?.let { com.example.util.RichTextHelper.toPlain(it) }?.trim()?.take(110)?.ifBlank { null }
                    ?: dailyQuote.first
                manager.updateAppWidget(
                    id,
                    buildWritingClockViews(appCtx, id, prefs, targetDoc?.id ?: -1L, excerpt),
                )
            }
        }
    }

    private fun applyBg(views: RemoteViews, prefs: WidgetPreferences) {
        views.setInt(R.id.widget_root, "setBackgroundColor", prefs.resolvedBgHex.toInt())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewOutlinePreferredRadiusDimen(R.id.widget_root, android.R.dimen.system_app_widget_background_radius)
        }
    }

    private fun buildDailyQuoteViews(
        context: Context,
        widgetId: Int,
        prefs: WidgetPreferences,
        quoteText: String,
        author: String,
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_daily_quote).apply {
        applyBg(this, prefs)
        val textColor = prefs.resolvedTextHex.toInt()
        val accent = prefs.resolvedAccentHex.toInt()
        val muted = prefs.resolvedMutedHex.toInt()
        setTextColor(R.id.widget_label, accent)
        setTextViewText(R.id.widget_quote_text, "“$quoteText”")
        setTextColor(R.id.widget_quote_text, textColor)
        setTextViewText(R.id.widget_author, "— $author")
        setTextColor(R.id.widget_author, muted)
        setTextColor(R.id.widget_brand, accent)
        setViewVisibility(R.id.widget_brand, if (prefs.showBranding) View.VISIBLE else View.GONE)
        setOnClickPendingIntent(
            R.id.widget_root,
            buildPendingIntent(context, widgetId + 1000, LNtypingWidgetActions.ACTION_OPEN_DOCUMENT),
        )
    }

    private fun buildMyWritingViews(
        context: Context,
        widgetId: Int,
        prefs: WidgetPreferences,
        docId: Long,
        title: String?,
        content: String?,
        words: Int,
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_my_writing).apply {
        applyBg(this, prefs)
        val textColor = prefs.resolvedTextHex.toInt()
        val accent = prefs.resolvedAccentHex.toInt()
        val muted = prefs.resolvedMutedHex.toInt()
        setTextViewText(R.id.widget_doc_title, title?.ifBlank { "Untitled Draft" } ?: "Untitled Draft")
        setTextColor(R.id.widget_doc_title, accent)
        val excerpt = content?.trim()?.take(180)?.ifBlank { null } ?: "Tap to open your sheet and continue writing."
        setTextViewText(R.id.widget_doc_excerpt, excerpt)
        setTextColor(R.id.widget_doc_excerpt, textColor)
        setTextViewText(R.id.widget_doc_meta, "$words words · Tap to open")
        setTextColor(R.id.widget_doc_meta, muted)
        setTextColor(R.id.widget_brand, muted)
        setViewVisibility(R.id.widget_brand, if (prefs.showBranding) View.VISIBLE else View.GONE)
        setOnClickPendingIntent(
            R.id.widget_root,
            buildPendingIntent(context, widgetId + 2000, LNtypingWidgetActions.ACTION_OPEN_DOCUMENT, docId),
        )
    }

    private fun buildQuickWriteViews(
        context: Context,
        widgetId: Int,
        prefs: WidgetPreferences,
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_quick_write).apply {
        applyBg(this, prefs)
        setTextColor(R.id.widget_quick_badge, prefs.resolvedAccentHex.toInt())
        setTextColor(R.id.widget_quick_title, prefs.resolvedTextHex.toInt())
        setTextColor(R.id.widget_brand, prefs.resolvedMutedHex.toInt())
        setViewVisibility(R.id.widget_brand, if (prefs.showBranding) View.VISIBLE else View.GONE)
        setOnClickPendingIntent(
            R.id.widget_root,
            buildPendingIntent(context, widgetId + 3000, LNtypingWidgetActions.ACTION_QUICK_WRITE),
        )
    }

    private fun buildFavoriteQuoteViews(
        context: Context,
        widgetId: Int,
        prefs: WidgetPreferences,
        quoteText: String,
        author: String,
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_favorite_quote).apply {
        applyBg(this, prefs)
        setTextColor(R.id.widget_fav_label, prefs.resolvedAccentHex.toInt())
        setTextViewText(R.id.widget_fav_text, "“$quoteText”")
        setTextColor(R.id.widget_fav_text, prefs.resolvedTextHex.toInt())
        setTextViewText(R.id.widget_fav_author, author.ifBlank { "LNtyping" })
        setTextColor(R.id.widget_fav_author, prefs.resolvedMutedHex.toInt())
        setTextColor(R.id.widget_brand, prefs.resolvedAccentHex.toInt())
        setViewVisibility(R.id.widget_brand, if (prefs.showBranding) View.VISIBLE else View.GONE)
        setOnClickPendingIntent(
            R.id.widget_root,
            buildPendingIntent(context, widgetId + 4000, LNtypingWidgetActions.ACTION_OPEN_DOCUMENT),
        )
    }

    private fun buildWritingClockViews(
        context: Context,
        widgetId: Int,
        prefs: WidgetPreferences,
        docId: Long,
        excerpt: String,
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_writing_clock).apply {
        applyBg(this, prefs)
        val textColor = prefs.resolvedTextHex.toInt()
        val accent = prefs.resolvedAccentHex.toInt()
        setTextColor(R.id.widget_clock, textColor)
        setTextColor(R.id.widget_date, accent)
        setTextViewText(R.id.widget_clock_excerpt, excerpt)
        setTextColor(
            R.id.widget_clock_excerpt,
            Color.argb(215, Color.red(textColor), Color.green(textColor), Color.blue(textColor)),
        )
        setTextColor(R.id.widget_brand, accent)
        setViewVisibility(R.id.widget_brand, if (prefs.showBranding) View.VISIBLE else View.GONE)
        setOnClickPendingIntent(
            R.id.widget_root,
            buildPendingIntent(context, widgetId + 5000, LNtypingWidgetActions.ACTION_OPEN_DOCUMENT, docId),
        )
    }
}

class DailyQuoteWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetSyncHelper.refreshAll(context)
    }
}

class MyWritingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetSyncHelper.refreshAll(context)
    }
}

class QuickWriteWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetSyncHelper.refreshAll(context)
    }
}

class FavoriteQuoteWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetSyncHelper.refreshAll(context)
    }
}

class WritingClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetSyncHelper.refreshAll(context)
    }
}
