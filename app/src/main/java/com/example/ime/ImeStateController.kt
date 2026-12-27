package com.example.ime

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.example.data.KeyboardSettings
import com.example.data.TashkeelMode
import com.example.engine.SuggestionsEngine
import com.example.engine.TashkeelEngine
import com.example.engine.TashkeelTextUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ImeUiState(
  val layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.ARABIC,
  val isEnglishUpper: Boolean = false,
  val isEnglishCapsLock: Boolean = false,
  val lastLanguageWasArabic: Boolean = true,
  val settings: KeyboardSettings = KeyboardSettings(),
  val lastShapingLatencyMs: Float = 0f,
  val enterLabel: String = "↵",
  val isEngineReady: Boolean = false,
  val suggestions: List<String> = emptyList(),
  val clipboardPreview: String? = null,
  val clipboardHistory: List<ClipboardItem> = emptyList(),
  val isTtsSpeaking: Boolean = false,
)

class ImeStateController {

  private val _uiState = MutableStateFlow(ImeUiState())
  val uiState: StateFlow<ImeUiState> = _uiState.asStateFlow()

  @Volatile private var tashkeelEngine: TashkeelEngine? = null
  @Volatile private var suggestionsEngine: SuggestionsEngine? = null

  private var rawComposingWord: String = ""
  private var displayedComposingText: String = ""
  private var englishComposingWord: String = ""
  private var lastCommittedWord: String = ""
  private var lastSpaceTapMs: Long = 0L
  private var manuallyVocalizedWord: Boolean = false
  private var imeActionId: Int = EditorInfo.IME_ACTION_NONE

  fun setEngine(engine: TashkeelEngine) {
    tashkeelEngine = engine
    _uiState.update { it.copy(isEngineReady = true) }
  }

  fun setSuggestionsEngine(engine: SuggestionsEngine) {
    suggestionsEngine = engine
    refreshSuggestions()
  }

  fun setClipboardPreview(text: String?) {
    val clean = text?.trim()?.take(48)?.takeIf { it.isNotEmpty() }
    _uiState.update { it.copy(clipboardPreview = clean) }
  }

  fun setClipboardHistory(items: List<ClipboardItem>) {
    _uiState.update { it.copy(clipboardHistory = items) }
  }

  fun setTtsSpeaking(speaking: Boolean) {
    _uiState.update { it.copy(isTtsSpeaking = speaking) }
  }

  fun updateSettings(settings: KeyboardSettings) {
    _uiState.update { it.copy(settings = settings) }
    refreshSuggestions()
  }

  fun onStartInput(editorInfo: EditorInfo?) {
    rawComposingWord = ""
    displayedComposingText = ""
    englishComposingWord = ""
    lastCommittedWord = ""
    manuallyVocalizedWord = false
    val options = editorInfo?.imeOptions ?: 0
    val action = options and EditorInfo.IME_MASK_ACTION
    val noEnterAction = (options and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
    imeActionId = if (noEnterAction) EditorInfo.IME_ACTION_NONE else action
    val enterLabel =
      when (imeActionId) {
        EditorInfo.IME_ACTION_SEARCH -> "🔍"
        EditorInfo.IME_ACTION_SEND -> "إرسال"
        EditorInfo.IME_ACTION_GO -> "انتقال"
        EditorInfo.IME_ACTION_DONE -> "تم"
        EditorInfo.IME_ACTION_NEXT -> "التالي"
        else -> "↵"
      }
    _uiState.update { state ->
      val autoCap =
        state.settings.autoCapitalizeEnglish && state.layoutMode == KeyboardLayoutMode.ENGLISH
      state.copy(
        enterLabel = enterLabel,
        isEnglishUpper = if (autoCap) true else state.isEnglishUpper,
      )
    }
    refreshSuggestions()
  }

  fun onFinishInput(ic: InputConnection?) {
    commitActiveComposing(ic)
    resetComposingBuffer()
  }

  fun onSelectionChanged(
    oldSelStart: Int,
    oldSelEnd: Int,
    newSelStart: Int,
    newSelEnd: Int,
    candidatesStart: Int,
    candidatesEnd: Int,
  ) {
    if (candidatesStart == -1 && candidatesEnd == -1 && rawComposingWord.isNotEmpty()) {
      resetComposingBuffer()
      refreshSuggestions()
    } else if (
      rawComposingWord.isNotEmpty() &&
        (newSelStart != newSelEnd || newSelStart < candidatesStart || newSelStart > candidatesEnd)
    ) {
      resetComposingBuffer()
      refreshSuggestions()
    }
  }

  fun onKeyAction(action: KeyAction, ic: InputConnection?) {
    when (action) {
      is KeyAction.Text -> handleTextInput(action.value, action.isArabicWordPart, ic)
      KeyAction.Backspace -> handleBackspace(ic)
      KeyAction.Space -> handleSpace(ic)
      KeyAction.Enter -> handleEnter(ic)
      KeyAction.Shift -> handleShift()
      KeyAction.SwitchLanguage -> handleSwitchLanguage(ic)
      is KeyAction.SwitchLayout -> {
        commitActiveComposing(ic)
        _uiState.update { it.copy(layoutMode = action.target) }
        refreshSuggestions()
      }
    }
  }

  fun onToggleEmojiPicker(ic: InputConnection?) {
    commitActiveComposing(ic)
    _uiState.update { state ->
      if (state.layoutMode == KeyboardLayoutMode.EMOJI) {
        val backMode =
          if (state.lastLanguageWasArabic) KeyboardLayoutMode.ARABIC
          else KeyboardLayoutMode.ENGLISH
        state.copy(layoutMode = backMode)
      } else {
        state.copy(layoutMode = KeyboardLayoutMode.EMOJI)
      }
    }
  }

  fun onCloseEmojiPicker() {
    _uiState.update { state ->
      val backMode =
        if (state.lastLanguageWasArabic) KeyboardLayoutMode.ARABIC
        else KeyboardLayoutMode.ENGLISH
      state.copy(layoutMode = backMode)
    }
  }

  fun onToggleClipboardPanel(ic: InputConnection?) {
    commitActiveComposing(ic)
    _uiState.update { state ->
      if (state.layoutMode == KeyboardLayoutMode.CLIPBOARD) {
        val backMode =
          if (state.lastLanguageWasArabic) KeyboardLayoutMode.ARABIC
          else KeyboardLayoutMode.ENGLISH
        state.copy(layoutMode = backMode)
      } else {
        state.copy(layoutMode = KeyboardLayoutMode.CLIPBOARD)
      }
    }
  }

  fun onToggleQuickToolsPanel(ic: InputConnection?) {
    commitActiveComposing(ic)
    _uiState.update { state ->
      if (state.layoutMode == KeyboardLayoutMode.QUICK_TOOLS) {
        val backMode =
          if (state.lastLanguageWasArabic) KeyboardLayoutMode.ARABIC
          else KeyboardLayoutMode.ENGLISH
        state.copy(layoutMode = backMode)
      } else {
        state.copy(layoutMode = KeyboardLayoutMode.QUICK_TOOLS)
      }
    }
  }

  fun onPerformContextMenuAction(actionId: Int, ic: InputConnection?) {
    commitActiveComposing(ic)
    ic?.performContextMenuAction(actionId)
  }

  fun onEmojiSelected(emoji: String, ic: InputConnection?) {
    if (ic == null) return
    commitActiveComposing(ic)
    ic.commitText(emoji, 1)
  }

  fun onPasteClipboard(text: String, ic: InputConnection?) {
    if (ic == null || text.isEmpty()) return
    commitActiveComposing(ic)
    ic.commitText(text, 1)
  }

  fun moveCursor(deltaChars: Int, ic: InputConnection?) {
    if (ic == null || deltaChars == 0) return
    commitActiveComposing(ic)
    val keyCode = if (deltaChars < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
    val steps = kotlin.math.abs(deltaChars)
    repeat(steps) {
      ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
      ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
  }

  fun onSuggestionSelected(word: String, ic: InputConnection?) {
    if (ic == null || word.isEmpty()) return
    val state = _uiState.value
    val isArabic = state.lastLanguageWasArabic && state.layoutMode != KeyboardLayoutMode.ENGLISH
    val engine = tashkeelEngine

    ic.beginBatchEdit()
    try {
      val finalWord =
        if (isArabic && state.settings.autoTashkeelEnabled && engine != null) {
          val contextWords = readContextBeforeComposing(ic)
          engine.tashkeelWordWithContext(contextWords, word)
        } else {
          word
        }

      if (rawComposingWord.isNotEmpty()) {
        ic.setComposingText(finalWord, 1)
        ic.finishComposingText()
        ic.commitText(" ", 1)
      } else if (englishComposingWord.isNotEmpty()) {
        ic.deleteSurroundingText(englishComposingWord.length, 0)
        ic.commitText("$finalWord ", 1)
      } else {
        ic.commitText("$finalWord ", 1)
      }

      suggestionsEngine?.recordWord(word)
      lastCommittedWord = word
      resetComposingBuffer()
      manuallyVocalizedWord = false
    } finally {
      ic.endBatchEdit()
    }
    refreshSuggestions()
  }

  fun onAlternateSelected(text: String, isArabicWordPart: Boolean, ic: InputConnection?) {
    handleTextInput(text, isArabicWordPart, ic)
  }

  fun onHarakatSelected(mark: String, ic: InputConnection?) {
    if (ic == null || mark.isEmpty()) return
    val newMarkChar = mark[0]
    ic.beginBatchEdit()
    try {
      if (rawComposingWord.isNotEmpty() && displayedComposingText.isNotEmpty()) {
        val lastChar = displayedComposingText.last()
        val updated =
          if (
            TashkeelTextUtils.isArabicDiacritic(lastChar) &&
              lastChar != '\u0651' &&
              newMarkChar != '\u0651'
          ) {
            // Replace only the last vowel mark instead of wiping the word
            displayedComposingText.dropLast(1) + mark
          } else {
            displayedComposingText + mark
          }
        displayedComposingText = updated
        ic.setComposingText(updated, 1)
        ic.finishComposingText()
        resetComposingBuffer()
      } else {
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val lastChar = before.lastOrNull()
        if (
          lastChar != null &&
            TashkeelTextUtils.isArabicDiacritic(lastChar) &&
            lastChar != '\u0651' &&
            newMarkChar != '\u0651'
        ) {
          // Replace just the single trailing diacritic in-place
          ic.deleteSurroundingText(1, 0)
        }
        ic.commitText(mark, 1)
      }
      manuallyVocalizedWord = true
    } finally {
      ic.endBatchEdit()
    }
  }

  private fun handleTextInput(text: String, isArabicWordPart: Boolean, ic: InputConnection?) {
    if (ic == null) return
    val state = _uiState.value
    val settings = state.settings
    lastSpaceTapMs = 0L

    if (isArabicWordPart && settings.autoTashkeelEnabled && !manuallyVocalizedWord) {
      englishComposingWord = ""
      if (settings.tashkeelMode == TashkeelMode.INSTANT_PER_CHAR) {
        applyInstantTashkeelForInput(text, ic)
      } else {
        ic.beginBatchEdit()
        try {
          absorbTrailingArabicWordIfNeeded(ic)
          rawComposingWord += text
          displayedComposingText = rawComposingWord
          ic.setComposingText(displayedComposingText, 1)
        } finally {
          ic.endBatchEdit()
        }
      }
    } else if (!isArabicWordPart && isWordTerminatingPunctuation(text)) {
      handleDelimiter(text, ic)
      if (
        settings.autoCapitalizeEnglish &&
          state.layoutMode == KeyboardLayoutMode.ENGLISH &&
          text in listOf(".", "!", "?")
      ) {
        _uiState.update { it.copy(isEnglishUpper = true) }
      }
    } else {
      commitActiveComposing(ic)
      ic.commitText(text, 1)
      if (isArabicWordPart) {
        rawComposingWord += text
        displayedComposingText = rawComposingWord
      } else if (text.length == 1 && text[0].isLetter()) {
        englishComposingWord += text
      } else {
        englishComposingWord = ""
      }
      if (!isArabicWordPart) {
        manuallyVocalizedWord = false
      }
    }

    if (state.layoutMode == KeyboardLayoutMode.ENGLISH && state.isEnglishUpper && !state.isEnglishCapsLock) {
      _uiState.update { it.copy(isEnglishUpper = false) }
    } else if (state.layoutMode == KeyboardLayoutMode.ARABIC_ALT) {
      _uiState.update { it.copy(layoutMode = KeyboardLayoutMode.ARABIC) }
    }
    refreshSuggestions()
  }

  private fun handleSpace(ic: InputConnection?) {
    if (ic == null) return
    val settings = _uiState.value.settings
    val now = System.currentTimeMillis()
    val hasActiveWord = rawComposingWord.isNotEmpty() || englishComposingWord.isNotEmpty()
    if (
      settings.doubleSpacePeriod &&
        !hasActiveWord &&
        now - lastSpaceTapMs in 80L..420L
    ) {
      val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
      if (before.endsWith(" ") && !before.endsWith(". ") && !before.endsWith("، ")) {
        ic.deleteSurroundingText(1, 0)
        ic.commitText(". ", 1)
        lastSpaceTapMs = 0L
        if (settings.autoCapitalizeEnglish && _uiState.value.layoutMode == KeyboardLayoutMode.ENGLISH) {
          _uiState.update { it.copy(isEnglishUpper = true) }
        }
        refreshSuggestions()
        return
      }
    }
    lastSpaceTapMs = now
    handleDelimiter(" ", ic)
  }

  private fun applyInstantTashkeelForInput(addedText: String, ic: InputConnection) {
    val engine = tashkeelEngine
    if (engine == null) {
      ic.commitText(addedText, 1)
      return
    }

    ic.beginBatchEdit()
    try {
      absorbTrailingArabicWordIfNeeded(ic)
      rawComposingWord += addedText
      val contextWords = readContextBeforeComposing(ic)
      val startNs = System.nanoTime()
      val shaped = engine.tashkeelWordWithContext(contextWords, rawComposingWord)
      val elapsedMs = (System.nanoTime() - startNs) / 1_000_000f
      displayedComposingText = shaped
      ic.setComposingText(shaped, 1)
      _uiState.update { it.copy(lastShapingLatencyMs = elapsedMs) }
    } finally {
      ic.endBatchEdit()
    }
  }

  private fun handleDelimiter(delimiter: String, ic: InputConnection?) {
    if (ic == null) return
    val settings = _uiState.value.settings
    val engine = tashkeelEngine
    val finishedWord =
      when {
        rawComposingWord.isNotEmpty() -> rawComposingWord
        englishComposingWord.isNotEmpty() -> englishComposingWord
        else -> ""
      }

    ic.beginBatchEdit()
    try {
      if (
        settings.autoTashkeelEnabled &&
          settings.tashkeelMode == TashkeelMode.ON_SPACE_COMPLETION &&
          !manuallyVocalizedWord &&
          engine != null
      ) {
        absorbTrailingArabicWordIfNeeded(ic)
        if (rawComposingWord.isNotEmpty()) {
          val contextWords = readContextBeforeComposing(ic)
          val startNs = System.nanoTime()
          val shaped = engine.tashkeelWordWithContext(contextWords, rawComposingWord)
          val elapsedMs = (System.nanoTime() - startNs) / 1_000_000f
          ic.setComposingText(shaped, 1)
          ic.finishComposingText()
          _uiState.update { it.copy(lastShapingLatencyMs = elapsedMs) }
        }
      } else if (rawComposingWord.isNotEmpty()) {
        ic.finishComposingText()
      }

      if (finishedWord.isNotEmpty()) {
        suggestionsEngine?.recordWord(finishedWord)
        lastCommittedWord = finishedWord
      }
      resetComposingBuffer()
      manuallyVocalizedWord = false
      ic.commitText(delimiter, 1)
    } finally {
      ic.endBatchEdit()
    }
    refreshSuggestions()
  }

  private fun handleEnter(ic: InputConnection?) {
    if (ic == null) return
    val settings = _uiState.value.settings
    val engine = tashkeelEngine

    ic.beginBatchEdit()
    try {
      if (
        settings.autoTashkeelEnabled &&
          settings.tashkeelMode == TashkeelMode.ON_SPACE_COMPLETION &&
          !manuallyVocalizedWord &&
          engine != null
      ) {
        absorbTrailingArabicWordIfNeeded(ic)
        if (rawComposingWord.isNotEmpty()) {
          val contextWords = readContextBeforeComposing(ic)
          val shaped = engine.tashkeelWordWithContext(contextWords, rawComposingWord)
          ic.setComposingText(shaped, 1)
        }
      }
      if (rawComposingWord.isNotEmpty()) {
        suggestionsEngine?.recordWord(rawComposingWord)
        ic.finishComposingText()
      } else if (englishComposingWord.isNotEmpty()) {
        suggestionsEngine?.recordWord(englishComposingWord)
      }
      resetComposingBuffer()
      manuallyVocalizedWord = false
    } finally {
      ic.endBatchEdit()
    }

    if (imeActionId != EditorInfo.IME_ACTION_NONE && imeActionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
      ic.performEditorAction(imeActionId)
    } else {
      ic.commitText("\n", 1)
    }
    refreshSuggestions()
  }

  private fun handleBackspace(ic: InputConnection?) {
    if (ic == null) return
    lastSpaceTapMs = 0L
    val selected = ic.getSelectedText(0)
    if (!selected.isNullOrEmpty()) {
      ic.commitText("", 1)
      resetComposingBuffer()
      refreshSuggestions()
      return
    }

    val settings = _uiState.value.settings
    val engine = tashkeelEngine

    if (rawComposingWord.isNotEmpty()) {
      ic.beginBatchEdit()
      try {
        // If the word ends with a diacritic (haraka), delete ONLY that single haraka
        // so the user can edit or remove diacritics without deleting the whole word.
        if (
          displayedComposingText.isNotEmpty() &&
            TashkeelTextUtils.isArabicDiacritic(displayedComposingText.last())
        ) {
          displayedComposingText = displayedComposingText.dropLast(1)
          manuallyVocalizedWord = true
          ic.setComposingText(displayedComposingText, 1)
          if (displayedComposingText.isEmpty()) {
            ic.finishComposingText()
            resetComposingBuffer()
          }
          return
        }

        // Otherwise delete just the last base letter (preserve manual edits if any).
        rawComposingWord = rawComposingWord.dropLast(1)
        if (displayedComposingText.isNotEmpty()) {
          displayedComposingText = displayedComposingText.dropLast(1)
        }
        if (rawComposingWord.isEmpty() || displayedComposingText.isEmpty()) {
          ic.setComposingText("", 1)
          ic.finishComposingText()
          resetComposingBuffer()
        } else if (
          settings.autoTashkeelEnabled &&
            settings.tashkeelMode == TashkeelMode.INSTANT_PER_CHAR &&
            !manuallyVocalizedWord &&
            engine != null
        ) {
          val contextWords = readContextBeforeComposing(ic)
          val startNs = System.nanoTime()
          val shaped = engine.tashkeelWordWithContext(contextWords, rawComposingWord)
          val elapsedMs = (System.nanoTime() - startNs) / 1_000_000f
          displayedComposingText = shaped
          ic.setComposingText(shaped, 1)
          _uiState.update { it.copy(lastShapingLatencyMs = elapsedMs) }
        } else {
          ic.setComposingText(displayedComposingText, 1)
        }
      } finally {
        ic.endBatchEdit()
      }
      refreshSuggestions()
      return
    }

    if (englishComposingWord.isNotEmpty()) {
      englishComposingWord = englishComposingWord.dropLast(1)
    }

    val before = ic.getTextBeforeCursor(4, 0) ?: ""
    if (before.isEmpty()) {
      manuallyVocalizedWord = false
      refreshSuggestions()
      return
    }
    val lastCodePoint = Character.codePointBefore(before, before.length)
    val charCount = Character.charCount(lastCodePoint)
    ic.deleteSurroundingText(charCount, 0)
    val remaining = before.subSequence(0, before.length - charCount)
    if (remaining.isEmpty() || !TashkeelTextUtils.isArabicLetterOrDiacritic(remaining.last())) {
      manuallyVocalizedWord = false
    }
    refreshSuggestions()
  }

  private fun handleShift() {
    _uiState.update { state ->
      when (state.layoutMode) {
        KeyboardLayoutMode.ARABIC -> state.copy(layoutMode = KeyboardLayoutMode.ARABIC_ALT)
        KeyboardLayoutMode.ARABIC_ALT -> state.copy(layoutMode = KeyboardLayoutMode.ARABIC)
        KeyboardLayoutMode.ENGLISH -> {
          when {
            !state.isEnglishUpper -> state.copy(isEnglishUpper = true, isEnglishCapsLock = false)
            !state.isEnglishCapsLock -> state.copy(isEnglishUpper = true, isEnglishCapsLock = true)
            else -> state.copy(isEnglishUpper = false, isEnglishCapsLock = false)
          }
        }
        else -> state
      }
    }
  }

  private fun handleSwitchLanguage(ic: InputConnection?) {
    commitActiveComposing(ic)
    resetComposingBuffer()
    lastCommittedWord = ""
    _uiState.update { state ->
      val goToEnglish =
        state.layoutMode == KeyboardLayoutMode.ARABIC ||
          state.layoutMode == KeyboardLayoutMode.ARABIC_ALT ||
          (state.layoutMode in
            listOf(
              KeyboardLayoutMode.SYMBOLS_1,
              KeyboardLayoutMode.SYMBOLS_2,
              KeyboardLayoutMode.EMOJI,
              KeyboardLayoutMode.CLIPBOARD,
              KeyboardLayoutMode.QUICK_TOOLS,
            ) && state.lastLanguageWasArabic)
      if (goToEnglish) {
        state.copy(
          layoutMode = KeyboardLayoutMode.ENGLISH,
          lastLanguageWasArabic = false,
        )
      } else {
        state.copy(
          layoutMode = KeyboardLayoutMode.ARABIC,
          lastLanguageWasArabic = true,
        )
      }
    }
    refreshSuggestions()
  }

  private fun refreshSuggestions() {
    val state = _uiState.value
    if (!state.settings.showSuggestions) {
      if (state.suggestions.isNotEmpty()) {
        _uiState.update { it.copy(suggestions = emptyList()) }
      }
      return
    }
    val engine = suggestionsEngine ?: return
    val isArabic = state.lastLanguageWasArabic && state.layoutMode != KeyboardLayoutMode.ENGLISH
    val prefix = if (isArabic) rawComposingWord else englishComposingWord
    val next = engine.suggest(prefix, lastCommittedWord, isArabic = isArabic, maxResults = 4)
    _uiState.update { it.copy(suggestions = next) }
  }

  private fun absorbTrailingArabicWordIfNeeded(ic: InputConnection) {
    if (rawComposingWord.isNotEmpty()) return
    val before = ic.getTextBeforeCursor(64, 0) ?: return
    val (_, trailingWord) = TashkeelTextUtils.splitTrailingWord(before)
    if (trailingWord.isNotEmpty()) {
      ic.deleteSurroundingText(trailingWord.length, 0)
      rawComposingWord = TashkeelTextUtils.stripDiacritics(trailingWord)
      displayedComposingText = trailingWord
    }
  }

  private fun readContextBeforeComposing(ic: InputConnection): String {
    val requestLen = 180 + displayedComposingText.length
    val before = ic.getTextBeforeCursor(requestLen, 0) ?: return ""
    val endIdx = (before.length - displayedComposingText.length).coerceAtLeast(0)
    val prefix = before.subSequence(0, endIdx)
    return TashkeelTextUtils.extractContextWords(prefix, maxWords = 3)
  }

  private fun commitActiveComposing(ic: InputConnection?) {
    if (rawComposingWord.isNotEmpty()) {
      ic?.finishComposingText()
    }
    resetComposingBuffer()
  }

  private fun resetComposingBuffer() {
    rawComposingWord = ""
    displayedComposingText = ""
    englishComposingWord = ""
  }

  private fun isWordTerminatingPunctuation(text: String): Boolean {
    if (text.length != 1) return false
    return text[0] in charArrayOf(' ', '.', '،', ',', '؛', ';', '؟', '?', '!', ':', '-', ')', '(', '"', '\'')
  }
}
