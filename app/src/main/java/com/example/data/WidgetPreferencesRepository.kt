package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "ln_typing_widgets")

enum class WidgetTheme(val id: String, val label: String, val bgHex: Long, val textHex: Long, val accentHex: Long, val mutedHex: Long) {
    MIDNIGHT("midnight", "Dark", 0xFF12110F, 0xFFF5EFE0, 0xFFC5A065, 0xFF9F9686),
    CREAM("cream", "Cream", 0xFFF5EFE0, 0xFF231F1A, 0xFF8C6D3F, 0xFF6B6254),
    OLED("oled", "Pure OLED", 0xFF000000, 0xFFEAE4D7, 0xFFC5A065, 0xFF8E8779);

    companion object {
        fun fromId(id: String): WidgetTheme = entries.firstOrNull { it.id == id } ?: MIDNIGHT
    }
}

enum class WidgetFontStyle(val id: String, val label: String) {
    TYPEWRITER("monospace", "Typewriter"),
    SERIF("serif", "Literary Serif"),
    SANS("sans", "Minimal Sans");

    companion object {
        fun fromId(id: String): WidgetFontStyle = entries.firstOrNull { it.id == id } ?: TYPEWRITER
    }
}

data class WidgetPreferences(
    val theme: WidgetTheme = WidgetTheme.MIDNIGHT,
    val fontStyle: WidgetFontStyle = WidgetFontStyle.TYPEWRITER,
    val customBgHex: Long? = null,
    val customTextHex: Long? = null,
    val showBranding: Boolean = true,
    val selectedDocumentId: Long = -1L,
    val selectedQuoteId: Long = -1L,
    val dailyQuoteFallback: String = "Every great page begins with a single quiet keystroke.",
    val dailyQuoteAuthor: String = "LNtyping Studio",
) {
    val resolvedBgHex: Long get() = customBgHex ?: theme.bgHex
    val resolvedTextHex: Long get() = customTextHex ?: theme.textHex
    val resolvedAccentHex: Long get() = theme.accentHex
    val resolvedMutedHex: Long get() = theme.mutedHex
}

class WidgetPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("widget_theme")
        val FONT_STYLE = stringPreferencesKey("widget_font")
        val CUSTOM_BG = longPreferencesKey("widget_custom_bg")
        val CUSTOM_TEXT = longPreferencesKey("widget_custom_text")
        val SHOW_BRANDING = booleanPreferencesKey("widget_show_branding")
        val SELECTED_DOC_ID = longPreferencesKey("widget_selected_doc_id")
        val SELECTED_QUOTE_ID = longPreferencesKey("widget_selected_quote_id")
    }

    val preferencesFlow: Flow<WidgetPreferences> = context.widgetDataStore.data.map { prefs ->
        WidgetPreferences(
            theme = WidgetTheme.fromId(prefs[Keys.THEME] ?: WidgetTheme.MIDNIGHT.id),
            fontStyle = WidgetFontStyle.fromId(prefs[Keys.FONT_STYLE] ?: WidgetFontStyle.TYPEWRITER.id),
            customBgHex = prefs[Keys.CUSTOM_BG],
            customTextHex = prefs[Keys.CUSTOM_TEXT],
            showBranding = prefs[Keys.SHOW_BRANDING] ?: true,
            selectedDocumentId = prefs[Keys.SELECTED_DOC_ID] ?: -1L,
            selectedQuoteId = prefs[Keys.SELECTED_QUOTE_ID] ?: -1L,
        )
    }

    suspend fun getSnapshot(): WidgetPreferences = preferencesFlow.first()

    suspend fun save(prefs: WidgetPreferences) {
        context.widgetDataStore.edit { store ->
            store[Keys.THEME] = prefs.theme.id
            store[Keys.FONT_STYLE] = prefs.fontStyle.id
            if (prefs.customBgHex != null) store[Keys.CUSTOM_BG] = prefs.customBgHex else store.remove(Keys.CUSTOM_BG)
            if (prefs.customTextHex != null) store[Keys.CUSTOM_TEXT] = prefs.customTextHex else store.remove(Keys.CUSTOM_TEXT)
            store[Keys.SHOW_BRANDING] = prefs.showBranding
            store[Keys.SELECTED_DOC_ID] = prefs.selectedDocumentId
            store[Keys.SELECTED_QUOTE_ID] = prefs.selectedQuoteId
        }
    }
}
