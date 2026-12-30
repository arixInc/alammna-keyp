package com.example.ime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KeyboardSettings
import com.example.data.KeyboardSurfaceStyle
import com.example.ui.theme.AlamnaKeypTheme
import com.example.ui.theme.AlammnaPlusFontFamily
import com.example.ui.theme.BackgroundMain
import com.example.ui.theme.BorderDivider
import com.example.ui.theme.KeyModifierBackground
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceCard
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class KeySoundType {
  DEFAULT,
  DELETE,
  ENTER,
  SPACE,
}

private fun soundTypeFor(action: KeyAction): KeySoundType =
  when (action) {
    KeyAction.Backspace -> KeySoundType.DELETE
    KeyAction.Enter -> KeySoundType.ENTER
    KeyAction.Space -> KeySoundType.SPACE
    else -> KeySoundType.DEFAULT
  }

// Plain non-state holder to avoid triggering 40+ recompositions on every layout switch.
private class KeyBoundsHolder {
  var offset: IntOffset = IntOffset.Zero
  var size: IntSize = IntSize.Zero
}

private data class KeyPopupState(
  val key: KeySpec,
  val rootOffset: IntOffset,
  val size: IntSize,
  val showAlternates: Boolean,
)

private data class KeyboardPalette(
  val containerBg: Color,
  val keyBg: Color,
  val modifierKeyBg: Color,
  val border: Color,
)

private fun resolveKeyboardPalette(style: KeyboardSurfaceStyle): KeyboardPalette =
  when (style) {
    KeyboardSurfaceStyle.CLASSIC_GOLD ->
      KeyboardPalette(
        containerBg = BackgroundMain,
        keyBg = SurfaceCard,
        modifierKeyBg = KeyModifierBackground,
        border = BorderDivider,
      )
    KeyboardSurfaceStyle.PURE_AMOLED ->
      KeyboardPalette(
        containerBg = PureBlack,
        keyBg = Color(0xFF141414),
        modifierKeyBg = Color(0xFF0B0B0B),
        border = Color(0xFF262626),
      )
    KeyboardSurfaceStyle.WARM_DARK ->
      KeyboardPalette(
        containerBg = Color(0xFF0B0907),
        keyBg = Color(0xFF1F1A15),
        modifierKeyBg = Color(0xFF16120E),
        border = Color(0xFF3A3126),
      )
  }

@Composable
fun KeyboardPreviewCard(settings: KeyboardSettings) {
  val previewState =
    remember(settings) {
      ImeUiState(
        layoutMode = KeyboardLayoutMode.ARABIC,
        language = KeyboardLanguage.ARABIC,
        settings = settings,
        suggestions = listOf("السلام", "عليكم", "ورحمة", "الله"),
      )
    }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = PureBlack,
    border = BorderStroke(1.dp, BorderDivider),
    modifier = Modifier.fillMaxWidth(),
  ) {
    KeyboardView(
      uiState = previewState,
      onKeyAction = {},
      onAlternateSelected = { _, _ -> },
      onHarakatSelected = {},
      onSuggestionSelected = {},
      onEmojiSelected = {},
      onToggleEmojiPicker = {},
      onCloseEmojiPicker = {},
      onToggleClipboardPanel = {},
      onToggleQuickToolsPanel = {},
      onDeleteClipboardItem = {},
      onTogglePinClipboardItem = {},
      onClearClipboardHistory = {},
      onSelectAll = {},
      onCopy = {},
      onCut = {},
      onPasteAction = {},
      onPasteClipboard = {},
      onMoveCursor = {},
      onToggleAutoTashkeel = {},
      onToggleSpeak = {},
      onOpenSettings = {},
      onKeyFeedback = {},
      applyNavigationBarPadding = false,
    )
  }
}

@Composable
fun KeyboardView(
  uiState: ImeUiState,
  onKeyAction: (KeyAction) -> Unit,
  onAlternateSelected: (String, Boolean) -> Unit,
  onHarakatSelected: (String) -> Unit,
  onSuggestionSelected: (String) -> Unit,
  onEmojiSelected: (String) -> Unit,
  onToggleEmojiPicker: () -> Unit,
  onCloseEmojiPicker: () -> Unit,
  onToggleClipboardPanel: () -> Unit = {},
  onToggleQuickToolsPanel: () -> Unit = {},
  onDeleteClipboardItem: (String) -> Unit = {},
  onTogglePinClipboardItem: (String) -> Unit = {},
  onClearClipboardHistory: () -> Unit = {},
  onSelectAll: () -> Unit = {},
  onCopy: () -> Unit = {},
  onCut: () -> Unit = {},
  onPasteAction: () -> Unit = {},
  onPasteClipboard: (String) -> Unit,
  onMoveCursor: (Int) -> Unit,
  onToggleAutoTashkeel: () -> Unit,
  onToggleSpeak: () -> Unit = {},
  onOpenSettings: () -> Unit,
  onKeyFeedback: (KeySoundType) -> Unit,
  applyNavigationBarPadding: Boolean = true,
) {
  AlamnaKeypTheme {
    val palette = resolveKeyboardPalette(uiState.settings.surfaceStyle)
    var popupState by remember { mutableStateOf<KeyPopupState?>(null) }
    val rootOriginHolder = remember { KeyBoundsHolder() }
    val density = LocalDensity.current

    // Physical grid uses LTR column ordering so key positions match standard hardware layout
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(palette.containerBg)
            .then(if (applyNavigationBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .onGloballyPositioned { coords ->
              val p = coords.positionInRoot()
              rootOriginHolder.offset = IntOffset(p.x.roundToInt(), p.y.roundToInt())
            }
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(top = 5.dp, bottom = 7.dp, start = 3.dp, end = 3.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          KeyboardTopToolbar(
            uiState = uiState,
            onToggleAutoTashkeel = {
              onKeyFeedback(KeySoundType.DEFAULT)
              onToggleAutoTashkeel()
            },
            onToggleEmoji = {
              onKeyFeedback(KeySoundType.DEFAULT)
              popupState = null
              onToggleEmojiPicker()
            },
            onToggleClipboard = {
              onKeyFeedback(KeySoundType.DEFAULT)
              popupState = null
              onToggleClipboardPanel()
            },
            onToggleQuickTools = {
              onKeyFeedback(KeySoundType.DEFAULT)
              popupState = null
              onToggleQuickToolsPanel()
            },
            onToggleSpeak = {
              onKeyFeedback(KeySoundType.DEFAULT)
              onToggleSpeak()
            },
            onPasteClipboard = { clip ->
              onKeyFeedback(KeySoundType.DEFAULT)
              onPasteClipboard(clip)
            },
            onSwitchLanguage = {
              onKeyFeedback(KeySoundType.DEFAULT)
              popupState = null
              onKeyAction(KeyAction.SwitchLanguage)
            },
            onOpenSettings = {
              onKeyFeedback(KeySoundType.DEFAULT)
              onOpenSettings()
            },
          )

          when (uiState.layoutMode) {
            KeyboardLayoutMode.EMOJI -> {
              EmojiPickerPanel(
                containerBg = palette.containerBg,
                keyBg = palette.keyBg,
                borderColor = palette.border,
                isArabicReturn = uiState.language == KeyboardLanguage.ARABIC,
                onEmojiSelected = { emoji ->
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onEmojiSelected(emoji)
                },
                onBackspace = {
                  onKeyFeedback(KeySoundType.DELETE)
                  onKeyAction(KeyAction.Backspace)
                },
                onClose = {
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onCloseEmojiPicker()
                },
              )
            }
            KeyboardLayoutMode.CLIPBOARD -> {
              ClipboardHistoryPanel(
                items = uiState.clipboardHistory,
                containerBg = palette.containerBg,
                keyBg = palette.keyBg,
                borderColor = palette.border,
                onSelect = { text ->
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onPasteClipboard(text)
                  onCloseEmojiPicker()
                },
                onDelete = { text ->
                  onKeyFeedback(KeySoundType.DELETE)
                  onDeleteClipboardItem(text)
                },
                onTogglePin = { text ->
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onTogglePinClipboardItem(text)
                },
                onClearAll = {
                  onKeyFeedback(KeySoundType.DELETE)
                  onClearClipboardHistory()
                },
                onClose = {
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onCloseEmojiPicker()
                },
              )
            }
            KeyboardLayoutMode.QUICK_TOOLS -> {
              QuickToolsPanel(
                containerBg = palette.containerBg,
                keyBg = palette.keyBg,
                borderColor = palette.border,
                onMoveCursor = onMoveCursor,
                onSelectAll = {
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onSelectAll()
                },
                onCopy = {
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onCopy()
                },
                onCut = {
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onCut()
                },
                onPaste = {
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onPasteAction()
                },
                onClose = {
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onCloseEmojiPicker()
                },
              )
            }
            else -> {
            // Smart Word Suggestions Strip
            if (uiState.settings.showSuggestions && uiState.suggestions.isNotEmpty()) {
              SuggestionsStrip(
                suggestions = uiState.suggestions,
                onSuggestionClick = { word ->
                  onKeyFeedback(KeySoundType.SPACE)
                  onSuggestionSelected(word)
                },
              )
            }

            AnimatedVisibility(
              visible =
                uiState.settings.showHarakatBar &&
                  (uiState.layoutMode == KeyboardLayoutMode.ARABIC ||
                    uiState.layoutMode == KeyboardLayoutMode.ARABIC_ALT),
            ) {
              ManualHarakatBar(
                onHarakatClick = { mark ->
                  onKeyFeedback(KeySoundType.DEFAULT)
                  onHarakatSelected(mark)
                },
              )
            }

            val rows =
              remember(
                uiState.layoutMode,
                uiState.isLatinUpper,
                uiState.language,
                uiState.settings.showNumberRow,
              ) {
                KeyboardLayouts.rowsFor(
                  mode = uiState.layoutMode,
                  isLatinUpper = uiState.isLatinUpper,
                  language = uiState.language,
                  showNumberRow = uiState.settings.showNumberRow,
                )
              }

            val rowKeyHeight = uiState.settings.keyHeightPreset.heightDp.dp
            val keyRadiusDp = uiState.settings.keyRadiusPreset.radiusDp.dp
            val keyFontSizeSp = uiState.settings.keyFontSizePreset.sizeSp.sp
            val showBorders = uiState.settings.showKeyBorders
            val hasNumberRow =
              uiState.settings.showNumberRow &&
                (uiState.layoutMode == KeyboardLayoutMode.ARABIC ||
                  uiState.layoutMode == KeyboardLayoutMode.ARABIC_ALT ||
                  uiState.layoutMode == KeyboardLayoutMode.ENGLISH ||
                  uiState.layoutMode == KeyboardLayoutMode.TURKISH)
            val englishMiddleRowIndex = if (hasNumberRow) 2 else 1
            val cursorStepPx = with(density) { 18.dp.toPx() }

            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              rows.forEachIndexed { rowIndex, rowKeys ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (
                    rowIndex == englishMiddleRowIndex &&
                      uiState.layoutMode == KeyboardLayoutMode.ENGLISH
                  ) {
                    Spacer(modifier = Modifier.weight(0.45f))
                  }
                  rowKeys.forEach { key ->
                    KeyboardKeyButton(
                      key = key,
                      isShiftActive =
                        (key.action == KeyAction.Shift) &&
                          ((uiState.layoutMode == KeyboardLayoutMode.ARABIC_ALT) ||
                            ((uiState.layoutMode == KeyboardLayoutMode.ENGLISH ||
                              uiState.layoutMode == KeyboardLayoutMode.TURKISH) &&
                              uiState.isLatinUpper)),
                      isCapsLocked =
                        key.action == KeyAction.Shift &&
                          (uiState.layoutMode == KeyboardLayoutMode.ENGLISH ||
                            uiState.layoutMode == KeyboardLayoutMode.TURKISH) &&
                          uiState.isLatinCapsLock,
                      enterLabel = uiState.enterLabel,
                      palette = palette,
                      cornerRadius = keyRadiusDp,
                      keyFontSize = keyFontSizeSp,
                      showBorders = showBorders,
                      spacebarCursorControl = uiState.settings.spacebarCursorControl,
                      cursorStepPx = cursorStepPx,
                      modifier =
                        Modifier
                          .weight(key.weight)
                          .height(if (hasNumberRow && rowIndex == 0) 38.dp else rowKeyHeight),
                      onPressStart = { offset, size ->
                        onKeyFeedback(soundTypeFor(key.action))
                        if (
                          uiState.settings.keyPreviewPopupEnabled &&
                            !key.isModifier &&
                            key.action != KeyAction.Space &&
                            !key.isAccentAction
                        ) {
                          popupState =
                            KeyPopupState(
                              key = key,
                              rootOffset = offset - rootOriginHolder.offset,
                              size = size,
                              showAlternates = false,
                            )
                        }
                      },
                      onLongPress = { offset, size ->
                        if (key.alternates.isNotEmpty()) {
                          onKeyFeedback(KeySoundType.DEFAULT)
                          popupState =
                            KeyPopupState(
                              key = key,
                              rootOffset = offset - rootOriginHolder.offset,
                              size = size,
                              showAlternates = true,
                            )
                          true
                        } else {
                          false
                        }
                      },
                      onRelease = { commitPrimary ->
                        val currentPopup = popupState
                        if (currentPopup?.showAlternates == true) {
                          // Keep alternates popup visible for tap selection
                        } else {
                          popupState = null
                          if (commitPrimary) {
                            onKeyAction(key.action)
                          }
                        }
                      },
                      onRepeatAction = {
                        onKeyFeedback(soundTypeFor(key.action))
                        onKeyAction(key.action)
                      },
                      onCursorSwipe = onMoveCursor,
                    )
                  }
                  if (
                    rowIndex == englishMiddleRowIndex &&
                      uiState.layoutMode == KeyboardLayoutMode.ENGLISH
                  ) {
                    Spacer(modifier = Modifier.weight(0.45f))
                  }
                }
              }
            }
          }
          }
        }

        // Floating Preview or Long-press Alternates Popup
        val activePopup = popupState
        if (activePopup != null) {
          if (activePopup.showAlternates) {
            Box(
              modifier =
                Modifier
                  .matchParentSize()
                  .clickable(interactionSource = null, indication = null) { popupState = null },
            )
            AlternatesPopupOverlay(
              popup = activePopup,
              density = density,
              onSelect = { alt ->
                onKeyFeedback(KeySoundType.DEFAULT)
                val isArabicPart =
                  (activePopup.key.action as? KeyAction.Text)?.isArabicWordPart ?: false
                popupState = null
                onAlternateSelected(alt, isArabicPart)
              },
            )
          } else {
            KeyPreviewBubble(popup = activePopup, density = density)
          }
        }
      }
    }
  }
}

@Composable
private fun SuggestionsStrip(
  suggestions: List<String>,
  onSuggestionClick: (String) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(34.dp)
          .padding(horizontal = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      suggestions.forEachIndexed { idx, word ->
        val isPrimary = idx == 0
        Surface(
          onClick = { onSuggestionClick(word) },
          shape = RoundedCornerShape(10.dp),
          color = if (isPrimary) colorScheme.primaryContainer else colorScheme.surface,
          border =
            BorderStroke(
              width = 1.dp,
              color = if (isPrimary) colorScheme.primary.copy(alpha = 0.6f) else colorScheme.outline,
            ),
          modifier = Modifier.weight(1f).height(32.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
          ) {
            Text(
              text = word,
              fontFamily = AlammnaPlusFontFamily,
              fontSize = 13.sp,
              fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
              color = if (isPrimary) colorScheme.primary else colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun KeyboardTopToolbar(
  uiState: ImeUiState,
  onToggleAutoTashkeel: () -> Unit,
  onToggleEmoji: () -> Unit,
  onToggleClipboard: () -> Unit,
  onToggleQuickTools: () -> Unit,
  onToggleSpeak: () -> Unit,
  onPasteClipboard: (String) -> Unit,
  onSwitchLanguage: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isEnabled = uiState.settings.autoTashkeelEnabled
  val isEmojiOpen = uiState.layoutMode == KeyboardLayoutMode.EMOJI
  val isClipboardOpen = uiState.layoutMode == KeyboardLayoutMode.CLIPBOARD
  val isToolsOpen = uiState.layoutMode == KeyboardLayoutMode.QUICK_TOOLS
  val isSpeaking = uiState.isTtsSpeaking
  val toggleCd = stringResource(R.string.keyboard_tashkeel_toggle_cd)
  val langCd = stringResource(R.string.keyboard_lang_cd)
  val settingsCd = stringResource(R.string.settings_title)
  val isArabic = uiState.language == KeyboardLanguage.ARABIC
  val isTurkish = uiState.language == KeyboardLanguage.TURKISH

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 2.dp)
          .height(38.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Clean Auto-Tashkeel Toggle Pill
      Surface(
        onClick = onToggleAutoTashkeel,
        shape = RoundedCornerShape(19.dp),
        color = if (isEnabled) colorScheme.primaryContainer else Color.Transparent,
        border =
          BorderStroke(
            width = 1.dp,
            color = if (isEnabled) colorScheme.primary.copy(alpha = 0.75f) else colorScheme.outline.copy(alpha = 0.7f),
          ),
        modifier =
          Modifier
            .height(32.dp)
            .testTag("ime_auto_tashkeel_toggle")
            .semantics { contentDescription = toggleCd },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 11.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = if (isEnabled) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (isEnabled) "تشكيل" else "بدون",
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            color = if (isEnabled) colorScheme.primary else colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }

      // Clean Balanced Action Strip: Emoji · Clipboard · Tools · TTS · Language · Settings
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        IconButton(
          onClick = onToggleEmoji,
          modifier =
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(if (isEmojiOpen) colorScheme.primaryContainer else Color.Transparent),
        ) {
          Icon(
            imageVector = Icons.Filled.EmojiEmotions,
            contentDescription = "إيموجي",
            tint = if (isEmojiOpen) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }

        IconButton(
          onClick = onToggleClipboard,
          modifier =
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(if (isClipboardOpen) colorScheme.primaryContainer else Color.Transparent),
        ) {
          Icon(
            imageVector = Icons.Filled.ContentPaste,
            contentDescription = "الحافظة",
            tint = if (isClipboardOpen) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
          )
        }

        IconButton(
          onClick = onToggleQuickTools,
          modifier =
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(if (isToolsOpen) colorScheme.primaryContainer else Color.Transparent),
        ) {
          Icon(
            imageVector = Icons.Filled.Tune,
            contentDescription = "أدوات التحرير",
            tint = if (isToolsOpen) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
          )
        }

        IconButton(
          onClick = onToggleSpeak,
          modifier =
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(if (isSpeaking) colorScheme.primaryContainer else Color.Transparent),
        ) {
          Icon(
            imageVector =
              if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isSpeaking) "إيقاف القراءة" else "نطق النص",
            tint = if (isSpeaking) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }

        Surface(
          onClick = onSwitchLanguage,
          shape = RoundedCornerShape(14.dp),
          color = Color.Transparent,
          border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.7f)),
          modifier =
            Modifier
              .height(28.dp)
              .semantics { contentDescription = langCd },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = "ع",
              style = MaterialTheme.typography.labelMedium,
              fontSize = 11.sp,
              color = if (isArabic) colorScheme.primary else colorScheme.onSurfaceVariant,
              fontWeight = if (isArabic) FontWeight.Bold else FontWeight.Normal,
            )
            Icon(
              imageVector = Icons.Filled.Language,
              contentDescription = null,
              tint = colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = "En",
              style = MaterialTheme.typography.labelMedium,
              fontSize = 11.sp,
              color =
                if (uiState.language == KeyboardLanguage.ENGLISH) colorScheme.primary
                else colorScheme.onSurfaceVariant,
              fontWeight =
                if (uiState.language == KeyboardLanguage.ENGLISH) FontWeight.Bold
                else FontWeight.Normal,
            )
            Icon(
              imageVector = Icons.Filled.Language,
              contentDescription = null,
              tint = colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = "Tr",
              style = MaterialTheme.typography.labelMedium,
              fontSize = 11.sp,
              color = if (isTurkish) colorScheme.primary else colorScheme.onSurfaceVariant,
              fontWeight = if (isTurkish) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }

        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.size(32.dp).testTag("ime_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = settingsCd,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ManualHarakatBar(onHarakatClick: (String) -> Unit) {
  val colorScheme = MaterialTheme.colorScheme
  val scrollState = rememberScrollState()

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .horizontalScroll(scrollState)
          .padding(horizontal = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      KeyboardLayouts.harakatBar.forEach { haraka ->
        Surface(
          onClick = { onHarakatClick(haraka.mark) },
          shape = RoundedCornerShape(10.dp),
          color = colorScheme.surface,
          border = BorderStroke(1.dp, colorScheme.outline),
          modifier =
            Modifier
              .widthIn(min = 44.dp)
              .heightIn(min = 36.dp)
              .semantics { contentDescription = haraka.name },
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          ) {
            Text(
              text = haraka.displayLabel,
              fontFamily = AlammnaPlusFontFamily,
              fontSize = 18.sp,
              fontWeight = FontWeight.SemiBold,
              color = colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun KeyboardKeyButton(
  key: KeySpec,
  isShiftActive: Boolean,
  isCapsLocked: Boolean,
  enterLabel: String,
  palette: KeyboardPalette,
  cornerRadius: androidx.compose.ui.unit.Dp,
  keyFontSize: androidx.compose.ui.unit.TextUnit,
  showBorders: Boolean,
  spacebarCursorControl: Boolean,
  cursorStepPx: Float,
  modifier: Modifier = Modifier,
  onPressStart: (IntOffset, IntSize) -> Unit,
  onLongPress: (IntOffset, IntSize) -> Boolean,
  onRelease: (commitPrimary: Boolean) -> Unit,
  onRepeatAction: () -> Unit,
  onCursorSwipe: (Int) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val coroutineScope = rememberCoroutineScope()
  var isPressed by remember { mutableStateOf(false) }
  val boundsHolder = remember { KeyBoundsHolder() }

  val latestPressStart by rememberUpdatedState(onPressStart)
  val latestLongPress by rememberUpdatedState(onLongPress)
  val latestRelease by rememberUpdatedState(onRelease)
  val latestRepeat by rememberUpdatedState(onRepeatAction)
  val latestCursorSwipe by rememberUpdatedState(onCursorSwipe)
  val latestCursorEnabled by rememberUpdatedState(spacebarCursorControl)

  val backgroundColor =
    when {
      key.isAccentAction -> if (isPressed) colorScheme.secondary else colorScheme.primary
      isShiftActive -> colorScheme.primaryContainer
      isPressed -> colorScheme.surfaceVariant
      key.isModifier -> palette.modifierKeyBg
      else -> palette.keyBg
    }

  val contentColor =
    when {
      key.isAccentAction -> colorScheme.onPrimary
      isShiftActive -> colorScheme.primary
      key.isModifier -> colorScheme.onSurfaceVariant
      else -> colorScheme.onBackground
    }

  val borderColor =
    when {
      key.isAccentAction -> colorScheme.primary
      isShiftActive -> colorScheme.primary
      else -> palette.border
    }

  val keyShape = RoundedCornerShape(cornerRadius)
  val backspaceCd = stringResource(R.string.keyboard_backspace_cd)
  val enterCd = stringResource(R.string.keyboard_enter_cd)
  val langCd = stringResource(R.string.keyboard_lang_cd)
  val shiftCd = stringResource(R.string.keyboard_shift_cd)

  Box(
    modifier =
      modifier
        .onGloballyPositioned { coords ->
          val p = coords.positionInRoot()
          boundsHolder.offset = IntOffset(p.x.roundToInt(), p.y.roundToInt())
          boundsHolder.size = coords.size
        }
        .clip(keyShape)
        .background(backgroundColor)
        .then(if (showBorders) Modifier.border(1.dp, borderColor, keyShape) else Modifier)
        .pointerInput(key) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            isPressed = true
            latestPressStart(boundsHolder.offset, boundsHolder.size)

            if (key.action == KeyAction.Space && latestCursorEnabled) {
              var totalDragX = 0f
              var consumedDragSteps = 0
              var swiped = false
              val startX = down.position.x
              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  isPressed = false
                  latestRelease(!swiped)
                  break
                }
                totalDragX = change.position.x - startX
                val targetSteps = (totalDragX / cursorStepPx).toInt()
                if (targetSteps != consumedDragSteps) {
                  if (abs(totalDragX) > cursorStepPx * 0.8f) {
                    swiped = true
                    val delta = targetSteps - consumedDragSteps
                    consumedDragSteps = targetSteps
                    latestCursorSwipe(delta)
                  }
                }
              }
            } else {
              var longPressTriggered = false
              var repeatJob: Job? = null
              val longPressJob =
                coroutineScope.launch {
                  delay(if (key.action == KeyAction.Backspace) 340L else 400L)
                  if (key.action == KeyAction.Backspace) {
                    longPressTriggered = true
                    repeatJob =
                      launch {
                        while (true) {
                          latestRepeat()
                          delay(50L)
                        }
                      }
                  } else if (key.alternates.isNotEmpty()) {
                    longPressTriggered = latestLongPress(boundsHolder.offset, boundsHolder.size)
                  }
                }

              val up = waitForUpOrCancellation()
              longPressJob.cancel()
              repeatJob?.cancel()
              isPressed = false
              latestRelease(up != null && !longPressTriggered)
            }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    if (key.subHint != null && !key.isModifier) {
      Text(
        text = key.subHint,
        fontSize = 8.5.sp,
        color = colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 4.dp),
      )
    }

    when (key.action) {
      KeyAction.Backspace -> {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Backspace,
          contentDescription = backspaceCd,
          tint = contentColor,
          modifier = Modifier.size(20.dp),
        )
      }
      KeyAction.Enter -> {
        if (enterLabel == "↵") {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
            contentDescription = enterCd,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
          )
        } else {
          Text(
            text = enterLabel,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
          )
        }
      }
      KeyAction.SwitchLanguage -> {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          modifier = Modifier.semantics { contentDescription = langCd },
        ) {
          Icon(
            imageVector = Icons.Filled.Language,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = key.label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
          )
        }
      }
      KeyAction.Shift -> {
        if (isCapsLocked) {
          Icon(
            imageVector = Icons.Filled.KeyboardCapslock,
            contentDescription = shiftCd,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
          )
        } else {
          Text(
            text = key.label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
          )
        }
      }
      KeyAction.Space -> {
        Text(
          text = key.label,
          style = MaterialTheme.typography.labelMedium,
          color = colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      else -> {
        Text(
          text = key.label,
          fontFamily = AlammnaPlusFontFamily,
          fontSize = if (key.isModifier) 12.sp else keyFontSize,
          fontWeight = if (key.isModifier) FontWeight.SemiBold else FontWeight.Medium,
          color = contentColor,
          textAlign = TextAlign.Center,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun KeyPreviewBubble(
  popup: KeyPopupState,
  density: androidx.compose.ui.unit.Density,
) {
  val colorScheme = MaterialTheme.colorScheme
  val bubbleWidthPx = with(density) { 50.dp.roundToPx() }
  val bubbleHeightPx = with(density) { 54.dp.roundToPx() }
  val x = (popup.rootOffset.x + popup.size.width / 2 - bubbleWidthPx / 2).coerceAtLeast(4)
  val y = (popup.rootOffset.y - bubbleHeightPx - 6).coerceAtLeast(2)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colorScheme.surfaceVariant,
    border = BorderStroke(1.5.dp, colorScheme.primary),
    modifier =
      Modifier
        .offset { IntOffset(x, y) }
        .size(50.dp, 54.dp)
        .shadow(8.dp, RoundedCornerShape(14.dp)),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      Text(
        text = popup.key.label,
        fontFamily = AlammnaPlusFontFamily,
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold,
        color = colorScheme.primary,
      )
    }
  }
}

@Composable
private fun AlternatesPopupOverlay(
  popup: KeyPopupState,
  density: androidx.compose.ui.unit.Density,
  onSelect: (String) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val itemWidthDp = 46.dp
  val totalWidthPx =
    with(density) { (itemWidthDp * popup.key.alternates.size + 12.dp).roundToPx() }
  val popupHeightPx = with(density) { 50.dp.roundToPx() }
  val x = (popup.rootOffset.x + popup.size.width / 2 - totalWidthPx / 2).coerceAtLeast(8)
  val y = (popup.rootOffset.y - popupHeightPx - 8).coerceAtLeast(2)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colorScheme.surfaceVariant,
    border = BorderStroke(1.5.dp, colorScheme.primary),
    modifier =
      Modifier
        .offset { IntOffset(x, y) }
        .shadow(10.dp, RoundedCornerShape(14.dp)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      popup.key.alternates.forEach { alt ->
        Surface(
          onClick = { onSelect(alt) },
          shape = RoundedCornerShape(10.dp),
          color = colorScheme.surface,
          modifier = Modifier.size(46.dp),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
              text = alt,
              fontFamily = AlammnaPlusFontFamily,
              fontSize = 19.sp,
              fontWeight = FontWeight.SemiBold,
              color = colorScheme.onBackground,
            )
          }
        }
      }
    }
  }
}
