package com.example.ime

import android.content.ClipboardManager
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.R
import com.example.SettingsActivity
import com.example.data.HapticStrength
import com.example.data.SettingsRepository
import com.example.engine.SuggestionsEngine
import com.example.engine.TashkeelEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AlamnaInputMethodService :
  InputMethodService(),
  LifecycleOwner,
  ViewModelStoreOwner,
  SavedStateRegistryOwner {

  private val lifecycleRegistry = LifecycleRegistry(this)
  private val savedStateRegistryController = SavedStateRegistryController.create(this)
  override val viewModelStore = ViewModelStore()

  override val lifecycle: Lifecycle
    get() = lifecycleRegistry

  override val savedStateRegistry: SavedStateRegistry
    get() = savedStateRegistryController.savedStateRegistry

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var settingsRepository: SettingsRepository
  private val controller = ImeStateController()

  private var vibrator: Vibrator? = null
  private var audioManager: AudioManager? = null
  private var clipboardManager: ClipboardManager? = null
  private lateinit var clipboardHistoryStore: ClipboardHistoryStore
  private lateinit var ttsHelper: KeyboardTtsHelper
  private var soundPool: SoundPool? = null
  private var soundDefaultId: Int = 0
  private var soundDeleteId: Int = 0
  private var soundEnterId: Int = 0
  private var soundSpaceId: Int = 0
  private val loadedSoundIds = HashSet<Int>()

  private val clipboardListener =
    ClipboardManager.OnPrimaryClipChangedListener { refreshClipboardPreview() }

  override fun onCreate() {
    super.onCreate()
    savedStateRegistryController.performRestore(null)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

    settingsRepository = SettingsRepository.getInstance(applicationContext)
    audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
    clipboardManager = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
    clipboardHistoryStore = ClipboardHistoryStore(applicationContext)
    ttsHelper = KeyboardTtsHelper(applicationContext)
    controller.setClipboardHistory(clipboardHistoryStore.getItems())
    clipboardManager?.addPrimaryClipChangedListener(clipboardListener)

    serviceScope.launch {
      ttsHelper.isSpeaking.collect { speaking ->
        controller.setTtsSpeaking(speaking)
      }
    }
    vibrator =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        getSystemService(VIBRATOR_SERVICE) as? Vibrator
      }

    soundPool =
      SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        .build()
        .apply {
          setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
              synchronized(loadedSoundIds) { loadedSoundIds.add(sampleId) }
            }
          }
          soundDefaultId = load(applicationContext, R.raw.default_ios, 1)
          soundDeleteId = load(applicationContext, R.raw.delete_ios, 1)
          soundEnterId = load(applicationContext, R.raw.enter_ios, 1)
          soundSpaceId = load(applicationContext, R.raw.space_ios, 1)
        }

    serviceScope.launch {
      settingsRepository.settingsFlow.collect { settings ->
        controller.updateSettings(settings)
      }
    }

    serviceScope.launch(Dispatchers.IO) {
      val suggestions = SuggestionsEngine.getInstance(applicationContext)
      controller.setSuggestionsEngine(suggestions)
      val engine = TashkeelEngine.getInstance(applicationContext)
      controller.setEngine(engine)
    }

    refreshClipboardPreview()
  }

  override fun onCreateInputView(): View {
    val decorView = window?.window?.decorView
    if (decorView != null) {
      decorView.setViewTreeLifecycleOwner(this)
      decorView.setViewTreeViewModelStoreOwner(this)
      decorView.setViewTreeSavedStateRegistryOwner(this)
    }

    return ComposeView(this).apply {
      setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
      setContent {
        val uiState by controller.uiState.collectAsState()
        KeyboardView(
          uiState = uiState,
          onKeyAction = { action ->
            controller.onKeyAction(action, currentInputConnection)
          },
          onAlternateSelected = { text, isArabic ->
            controller.onAlternateSelected(text, isArabic, currentInputConnection)
          },
          onHarakatSelected = { mark ->
            controller.onHarakatSelected(mark, currentInputConnection)
          },
          onSuggestionSelected = { word ->
            controller.onSuggestionSelected(word, currentInputConnection)
          },
          onEmojiSelected = { emoji ->
            controller.onEmojiSelected(emoji, currentInputConnection)
          },
          onToggleEmojiPicker = {
            controller.onToggleEmojiPicker(currentInputConnection)
          },
          onCloseEmojiPicker = {
            controller.onCloseEmojiPicker()
          },
          onToggleClipboardPanel = {
            controller.setClipboardHistory(clipboardHistoryStore.getItems())
            controller.onToggleClipboardPanel(currentInputConnection)
          },
          onToggleQuickToolsPanel = {
            controller.onToggleQuickToolsPanel(currentInputConnection)
          },
          onDeleteClipboardItem = { text ->
            clipboardHistoryStore.remove(text)
            controller.setClipboardHistory(clipboardHistoryStore.getItems())
          },
          onTogglePinClipboardItem = { text ->
            clipboardHistoryStore.togglePin(text)
            controller.setClipboardHistory(clipboardHistoryStore.getItems())
          },
          onClearClipboardHistory = {
            clipboardHistoryStore.clearAll()
            controller.setClipboardHistory(clipboardHistoryStore.getItems())
          },
          onSelectAll = {
            controller.onPerformContextMenuAction(android.R.id.selectAll, currentInputConnection)
          },
          onCopy = {
            controller.onPerformContextMenuAction(android.R.id.copy, currentInputConnection)
          },
          onCut = {
            controller.onPerformContextMenuAction(android.R.id.cut, currentInputConnection)
          },
          onPasteAction = {
            controller.onPerformContextMenuAction(android.R.id.paste, currentInputConnection)
          },
          onPasteClipboard = { text ->
            controller.onPasteClipboard(text, currentInputConnection)
          },
          onMoveCursor = { delta ->
            controller.moveCursor(delta, currentInputConnection)
          },
          onToggleAutoTashkeel = {
            val next = !uiState.settings.autoTashkeelEnabled
            serviceScope.launch { settingsRepository.setAutoTashkeelEnabled(next) }
          },
          onToggleSpeak = {
            if (ttsHelper.isSpeaking.value) {
              ttsHelper.stop()
            } else {
              val ic = currentInputConnection
              val selected = ic?.getSelectedText(0)?.toString()?.trim()
              val textToRead =
                if (!selected.isNullOrEmpty()) {
                  selected
                } else {
                  ic?.getTextBeforeCursor(400, 0)?.toString()?.trim().orEmpty()
                }
              if (textToRead.isNotEmpty()) {
                ttsHelper.speak(textToRead)
              }
            }
          },
          onOpenSettings = {
            val intent =
              Intent(this@AlamnaInputMethodService, SettingsActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
            startActivity(intent)
          },
          onKeyFeedback = { soundType -> triggerKeyFeedback(soundType) },
        )
      }
    }
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    refreshClipboardPreview()
    controller.onStartInput(info)
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    controller.onFinishInput(currentInputConnection)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    super.onFinishInputView(finishingInput)
  }

  override fun onUpdateSelection(
    oldSelStart: Int,
    oldSelEnd: Int,
    newSelStart: Int,
    newSelEnd: Int,
    candidatesStart: Int,
    candidatesEnd: Int,
  ) {
    super.onUpdateSelection(
      oldSelStart,
      oldSelEnd,
      newSelStart,
      newSelEnd,
      candidatesStart,
      candidatesEnd,
    )
    controller.onSelectionChanged(
      oldSelStart = oldSelStart,
      oldSelEnd = oldSelEnd,
      newSelStart = newSelStart,
      newSelEnd = newSelEnd,
      candidatesStart = candidatesStart,
      candidatesEnd = candidatesEnd,
    )
  }

  override fun onEvaluateFullscreenMode(): Boolean = false

  override fun onDestroy() {
    controller.onFinishInput(currentInputConnection)
    clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
    ttsHelper.shutdown()
    soundPool?.release()
    soundPool = null
    synchronized(loadedSoundIds) { loadedSoundIds.clear() }
    serviceScope.cancel()
    viewModelStore.clear()
    lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    super.onDestroy()
  }

  private fun refreshClipboardPreview() {
    val text =
      runCatching {
        val clip = clipboardManager?.primaryClip ?: return@runCatching null
        if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(this)?.toString() else null
      }.getOrNull()
    if (!text.isNullOrBlank()) {
      clipboardHistoryStore.add(text)
      controller.setClipboardHistory(clipboardHistoryStore.getItems())
    }
    controller.setClipboardPreview(text)
  }

  private fun triggerKeyFeedback(soundType: KeySoundType = KeySoundType.DEFAULT) {
    val settings = controller.uiState.value.settings
    if (settings.hapticFeedbackEnabled) {
      val v = vibrator
      if (v != null && v.hasVibrator()) {
        val durationMs = settings.hapticStrength.durationMs
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          val effect =
            when (settings.hapticStrength) {
              HapticStrength.LIGHT -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
              HapticStrength.MEDIUM -> VibrationEffect.createOneShot(durationMs, 140)
              HapticStrength.STRONG -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            }
          v.vibrate(effect)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
          @Suppress("DEPRECATION")
          v.vibrate(durationMs)
        }
      }
    }
    if (settings.soundFeedbackEnabled) {
      val pool = soundPool
      val targetId =
        when (soundType) {
          KeySoundType.DELETE -> soundDeleteId
          KeySoundType.ENTER -> soundEnterId
          KeySoundType.SPACE -> soundSpaceId
          KeySoundType.DEFAULT -> soundDefaultId
        }
      val isLoaded =
        targetId != 0 && synchronized(loadedSoundIds) { loadedSoundIds.contains(targetId) }
      if (pool != null && isLoaded) {
        pool.play(targetId, 0.9f, 0.9f, 1, 0, 1.0f)
      } else {
        val fx =
          when (soundType) {
            KeySoundType.DELETE -> AudioManager.FX_KEYPRESS_DELETE
            KeySoundType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
            KeySoundType.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
            KeySoundType.DEFAULT -> AudioManager.FX_KEY_CLICK
          }
        audioManager?.playSoundEffect(fx, 0.5f)
      }
    }
  }
}
