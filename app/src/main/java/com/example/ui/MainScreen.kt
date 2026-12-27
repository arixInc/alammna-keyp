package com.example.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.HapticStrength
import com.example.data.KeyFontSizePreset
import com.example.data.KeyRadiusPreset
import com.example.data.KeyboardHeightPreset
import com.example.data.KeyboardSettings
import com.example.data.KeyboardSurfaceStyle
import com.example.data.TashkeelMode
import com.example.ime.KeyboardPreviewCard
import com.example.ui.theme.AlammnaPlusFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  viewModel: MainViewModel,
  startOnSettingsOnly: Boolean = false,
  onNavigateBack: (() -> Unit)? = null,
  onClearUserDict: (() -> Unit)? = null,
  onResetSettings: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val colorScheme = MaterialTheme.colorScheme

  val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val sandbox by viewModel.sandbox.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableIntStateOf(if (startOnSettingsOnly) 1 else 0) }

  // Refresh IME enabled/default status whenever app returns to foreground and periodically while open
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshImeStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    while (true) {
      viewModel.refreshImeStatus()
      delay(1_200L)
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Scaffold(
      modifier = Modifier.fillMaxSize().background(colorScheme.background),
      containerColor = colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        if (startOnSettingsOnly) {
          Column(modifier = Modifier.background(colorScheme.surfaceContainerLowest)) {
            CenterAlignedTopAppBar(
              title = {
                Text(
                  text = stringResource(R.string.settings_title),
                  style = MaterialTheme.typography.titleLarge,
                  color = colorScheme.onBackground,
                )
              },
              navigationIcon = {
                if (onNavigateBack != null) {
                  IconButton(onClick = onNavigateBack) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                      contentDescription = stringResource(R.string.cd_back),
                      tint = colorScheme.primary,
                    )
                  }
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = colorScheme.surfaceContainerLowest,
                ),
            )
            HorizontalDivider(color = colorScheme.outline)
          }
        }
      },
      bottomBar = {
        if (!startOnSettingsOnly) {
          Column(modifier = Modifier.background(colorScheme.surfaceContainerLowest)) {
            HorizontalDivider(color = colorScheme.outline)
            NavigationBar(
              containerColor = colorScheme.surfaceContainerLowest,
              tonalElevation = 0.dp,
              modifier = Modifier.navigationBarsPadding(),
            ) {
              NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = {
                  Icon(
                    imageVector =
                      if (selectedTab == 0) Icons.Filled.Keyboard else Icons.Outlined.Keyboard,
                    contentDescription = stringResource(R.string.tab_setup),
                  )
                },
                label = {
                  Text(
                    text = stringResource(R.string.tab_setup),
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = colorScheme.primary,
                    selectedTextColor = colorScheme.primary,
                    indicatorColor = colorScheme.primaryContainer,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag("nav_tab_setup"),
              )
              NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = {
                  Icon(
                    imageVector =
                      if (selectedTab == 1) Icons.Filled.Settings else Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.tab_settings),
                  )
                },
                label = {
                  Text(
                    text = stringResource(R.string.tab_settings),
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = colorScheme.primary,
                    selectedTextColor = colorScheme.primary,
                    indicatorColor = colorScheme.primaryContainer,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag("nav_tab_settings"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .widthIn(max = 600.dp)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          if (selectedTab == 0 && !startOnSettingsOnly) {
            OnboardingAndSandboxTab(
              context = context,
              imeStatus = imeStatus,
              sandbox = sandbox,
              onRefreshStatus = { viewModel.refreshImeStatus() },
              onSandboxTextChange = { viewModel.updateSandboxText(it) },
              onApplyTashkeel = { viewModel.applyTashkeelToSandbox() },
            )
          } else {
            SettingsTab(
              settings = settings,
              onAutoTashkeelChange = viewModel::setAutoTashkeelEnabled,
              onModeChange = viewModel::setTashkeelMode,
              onHarakatBarChange = viewModel::setShowHarakatBar,
              onHapticsChange = viewModel::setHapticFeedbackEnabled,
              onSoundChange = viewModel::setSoundFeedbackEnabled,
              onPreviewPopupChange = viewModel::setKeyPreviewPopupEnabled,
              onShowNumberRowChange = viewModel::setShowNumberRow,
              onShowKeyBordersChange = viewModel::setShowKeyBorders,
              onKeyHeightChange = viewModel::setKeyHeightPreset,
              onKeyRadiusChange = viewModel::setKeyRadiusPreset,
              onKeyFontSizeChange = viewModel::setKeyFontSizePreset,
              onSurfaceStyleChange = viewModel::setSurfaceStyle,
              onShowSuggestionsChange = viewModel::setShowSuggestions,
              onHapticStrengthChange = viewModel::setHapticStrength,
              onSpacebarCursorChange = viewModel::setSpacebarCursorControl,
              onAutoCapChange = viewModel::setAutoCapitalizeEnglish,
              onDoubleSpacePeriodChange = viewModel::setDoubleSpacePeriod,
              onClearUserDict = onClearUserDict ?: viewModel::clearUserDictionary,
              onResetSettings = onResetSettings ?: viewModel::resetSettingsToDefaults,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OnboardingAndSandboxTab(
  context: Context,
  imeStatus: ImeStatusState,
  sandbox: SandboxBenchmarkState,
  onRefreshStatus: () -> Unit,
  onSandboxTextChange: (String) -> Unit,
  onApplyTashkeel: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme

  // Hero Identity Card
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_launcher_art_clean),
          contentDescription = stringResource(R.string.app_name),
          modifier =
            Modifier
              .size(56.dp)
              .clip(RoundedCornerShape(14.dp)),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.hero_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.app_subtitle),
            fontFamily = AlammnaPlusFontFamily,
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.primary,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.primaryContainer,
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(R.string.hero_badge),
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.primary,
          )
        }
      }

      Text(
        text = stringResource(R.string.hero_description),
        style = MaterialTheme.typography.bodyMedium,
        color = colorScheme.onSurfaceVariant,
      )

      HorizontalDivider(color = colorScheme.outline)

      // Live status row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatusPill(
          label =
            stringResource(
              R.string.status_activation_prefix,
              if (imeStatus.isEnabled) {
                stringResource(R.string.status_enabled)
              } else {
                stringResource(R.string.status_disabled)
              },
            ),
          active = imeStatus.isEnabled,
          modifier = Modifier.weight(1f),
        )
        StatusPill(
          label =
            stringResource(
              R.string.status_selection_prefix,
              if (imeStatus.isDefault) {
                stringResource(R.string.status_default_selected)
              } else {
                stringResource(R.string.status_not_selected)
              },
            ),
          active = imeStatus.isDefault,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }

  // Step 1 Card
  SetupStepCard(
    title = stringResource(R.string.step_one_title),
    description = stringResource(R.string.step_one_desc),
    isCompleted = imeStatus.isEnabled,
    statusLabel =
      if (imeStatus.isEnabled) stringResource(R.string.status_enabled)
      else stringResource(R.string.status_disabled),
    buttonText = stringResource(R.string.step_one_button),
    isPrimaryButton = !imeStatus.isEnabled,
    buttonTag = "enable_ime_button",
    onClick = {
      val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
      context.startActivity(intent)
    },
  )

  // Step 2 Card
  SetupStepCard(
    title = stringResource(R.string.step_two_title),
    description = stringResource(R.string.step_two_desc),
    isCompleted = imeStatus.isDefault,
    statusLabel =
      if (imeStatus.isDefault) stringResource(R.string.status_default_selected)
      else stringResource(R.string.status_not_selected),
    buttonText = stringResource(R.string.step_two_button),
    isPrimaryButton = imeStatus.isEnabled && !imeStatus.isDefault,
    buttonTag = "pick_ime_button",
    onClick = {
      val imm = context.getSystemService(InputMethodManager::class.java)
      imm?.showInputMethodPicker()
      onRefreshStatus()
    },
  )

  // Live Typing & Instant Tashkeel Sandbox
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.TouchApp,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.sandbox_title),
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
          )
        }
        if (sandbox.text.isNotEmpty()) {
          IconButton(
            onClick = { onSandboxTextChange("") },
            modifier = Modifier.testTag("sandbox_clear_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = stringResource(R.string.sandbox_clear),
              tint = colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      OutlinedTextField(
        value = sandbox.text,
        onValueChange = onSandboxTextChange,
        placeholder = {
          Text(
            text = stringResource(R.string.sandbox_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
          )
        },
        textStyle =
          MaterialTheme.typography.bodyLarge.copy(
            fontFamily = AlammnaPlusFontFamily,
            color = colorScheme.onBackground,
          ),
        minLines = 3,
        maxLines = 5,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outline,
            focusedContainerColor = colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = colorScheme.surfaceContainerLowest,
            cursorColor = colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("sandbox_input_field"),
      )

      // Quick test sample chips
      val samples =
        listOf(
          "ذهب الطالب الى المدرسة",
          "كتب الولد الدرس",
          "الحمد لله رب العالمين",
          "السلام عليكم ورحمة الله وبركاته",
        )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        samples.forEach { sample ->
          Surface(
            onClick = { onSandboxTextChange(sample) },
            shape = RoundedCornerShape(10.dp),
            color = colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, colorScheme.outline),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Text(
                text = sample,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onBackground,
              )
            }
          }
        }
      }

      if (sandbox.enginePreview.isNotEmpty()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.sandbox_preview_engine),
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
              )
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
            }
            Text(
              text = sandbox.enginePreview,
              fontFamily = AlammnaPlusFontFamily,
              style = MaterialTheme.typography.titleMedium,
              color = colorScheme.onBackground,
            )
            OutlinedButton(
              onClick = onApplyTashkeel,
              border = BorderStroke(1.dp, colorScheme.primary),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.primary),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("apply_tashkeel_sample_button"),
            ) {
              Text(
                text = stringResource(R.string.sandbox_apply_tashkeel),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatusPill(
  label: String,
  active: Boolean,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val tint = if (active) SuccessGreen else WarningAmber
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(tint))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SetupStepCard(
  title: String,
  description: String,
  isCompleted: Boolean,
  statusLabel: String,
  buttonText: String,
  isPrimaryButton: Boolean,
  buttonTag: String,
  onClick: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isCompleted) SuccessGreen.copy(alpha = 0.5f) else colorScheme.outline,
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = colorScheme.onBackground,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector =
              if (isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = statusLabel,
            tint = if (isCompleted) SuccessGreen else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (isCompleted) SuccessGreen else colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = colorScheme.onSurfaceVariant,
      )

      if (isPrimaryButton) {
        Button(
          onClick = onClick,
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = colorScheme.primary,
              contentColor = colorScheme.onPrimary,
            ),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(buttonTag),
        ) {
          Text(
            text = buttonText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      } else {
        OutlinedButton(
          onClick = onClick,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, colorScheme.primary),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.primary),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(buttonTag),
        ) {
          Text(text = buttonText, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun SettingsTab(
  settings: KeyboardSettings,
  onAutoTashkeelChange: (Boolean) -> Unit,
  onModeChange: (TashkeelMode) -> Unit,
  onHarakatBarChange: (Boolean) -> Unit,
  onHapticsChange: (Boolean) -> Unit,
  onSoundChange: (Boolean) -> Unit,
  onPreviewPopupChange: (Boolean) -> Unit,
  onShowNumberRowChange: (Boolean) -> Unit,
  onShowKeyBordersChange: (Boolean) -> Unit,
  onKeyHeightChange: (KeyboardHeightPreset) -> Unit,
  onKeyRadiusChange: (KeyRadiusPreset) -> Unit,
  onKeyFontSizeChange: (KeyFontSizePreset) -> Unit,
  onSurfaceStyleChange: (KeyboardSurfaceStyle) -> Unit,
  onShowSuggestionsChange: (Boolean) -> Unit,
  onHapticStrengthChange: (HapticStrength) -> Unit,
  onSpacebarCursorChange: (Boolean) -> Unit,
  onAutoCapChange: (Boolean) -> Unit,
  onDoubleSpacePeriodChange: (Boolean) -> Unit,
  onClearUserDict: (() -> Unit)? = null,
  onResetSettings: (() -> Unit)? = null,
) {
  val colorScheme = MaterialTheme.colorScheme

  // Live Keyboard Preview
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = stringResource(R.string.setting_live_preview_title),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.primary,
      )
      KeyboardPreviewCard(settings = settings)
    }
  }

  // Keyboard Appearance Customization
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Text(
        text = stringResource(R.string.setting_customization_section),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.primary,
      )

      OptionChipSelector(
        title = stringResource(R.string.setting_theme_style_title),
        options = KeyboardSurfaceStyle.entries,
        selected = settings.surfaceStyle,
        labelOf = { it.labelAr },
        onSelect = onSurfaceStyleChange,
      )

      OptionChipSelector(
        title = stringResource(R.string.setting_key_height_title),
        options = KeyboardHeightPreset.entries,
        selected = settings.keyHeightPreset,
        labelOf = { it.labelAr },
        onSelect = onKeyHeightChange,
      )

      OptionChipSelector(
        title = stringResource(R.string.setting_key_radius_title),
        options = KeyRadiusPreset.entries,
        selected = settings.keyRadiusPreset,
        labelOf = { it.labelAr },
        onSelect = onKeyRadiusChange,
      )

      OptionChipSelector(
        title = stringResource(R.string.setting_key_font_size_title),
        options = KeyFontSizePreset.entries,
        selected = settings.keyFontSizePreset,
        labelOf = { it.labelAr },
        onSelect = onKeyFontSizeChange,
      )

      HorizontalDivider(color = colorScheme.outline)

      SettingSwitchRow(
        title = stringResource(R.string.setting_number_row_title),
        subtitle = stringResource(R.string.setting_number_row_desc),
        checked = settings.showNumberRow,
        onCheckedChange = onShowNumberRowChange,
        tag = "setting_number_row_switch",
      )

      HorizontalDivider(color = colorScheme.outline)

      SettingSwitchRow(
        title = stringResource(R.string.setting_key_borders_title),
        subtitle = stringResource(R.string.setting_key_borders_desc),
        checked = settings.showKeyBorders,
        onCheckedChange = onShowKeyBordersChange,
        tag = "setting_key_borders_switch",
      )
    }
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = stringResource(R.string.setting_tashkeel_section),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.primary,
      )
      SettingSwitchRow(
        title = stringResource(R.string.setting_auto_tashkeel_title),
        subtitle = stringResource(R.string.setting_auto_tashkeel_desc),
        checked = settings.autoTashkeelEnabled,
        onCheckedChange = onAutoTashkeelChange,
        tag = "setting_auto_tashkeel_switch",
      )

      HorizontalDivider(color = colorScheme.outline)

      Text(
        text = stringResource(R.string.setting_mode_title),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.primary,
      )

      ModeOptionRow(
        title = stringResource(R.string.setting_mode_instant),
        subtitle = stringResource(R.string.setting_mode_instant_desc),
        selected = settings.tashkeelMode == TashkeelMode.INSTANT_PER_CHAR,
        onClick = { onModeChange(TashkeelMode.INSTANT_PER_CHAR) },
        tag = "mode_instant_option",
      )

      ModeOptionRow(
        title = stringResource(R.string.setting_mode_space),
        subtitle = stringResource(R.string.setting_mode_space_desc),
        selected = settings.tashkeelMode == TashkeelMode.ON_SPACE_COMPLETION,
        onClick = { onModeChange(TashkeelMode.ON_SPACE_COMPLETION) },
        tag = "mode_space_option",
      )
    }
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = stringResource(R.string.setting_feedback_section),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.primary,
      )
      SettingSwitchRow(
        title = stringResource(R.string.setting_harakat_bar_title),
        subtitle = stringResource(R.string.setting_harakat_bar_desc),
        checked = settings.showHarakatBar,
        onCheckedChange = onHarakatBarChange,
        tag = "setting_harakat_bar_switch",
      )
      HorizontalDivider(color = colorScheme.outline)
      SettingSwitchRow(
        title = stringResource(R.string.setting_haptics_title),
        subtitle = stringResource(R.string.setting_haptics_desc),
        checked = settings.hapticFeedbackEnabled,
        onCheckedChange = onHapticsChange,
        tag = "setting_haptics_switch",
      )
      HorizontalDivider(color = colorScheme.outline)
      SettingSwitchRow(
        title = stringResource(R.string.setting_sound_title),
        subtitle = stringResource(R.string.setting_sound_desc),
        checked = settings.soundFeedbackEnabled,
        onCheckedChange = onSoundChange,
        tag = "setting_sound_switch",
      )
      HorizontalDivider(color = colorScheme.outline)
      SettingSwitchRow(
        title = stringResource(R.string.setting_preview_popup_title),
        subtitle = stringResource(R.string.setting_preview_popup_desc),
        checked = settings.keyPreviewPopupEnabled,
        onCheckedChange = onPreviewPopupChange,
        tag = "setting_preview_popup_switch",
      )
      if (settings.hapticFeedbackEnabled) {
        HorizontalDivider(color = colorScheme.outline)
        OptionChipSelector(
          title = stringResource(R.string.setting_haptic_strength_title),
          options = HapticStrength.entries,
          selected = settings.hapticStrength,
          labelOf = { it.labelAr },
          onSelect = onHapticStrengthChange,
        )
      }
    }
  }

  // Smart Writing Features Card
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = stringResource(R.string.setting_smart_section),
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.primary,
      )
      SettingSwitchRow(
        title = stringResource(R.string.setting_suggestions_title),
        subtitle = stringResource(R.string.setting_suggestions_desc),
        checked = settings.showSuggestions,
        onCheckedChange = onShowSuggestionsChange,
        tag = "setting_suggestions_switch",
      )
      HorizontalDivider(color = colorScheme.outline)
      SettingSwitchRow(
        title = stringResource(R.string.setting_cursor_swipe_title),
        subtitle = stringResource(R.string.setting_cursor_swipe_desc),
        checked = settings.spacebarCursorControl,
        onCheckedChange = onSpacebarCursorChange,
        tag = "setting_cursor_swipe_switch",
      )
      HorizontalDivider(color = colorScheme.outline)
      SettingSwitchRow(
        title = stringResource(R.string.setting_auto_cap_title),
        subtitle = stringResource(R.string.setting_auto_cap_desc),
        checked = settings.autoCapitalizeEnglish,
        onCheckedChange = onAutoCapChange,
        tag = "setting_auto_cap_switch",
      )
      HorizontalDivider(color = colorScheme.outline)
      SettingSwitchRow(
        title = stringResource(R.string.setting_double_space_title),
        subtitle = stringResource(R.string.setting_double_space_desc),
        checked = settings.doubleSpacePeriod,
        onCheckedChange = onDoubleSpacePeriodChange,
        tag = "setting_double_space_switch",
      )
    }
  }

  // Data & Dictionary Management Card
  DataAndDictionaryCard(
    onClearUserDict = onClearUserDict,
    onResetSettings = {
      if (onResetSettings != null) {
        onResetSettings()
      } else {
        val defaults = KeyboardSettings()
        onAutoTashkeelChange(defaults.autoTashkeelEnabled)
        onModeChange(defaults.tashkeelMode)
        onHarakatBarChange(defaults.showHarakatBar)
        onHapticsChange(defaults.hapticFeedbackEnabled)
        onSoundChange(defaults.soundFeedbackEnabled)
        onPreviewPopupChange(defaults.keyPreviewPopupEnabled)
        onShowNumberRowChange(defaults.showNumberRow)
        onShowKeyBordersChange(defaults.showKeyBorders)
        onKeyHeightChange(defaults.keyHeightPreset)
        onKeyRadiusChange(defaults.keyRadiusPreset)
        onKeyFontSizeChange(defaults.keyFontSizePreset)
        onSurfaceStyleChange(defaults.surfaceStyle)
        onShowSuggestionsChange(defaults.showSuggestions)
        onHapticStrengthChange(defaults.hapticStrength)
        onSpacebarCursorChange(defaults.spacebarCursorControl)
        onAutoCapChange(defaults.autoCapitalizeEnglish)
        onDoubleSpacePeriodChange(defaults.doubleSpacePeriod)
      }
    },
  )

  Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun DataAndDictionaryCard(
  onClearUserDict: (() -> Unit)?,
  onResetSettings: () -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  var confirmClearDict by remember { mutableStateOf(false) }
  var confirmResetSettings by remember { mutableStateOf(false) }
  var dictClearedFeedback by remember { mutableStateOf(false) }
  var settingsResetFeedback by remember { mutableStateOf(false) }

  LaunchedEffect(dictClearedFeedback) {
    if (dictClearedFeedback) {
      delay(2_500L)
      dictClearedFeedback = false
    }
  }

  LaunchedEffect(settingsResetFeedback) {
    if (settingsResetFeedback) {
      delay(2_500L)
      settingsResetFeedback = false
    }
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colorScheme.surface,
    border = BorderStroke(1.dp, colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.setting_data_section),
          style = MaterialTheme.typography.titleMedium,
          color = colorScheme.primary,
        )
        Text(
          text = stringResource(R.string.setting_data_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = colorScheme.outline)

      // Clear User Dictionary Action
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.setting_clear_dict_title),
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.setting_clear_dict_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
          )
        }

        AnimatedVisibility(visible = dictClearedFeedback) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = SuccessGreen,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.setting_clear_dict_done),
              style = MaterialTheme.typography.labelMedium,
              color = SuccessGreen,
            )
          }
        }

        if (!confirmClearDict) {
          OutlinedButton(
            onClick = {
              confirmResetSettings = false
              confirmClearDict = true
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.primary),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("clear_user_dict_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.setting_clear_dict_button),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = stringResource(R.string.setting_clear_dict_confirm_msg),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onBackground,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    onClearUserDict?.invoke()
                    confirmClearDict = false
                    dictClearedFeedback = true
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = ErrorRed,
                      contentColor = colorScheme.onPrimary,
                    ),
                  modifier =
                    Modifier
                      .weight(1f)
                      .heightIn(min = 44.dp)
                      .testTag("confirm_clear_user_dict_button"),
                ) {
                  Text(
                    text = stringResource(R.string.setting_clear_dict_confirm_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
                OutlinedButton(
                  onClick = { confirmClearDict = false },
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, colorScheme.outline),
                  colors =
                    ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.onSurfaceVariant),
                  modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                ) {
                  Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = colorScheme.outline)

      // Reset Keyboard Settings Action
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.setting_reset_title),
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.setting_reset_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
          )
        }

        AnimatedVisibility(visible = settingsResetFeedback) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = SuccessGreen,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.setting_reset_done),
              style = MaterialTheme.typography.labelMedium,
              color = SuccessGreen,
            )
          }
        }

        if (!confirmResetSettings) {
          OutlinedButton(
            onClick = {
              confirmClearDict = false
              confirmResetSettings = true
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.onBackground),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("reset_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = null,
              tint = colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.setting_reset_button),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = stringResource(R.string.setting_reset_confirm_msg),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onBackground,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    onResetSettings()
                    confirmResetSettings = false
                    settingsResetFeedback = true
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = colorScheme.primary,
                      contentColor = colorScheme.onPrimary,
                    ),
                  modifier =
                    Modifier
                      .weight(1f)
                      .heightIn(min = 44.dp)
                      .testTag("confirm_reset_settings_button"),
                ) {
                  Text(
                    text = stringResource(R.string.setting_reset_confirm_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
                OutlinedButton(
                  onClick = { confirmResetSettings = false },
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, colorScheme.outline),
                  colors =
                    ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.onSurfaceVariant),
                  modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                ) {
                  Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  val colorScheme = MaterialTheme.colorScheme
  Row(
    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = colorScheme.onBackground,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = colorScheme.onPrimary,
          checkedTrackColor = colorScheme.primary,
          uncheckedThumbColor = colorScheme.onSurfaceVariant,
          uncheckedTrackColor = colorScheme.surfaceVariant,
          uncheckedBorderColor = colorScheme.outline,
        ),
      modifier = Modifier.testTag(tag),
    )
  }
}

@Composable
private fun ModeOptionRow(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  val colorScheme = MaterialTheme.colorScheme
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (selected) colorScheme.primary else colorScheme.outline,
      ),
    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      RadioButton(
        selected = selected,
        onClick = onClick,
        colors =
          RadioButtonDefaults.colors(
            selectedColor = colorScheme.primary,
            unselectedColor = colorScheme.onSurfaceVariant,
          ),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = if (selected) colorScheme.primary else colorScheme.onBackground,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun <T> OptionChipSelector(
  title: String,
  options: List<T>,
  selected: T,
  labelOf: (T) -> String,
  onSelect: (T) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = colorScheme.onBackground,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEach { option ->
        val isSelected = option == selected
        Surface(
          onClick = { onSelect(option) },
          shape = RoundedCornerShape(12.dp),
          color = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
          border =
            BorderStroke(
              width = 1.dp,
              color = if (isSelected) colorScheme.primary else colorScheme.outline,
            ),
          modifier = Modifier.weight(1f).heightIn(min = 44.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
          ) {
            Text(
              text = labelOf(option),
              style = MaterialTheme.typography.labelLarge,
              color = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
