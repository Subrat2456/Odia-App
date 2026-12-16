package com.subrat.odiasahityayuga.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "odia_sahitya_preferences"
)

enum class AppThemeMode(val labelOdia: String) {
    LIGHT("ଆଲୋକ (Warm Ivory)"),
    SEPIA("ସେପିଆ (ପୋଥି ପୃଷ୍ଠା)"),
    DARK("ଅନ୍ଧକାର (Deep Charcoal)"),
    AMOLED("ଆମୋଲେଡ୍ (Pure Black)")
}

enum class ReaderFontFamily(val labelOdia: String) {
    NOTO_SANS_ORIYA("ନୋଟୋ ସାନ୍ସ ଓଡ଼ିଆ (Noto Sans Oriya)"),
    NOTO_SERIF_ORIYA("ନୋଟୋ ସେରିଫ୍ ଓଡ଼ିଆ (Noto Serif Oriya)"),
    INTER("ଇଣ୍ଟର୍ (Inter / Bilingual)")
}

data class ReaderSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.NOTO_SANS_ORIYA,
    val fontSizeSp: Float = 18f,
    val lineSpacingMultiplier: Float = 1.55f,
    val paragraphSpacingDp: Int = 14,
    val fullScreenReader: Boolean = false,
    val showEnglishSubtitles: Boolean = true,
    val autoScrollSpeedMs: Int = 45
)

class ReaderPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val PARAGRAPH_SPACING = intPreferencesKey("paragraph_spacing")
        val FULL_SCREEN = booleanPreferencesKey("full_screen_reader")
        val SHOW_ENGLISH = booleanPreferencesKey("show_english_subtitles")
        val AUTO_SCROLL_MS = intPreferencesKey("auto_scroll_ms")
    }

    val settingsFlow: Flow<ReaderSettings> = context.readerDataStore.data.map { prefs ->
        ReaderSettings(
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name)
            }.getOrDefault(AppThemeMode.LIGHT),
            fontFamily = runCatching {
                ReaderFontFamily.valueOf(prefs[Keys.FONT_FAMILY] ?: ReaderFontFamily.NOTO_SANS_ORIYA.name)
            }.getOrDefault(ReaderFontFamily.NOTO_SANS_ORIYA),
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 18f).coerceIn(12f, 36f),
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING] ?: 1.55f).coerceIn(1.1f, 2.2f),
            paragraphSpacingDp = (prefs[Keys.PARAGRAPH_SPACING] ?: 14).coerceIn(6, 32),
            fullScreenReader = prefs[Keys.FULL_SCREEN] ?: false,
            showEnglishSubtitles = prefs[Keys.SHOW_ENGLISH] ?: true,
            autoScrollSpeedMs = (prefs[Keys.AUTO_SCROLL_MS] ?: 45).coerceIn(15, 120)
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.readerDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFontFamily(font: ReaderFontFamily) {
        context.readerDataStore.edit { it[Keys.FONT_FAMILY] = font.name }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.readerDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(12f, 36f) }
    }

    suspend fun setLineSpacing(multiplier: Float) {
        context.readerDataStore.edit { it[Keys.LINE_SPACING] = multiplier.coerceIn(1.1f, 2.2f) }
    }

    suspend fun setParagraphSpacing(dp: Int) {
        context.readerDataStore.edit { it[Keys.PARAGRAPH_SPACING] = dp.coerceIn(6, 32) }
    }

    suspend fun setFullScreen(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.FULL_SCREEN] = enabled }
    }

    suspend fun setShowEnglishSubtitles(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.SHOW_ENGLISH] = enabled }
    }
}
