package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HapticStrength
import com.example.data.KeyFontSizePreset
import com.example.data.KeyRadiusPreset
import com.example.data.KeyboardHeightPreset
import com.example.data.KeyboardSettings
import com.example.data.KeyboardSurfaceStyle
import com.example.data.SettingsRepository
import com.example.data.TashkeelMode
import com.example.engine.SuggestionsEngine
import com.example.engine.TashkeelEngine
import com.example.engine.TashkeelTextUtils
import com.example.ime.AlamnaInputMethodService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImeStatusState(
  val isEnabled: Boolean = false,
  val isDefault: Boolean = false,
)

data class SandboxBenchmarkState(
  val text: String = "",
  val enginePreview: String = "",
  val latencyMs: Float = 0f,
  val isEngineReady: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = SettingsRepository.getInstance(application)

  val settings: StateFlow<KeyboardSettings> =
    repository.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = KeyboardSettings(),
    )

  private val _imeStatus = MutableStateFlow(ImeStatusState())
  val imeStatus: StateFlow<ImeStatusState> = _imeStatus.asStateFlow()

  private val _sandbox = MutableStateFlow(SandboxBenchmarkState())
  val sandbox: StateFlow<SandboxBenchmarkState> = _sandbox.asStateFlow()

  @Volatile private var engine: TashkeelEngine? = null

  init {
    refreshImeStatus()
    viewModelScope.launch(Dispatchers.IO) {
      val loaded = TashkeelEngine.getInstance(getApplication())
      engine = loaded
      _sandbox.update { it.copy(isEngineReady = true) }
      val currentText = _sandbox.value.text
      if (currentText.isNotEmpty()) {
        runPreviewBenchmark(currentText)
      }
    }
  }

  fun refreshImeStatus() {
    val context = getApplication<Application>()
    val imm = context.getSystemService(InputMethodManager::class.java)
    val pkg = context.packageName
    val enabledList = imm?.enabledInputMethodList.orEmpty()
    val isEnabled = enabledList.any { it.packageName == pkg }

    val defaultId =
      runCatching {
          Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }
        .getOrNull()
        .orEmpty()
    val expectedFlat =
      ComponentName(context, AlamnaInputMethodService::class.java).flattenToString()
    val expectedShort =
      ComponentName(context, AlamnaInputMethodService::class.java).flattenToShortString()
    val isDefault =
      defaultId == expectedFlat || defaultId == expectedShort || defaultId.startsWith("$pkg/")

    _imeStatus.value = ImeStatusState(isEnabled = isEnabled, isDefault = isDefault)
  }

  fun updateSandboxText(newText: String) {
    _sandbox.update { it.copy(text = newText) }
    viewModelScope.launch { runPreviewBenchmark(newText) }
  }

  fun applyTashkeelToSandbox() {
    val current = _sandbox.value.text
    if (current.isBlank()) return
    val activeEngine = engine ?: return
    viewModelScope.launch {
      val (shaped, ms) =
        withContext(Dispatchers.Default) {
          val stripped = TashkeelTextUtils.stripDiacritics(current)
          val startNs = System.nanoTime()
          val out = activeEngine.tashkeelSentence(stripped)
          val elapsed = (System.nanoTime() - startNs) / 1_000_000f
          out to elapsed
        }
      _sandbox.update {
        it.copy(text = shaped, enginePreview = shaped, latencyMs = ms)
      }
    }
  }

  private suspend fun runPreviewBenchmark(rawText: String) {
    val activeEngine = engine ?: return
    if (rawText.isBlank()) {
      _sandbox.update { it.copy(enginePreview = "", latencyMs = 0f) }
      return
    }
    val (shaped, ms) =
      withContext(Dispatchers.Default) {
        val stripped = TashkeelTextUtils.stripDiacritics(rawText)
        val startNs = System.nanoTime()
        val out = activeEngine.tashkeelSentence(stripped)
        val elapsed = (System.nanoTime() - startNs) / 1_000_000f
        out to elapsed
      }
    _sandbox.update { it.copy(enginePreview = shaped, latencyMs = ms) }
  }

  fun setAutoTashkeelEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setAutoTashkeelEnabled(enabled) }
  }

  fun setTashkeelMode(mode: TashkeelMode) {
    viewModelScope.launch { repository.setTashkeelMode(mode) }
  }

  fun setShowHarakatBar(show: Boolean) {
    viewModelScope.launch { repository.setShowHarakatBar(show) }
  }

  fun setHapticFeedbackEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setHapticFeedbackEnabled(enabled) }
  }

  fun setSoundFeedbackEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setSoundFeedbackEnabled(enabled) }
  }

  fun setKeyPreviewPopupEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setKeyPreviewPopupEnabled(enabled) }
  }

  fun setShowNumberRow(show: Boolean) {
    viewModelScope.launch { repository.setShowNumberRow(show) }
  }

  fun setShowKeyBorders(show: Boolean) {
    viewModelScope.launch { repository.setShowKeyBorders(show) }
  }

  fun setKeyHeightPreset(preset: KeyboardHeightPreset) {
    viewModelScope.launch { repository.setKeyHeightPreset(preset) }
  }

  fun setKeyRadiusPreset(preset: KeyRadiusPreset) {
    viewModelScope.launch { repository.setKeyRadiusPreset(preset) }
  }

  fun setKeyFontSizePreset(preset: KeyFontSizePreset) {
    viewModelScope.launch { repository.setKeyFontSizePreset(preset) }
  }

  fun setSurfaceStyle(style: KeyboardSurfaceStyle) {
    viewModelScope.launch { repository.setSurfaceStyle(style) }
  }

  fun setShowSuggestions(show: Boolean) {
    viewModelScope.launch { repository.setShowSuggestions(show) }
  }

  fun setHapticStrength(strength: HapticStrength) {
    viewModelScope.launch { repository.setHapticStrength(strength) }
  }

  fun setSpacebarCursorControl(enabled: Boolean) {
    viewModelScope.launch { repository.setSpacebarCursorControl(enabled) }
  }

  fun setAutoCapitalizeEnglish(enabled: Boolean) {
    viewModelScope.launch { repository.setAutoCapitalizeEnglish(enabled) }
  }

  fun setDoubleSpacePeriod(enabled: Boolean) {
    viewModelScope.launch { repository.setDoubleSpacePeriod(enabled) }
  }

  fun clearUserDictionary() {
    viewModelScope.launch(Dispatchers.IO) {
      SuggestionsEngine.getInstance(getApplication()).clearUserDictionary()
    }
  }

  fun resetSettingsToDefaults() {
    val defaults = KeyboardSettings()
    viewModelScope.launch {
      repository.setAutoTashkeelEnabled(defaults.autoTashkeelEnabled)
      repository.setTashkeelMode(defaults.tashkeelMode)
      repository.setShowSuggestions(defaults.showSuggestions)
      repository.setShowHarakatBar(defaults.showHarakatBar)
      repository.setHapticFeedbackEnabled(defaults.hapticFeedbackEnabled)
      repository.setHapticStrength(defaults.hapticStrength)
      repository.setSoundFeedbackEnabled(defaults.soundFeedbackEnabled)
      repository.setKeyPreviewPopupEnabled(defaults.keyPreviewPopupEnabled)
      repository.setSpacebarCursorControl(defaults.spacebarCursorControl)
      repository.setAutoCapitalizeEnglish(defaults.autoCapitalizeEnglish)
      repository.setDoubleSpacePeriod(defaults.doubleSpacePeriod)
      repository.setShowNumberRow(defaults.showNumberRow)
      repository.setShowKeyBorders(defaults.showKeyBorders)
      repository.setKeyHeightPreset(defaults.keyHeightPreset)
      repository.setKeyRadiusPreset(defaults.keyRadiusPreset)
      repository.setKeyFontSizePreset(defaults.keyFontSizePreset)
      repository.setSurfaceStyle(defaults.surfaceStyle)
    }
  }
}
