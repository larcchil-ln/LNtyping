package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EditorTextAlignment
import com.example.model.TypewriterFont
import com.example.model.TypewriterSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ln_typing_prefs")

class SettingsRepository(private val context: Context) {

    suspend fun exportRaw(): Map<String, Any> =
        context.dataStore.data.first().asMap().entries.associate { it.key.name to it.value }

    suspend fun importRaw(values: Map<String, Any>) {
        context.dataStore.edit { p ->
            p.clear()
            values.forEach { (k, v) ->
                when (v) {
                    is String -> p[stringPreferencesKey(k)] = v
                    is Boolean -> p[booleanPreferencesKey(k)] = v
                    is Long -> p[longPreferencesKey(k)] = v
                    is Float -> p[floatPreferencesKey(k)] = v
                    is Int -> p[androidx.datastore.preferences.core.intPreferencesKey(k)] = v
                }
            }
        }
    }

    private object Keys {
        val PRESET_ID = stringPreferencesKey("preset_id")
        val BG_COLOR = longPreferencesKey("bg_color")
        val PAPER_COLOR = longPreferencesKey("paper_color")
        val INK_COLOR = longPreferencesKey("ink_color")
        val SPOTLIGHT_TINT = longPreferencesKey("spotlight_tint")
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val DARK_APPEARANCE = booleanPreferencesKey("dark_appearance")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val PAPER_WIDTH = floatPreferencesKey("paper_width")
        val TEXT_ALIGNMENT = stringPreferencesKey("text_alignment")
        val TITLE_ALIGNMENT = stringPreferencesKey("title_alignment")
        val BOOK_LINES = booleanPreferencesKey("book_lines")
        val SPOTLIGHT_ENABLED = booleanPreferencesKey("spotlight_enabled_v2")
        val SPOTLIGHT_INTENSITY = floatPreferencesKey("spotlight_intensity")
        val SPOTLIGHT_SIZE = floatPreferencesKey("spotlight_size")
        val SPOTLIGHT_WARMTH = floatPreferencesKey("spotlight_warmth")
        val CARRIAGE_ENABLED = booleanPreferencesKey("carriage_enabled")
        val TYPING_SOUND = booleanPreferencesKey("typing_sound")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val TYPEWRITER_ANIM = booleanPreferencesKey("typewriter_anim")
        val AUTO_CENTER = booleanPreferencesKey("auto_center")
        val SHOW_VIRTUAL_KB = booleanPreferencesKey("show_virtual_kb")
        val DEFAULT_AUTHOR = stringPreferencesKey("default_author")
        val LAST_DOC_ID = longPreferencesKey("last_doc_id")
        val WELCOME_DONE = booleanPreferencesKey("welcome_done")
    }

    val settingsFlow: Flow<TypewriterSettings> = context.dataStore.data.map { prefs ->
        val defaults = TypewriterSettings()
        TypewriterSettings(
            presetId = prefs[Keys.PRESET_ID] ?: defaults.presetId,
            backgroundColorHex = prefs[Keys.BG_COLOR] ?: defaults.backgroundColorHex,
            paperColorHex = prefs[Keys.PAPER_COLOR] ?: defaults.paperColorHex,
            inkColorHex = prefs[Keys.INK_COLOR] ?: defaults.inkColorHex,
            spotlightTintHex = prefs[Keys.SPOTLIGHT_TINT] ?: defaults.spotlightTintHex,
            accentColorHex = prefs[Keys.ACCENT_COLOR] ?: defaults.accentColorHex,
            isDarkAppearance = prefs[Keys.DARK_APPEARANCE] ?: defaults.isDarkAppearance,
            fontFamily = TypewriterFont.fromId(prefs[Keys.FONT_FAMILY] ?: defaults.fontFamily.id),
            fontSizeSp = prefs[Keys.FONT_SIZE] ?: defaults.fontSizeSp,
            lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: defaults.lineSpacingMultiplier,
            paperWidthDp = prefs[Keys.PAPER_WIDTH] ?: defaults.paperWidthDp,
            textAlignment = EditorTextAlignment.fromId(prefs[Keys.TEXT_ALIGNMENT] ?: defaults.textAlignment.id),
            titleAlignment = EditorTextAlignment.fromId(prefs[Keys.TITLE_ALIGNMENT] ?: defaults.titleAlignment.id),
            spotlightEnabled = prefs[Keys.SPOTLIGHT_ENABLED] ?: defaults.spotlightEnabled,
            spotlightIntensity = prefs[Keys.SPOTLIGHT_INTENSITY] ?: defaults.spotlightIntensity,
            spotlightSizeDp = prefs[Keys.SPOTLIGHT_SIZE] ?: defaults.spotlightSizeDp,
            spotlightWarmth = prefs[Keys.SPOTLIGHT_WARMTH] ?: defaults.spotlightWarmth,
            carriageEnabled = prefs[Keys.CARRIAGE_ENABLED] ?: defaults.carriageEnabled,
            typingSoundEnabled = prefs[Keys.TYPING_SOUND] ?: defaults.typingSoundEnabled,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: defaults.hapticFeedbackEnabled,
            typewriterAnimationEnabled = prefs[Keys.TYPEWRITER_ANIM] ?: defaults.typewriterAnimationEnabled,
            bookLinesEnabled = prefs[Keys.BOOK_LINES] ?: defaults.bookLinesEnabled,
            autoCenterLineEnabled = prefs[Keys.AUTO_CENTER] ?: defaults.autoCenterLineEnabled,
            showVirtualKeyboard = prefs[Keys.SHOW_VIRTUAL_KB] ?: defaults.showVirtualKeyboard,
            defaultAuthorName = prefs[Keys.DEFAULT_AUTHOR] ?: defaults.defaultAuthorName,
            lastDocumentId = prefs[Keys.LAST_DOC_ID] ?: defaults.lastDocumentId,
            hasCompletedWelcome = prefs[Keys.WELCOME_DONE] ?: defaults.hasCompletedWelcome,
        )
    }

    suspend fun saveSettings(settings: TypewriterSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRESET_ID] = settings.presetId
            prefs[Keys.BG_COLOR] = settings.backgroundColorHex
            prefs[Keys.PAPER_COLOR] = settings.paperColorHex
            prefs[Keys.INK_COLOR] = settings.inkColorHex
            prefs[Keys.SPOTLIGHT_TINT] = settings.spotlightTintHex
            prefs[Keys.ACCENT_COLOR] = settings.accentColorHex
            prefs[Keys.DARK_APPEARANCE] = settings.isDarkAppearance
            prefs[Keys.FONT_FAMILY] = settings.fontFamily.id
            prefs[Keys.FONT_SIZE] = settings.fontSizeSp
            prefs[Keys.LINE_SPACING] = settings.lineSpacingMultiplier
            prefs[Keys.PAPER_WIDTH] = settings.paperWidthDp
            prefs[Keys.TEXT_ALIGNMENT] = settings.textAlignment.id
            prefs[Keys.TITLE_ALIGNMENT] = settings.titleAlignment.id
            prefs[Keys.SPOTLIGHT_ENABLED] = settings.spotlightEnabled
            prefs[Keys.SPOTLIGHT_INTENSITY] = settings.spotlightIntensity
            prefs[Keys.SPOTLIGHT_SIZE] = settings.spotlightSizeDp
            prefs[Keys.SPOTLIGHT_WARMTH] = settings.spotlightWarmth
            prefs[Keys.CARRIAGE_ENABLED] = settings.carriageEnabled
            prefs[Keys.TYPING_SOUND] = settings.typingSoundEnabled
            prefs[Keys.HAPTIC_FEEDBACK] = settings.hapticFeedbackEnabled
            prefs[Keys.TYPEWRITER_ANIM] = settings.typewriterAnimationEnabled
            prefs[Keys.BOOK_LINES] = settings.bookLinesEnabled
            prefs[Keys.AUTO_CENTER] = settings.autoCenterLineEnabled
            prefs[Keys.SHOW_VIRTUAL_KB] = settings.showVirtualKeyboard
            prefs[Keys.DEFAULT_AUTHOR] = settings.defaultAuthorName
            prefs[Keys.LAST_DOC_ID] = settings.lastDocumentId
            prefs[Keys.WELCOME_DONE] = settings.hasCompletedWelcome
        }
    }
}
