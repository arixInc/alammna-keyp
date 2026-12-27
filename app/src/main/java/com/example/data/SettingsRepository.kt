package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alamnaDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "alamna_keyp_settings")

class SettingsRepository private constructor(private val context: Context) {

  private object Keys {
    val AUTO_TASHKEEL = booleanPreferencesKey("auto_tashkeel_enabled")
    val TASHKEEL_MODE = stringPreferencesKey("tashkeel_mode")
    val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
    val SHOW_HARAKAT_BAR = booleanPreferencesKey("show_harakat_bar")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
    val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")
    val SOUND_FEEDBACK = booleanPreferencesKey("sound_feedback_enabled")
    val KEY_PREVIEW_POPUP = booleanPreferencesKey("key_preview_popup_enabled")
    val SPACEBAR_CURSOR = booleanPreferencesKey("spacebar_cursor_control")
    val AUTO_CAP_EN = booleanPreferencesKey("auto_capitalize_english")
    val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
    val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
    val SHOW_KEY_BORDERS = booleanPreferencesKey("show_key_borders")
    val KEY_HEIGHT_PRESET = stringPreferencesKey("key_height_preset")
    val KEY_RADIUS_PRESET = stringPreferencesKey("key_radius_preset")
    val KEY_FONT_SIZE_PRESET = stringPreferencesKey("key_font_size_preset")
    val SURFACE_STYLE = stringPreferencesKey("keyboard_surface_style")
  }

  val settingsFlow: Flow<KeyboardSettings> =
    context.alamnaDataStore.data.map { prefs ->
      KeyboardSettings(
        autoTashkeelEnabled = prefs[Keys.AUTO_TASHKEEL] ?: true,
        tashkeelMode =
          enumOrDefault(prefs[Keys.TASHKEEL_MODE], TashkeelMode.INSTANT_PER_CHAR),
        showSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: true,
        showHarakatBar = prefs[Keys.SHOW_HARAKAT_BAR] ?: false,
        hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        hapticStrength =
          enumOrDefault(prefs[Keys.HAPTIC_STRENGTH], HapticStrength.MEDIUM),
        soundFeedbackEnabled = prefs[Keys.SOUND_FEEDBACK] ?: true,
        keyPreviewPopupEnabled = prefs[Keys.KEY_PREVIEW_POPUP] ?: true,
        spacebarCursorControl = prefs[Keys.SPACEBAR_CURSOR] ?: true,
        autoCapitalizeEnglish = prefs[Keys.AUTO_CAP_EN] ?: true,
        doubleSpacePeriod = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: true,
        showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
        showKeyBorders = prefs[Keys.SHOW_KEY_BORDERS] ?: true,
        keyHeightPreset =
          enumOrDefault(prefs[Keys.KEY_HEIGHT_PRESET], KeyboardHeightPreset.STANDARD),
        keyRadiusPreset =
          enumOrDefault(prefs[Keys.KEY_RADIUS_PRESET], KeyRadiusPreset.PILL),
        keyFontSizePreset =
          enumOrDefault(prefs[Keys.KEY_FONT_SIZE_PRESET], KeyFontSizePreset.MEDIUM),
        surfaceStyle =
          enumOrDefault(prefs[Keys.SURFACE_STYLE], KeyboardSurfaceStyle.CLASSIC_GOLD),
      )
    }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
    if (raw == null) return fallback
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
  }

  suspend fun setAutoTashkeelEnabled(enabled: Boolean) {
    context.alamnaDataStore.edit { it[Keys.AUTO_TASHKEEL] = enabled }
  }

  suspend fun setTashkeelMode(mode: TashkeelMode) {
    context.alamnaDataStore.edit { it[Keys.TASHKEEL_MODE] = mode.name }
  }

  suspend fun setShowSuggestions(show: Boolean) {
    context.alamnaDataStore.edit { it[Keys.SHOW_SUGGESTIONS] = show }
  }

  suspend fun setShowHarakatBar(show: Boolean) {
    context.alamnaDataStore.edit { it[Keys.SHOW_HARAKAT_BAR] = show }
  }

  suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
    context.alamnaDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
  }

  suspend fun setHapticStrength(strength: HapticStrength) {
    context.alamnaDataStore.edit { it[Keys.HAPTIC_STRENGTH] = strength.name }
  }

  suspend fun setSoundFeedbackEnabled(enabled: Boolean) {
    context.alamnaDataStore.edit { it[Keys.SOUND_FEEDBACK] = enabled }
  }

  suspend fun setKeyPreviewPopupEnabled(enabled: Boolean) {
    context.alamnaDataStore.edit { it[Keys.KEY_PREVIEW_POPUP] = enabled }
  }

  suspend fun setSpacebarCursorControl(enabled: Boolean) {
    context.alamnaDataStore.edit { it[Keys.SPACEBAR_CURSOR] = enabled }
  }

  suspend fun setAutoCapitalizeEnglish(enabled: Boolean) {
    context.alamnaDataStore.edit { it[Keys.AUTO_CAP_EN] = enabled }
  }

  suspend fun setDoubleSpacePeriod(enabled: Boolean) {
    context.alamnaDataStore.edit { it[Keys.DOUBLE_SPACE_PERIOD] = enabled }
  }

  suspend fun setShowNumberRow(show: Boolean) {
    context.alamnaDataStore.edit { it[Keys.SHOW_NUMBER_ROW] = show }
  }

  suspend fun setShowKeyBorders(show: Boolean) {
    context.alamnaDataStore.edit { it[Keys.SHOW_KEY_BORDERS] = show }
  }

  suspend fun setKeyHeightPreset(preset: KeyboardHeightPreset) {
    context.alamnaDataStore.edit { it[Keys.KEY_HEIGHT_PRESET] = preset.name }
  }

  suspend fun setKeyRadiusPreset(preset: KeyRadiusPreset) {
    context.alamnaDataStore.edit { it[Keys.KEY_RADIUS_PRESET] = preset.name }
  }

  suspend fun setKeyFontSizePreset(preset: KeyFontSizePreset) {
    context.alamnaDataStore.edit { it[Keys.KEY_FONT_SIZE_PRESET] = preset.name }
  }

  suspend fun setSurfaceStyle(style: KeyboardSurfaceStyle) {
    context.alamnaDataStore.edit { it[Keys.SURFACE_STYLE] = style.name }
  }

  companion object {
    @Volatile private var instance: SettingsRepository? = null

    fun getInstance(context: Context): SettingsRepository {
      instance?.let { return it }
      return synchronized(this) {
        instance ?: SettingsRepository(context.applicationContext).also { instance = it }
      }
    }
  }
}
