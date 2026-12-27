package com.example.ime

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlammnaPlusFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ToolsGoldAccent = Color(0xFFD6A85F)
private val ToolsTextPrimary = Color(0xFFF5F5F5)
private val ToolsTextSecondary = Color(0xFFA0A0A0)
private val ToolsDividerDark = Color(0xFF303030)

@Composable
fun QuickToolsPanel(
  containerBg: Color,
  keyBg: Color,
  borderColor: Color,
  onMoveCursor: (Int) -> Unit,
  onSelectAll: () -> Unit,
  onCopy: () -> Unit,
  onCut: () -> Unit,
  onPaste: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current

  Column(
    modifier = modifier.fillMaxWidth().background(containerBg),
  ) {
    // Header bar
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(46.dp)
          .background(keyBg)
          .padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = null,
          tint = ToolsGoldAccent,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "أدوات النص",
          fontFamily = AlammnaPlusFontFamily,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = ToolsTextPrimary,
        )
      }

      IconButton(
        onClick = onClose,
        modifier = Modifier.size(34.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "إغلاق",
          tint = ToolsTextPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    // Divider
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(ToolsDividerDark),
    )

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Section: Text Editing Actions
      Text(
        text = "تحرير النص",
        fontFamily = AlammnaPlusFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = ToolsTextSecondary,
        modifier = Modifier.padding(horizontal = 2.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ToolActionTile(
          label = "تحديد الكل",
          icon = Icons.Rounded.SelectAll,
          keyBg = keyBg,
          borderColor = borderColor,
          modifier = Modifier.weight(1f),
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectAll()
          },
        )
        ToolActionTile(
          label = "نسخ",
          icon = Icons.Rounded.ContentCopy,
          keyBg = keyBg,
          borderColor = borderColor,
          modifier = Modifier.weight(1f),
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCopy()
          },
        )
        ToolActionTile(
          label = "قص",
          icon = Icons.Rounded.ContentCut,
          keyBg = keyBg,
          borderColor = borderColor,
          modifier = Modifier.weight(1f),
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCut()
          },
        )
        ToolActionTile(
          label = "لصق",
          icon = Icons.Rounded.ContentPaste,
          keyBg = keyBg,
          borderColor = ToolsGoldAccent.copy(alpha = 0.55f),
          accentIcon = true,
          modifier = Modifier.weight(1f),
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPaste()
          },
        )
      }

      // Section: Cursor Navigation
      Text(
        text = "تحريك المؤشر",
        fontFamily = AlammnaPlusFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = ToolsTextSecondary,
        modifier = Modifier.padding(horizontal = 2.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CursorStepButton(
          icon = Icons.Rounded.FirstPage,
          label = "البداية",
          keyBg = keyBg,
          borderColor = borderColor,
          modifier = Modifier.weight(1f),
          onTap = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            repeat(10) { onMoveCursor(-10) }
          },
        )

        RepeatableCursorButton(
          icon = Icons.Rounded.KeyboardArrowLeft,
          contentDescription = "تحريك المؤشر لليسار",
          keyBg = keyBg,
          borderColor = ToolsGoldAccent.copy(alpha = 0.55f),
          modifier = Modifier.weight(1.3f),
          onStep = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onMoveCursor(-1)
          },
        )

        RepeatableCursorButton(
          icon = Icons.Rounded.KeyboardArrowRight,
          contentDescription = "تحريك المؤشر لليمين",
          keyBg = keyBg,
          borderColor = ToolsGoldAccent.copy(alpha = 0.55f),
          modifier = Modifier.weight(1.3f),
          onStep = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onMoveCursor(1)
          },
        )

        CursorStepButton(
          icon = Icons.Rounded.LastPage,
          label = "النهاية",
          keyBg = keyBg,
          borderColor = borderColor,
          modifier = Modifier.weight(1f),
          onTap = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            repeat(10) { onMoveCursor(10) }
          },
        )
      }

      Spacer(modifier = Modifier.height(2.dp))
    }
  }
}

@Composable
private fun ToolActionTile(
  label: String,
  icon: ImageVector,
  keyBg: Color,
  borderColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentIcon: Boolean = false,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(targetValue = if (pressed) 0.94f else 1f, label = "toolScale")

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (pressed) ToolsGoldAccent.copy(alpha = 0.14f) else keyBg,
    border = BorderStroke(1.dp, if (pressed) ToolsGoldAccent else borderColor),
    modifier =
      modifier
        .height(74.dp)
        .scale(scale)
        .clip(RoundedCornerShape(14.dp))
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        ),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (accentIcon || pressed) ToolsGoldAccent else ToolsTextPrimary,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = label,
        fontFamily = AlammnaPlusFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (pressed) ToolsGoldAccent else ToolsTextPrimary,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun CursorStepButton(
  icon: ImageVector,
  label: String,
  keyBg: Color,
  borderColor: Color,
  onTap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(targetValue = if (pressed) 0.94f else 1f, label = "stepScale")

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (pressed) ToolsGoldAccent.copy(alpha = 0.14f) else keyBg,
    border = BorderStroke(1.dp, if (pressed) ToolsGoldAccent else borderColor),
    modifier =
      modifier
        .height(58.dp)
        .scale(scale)
        .clip(RoundedCornerShape(14.dp))
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onTap,
        ),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (pressed) ToolsGoldAccent else ToolsTextSecondary,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        fontFamily = AlammnaPlusFontFamily,
        fontSize = 10.sp,
        color = if (pressed) ToolsGoldAccent else ToolsTextSecondary,
      )
    }
  }
}

@Composable
private fun RepeatableCursorButton(
  icon: ImageVector,
  contentDescription: String,
  keyBg: Color,
  borderColor: Color,
  onStep: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  val currentOnStep by rememberUpdatedState(onStep)
  var isPressed by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(targetValue = if (isPressed) 0.93f else 1f, label = "repeatScale")

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isPressed) ToolsGoldAccent.copy(alpha = 0.18f) else keyBg,
    border = BorderStroke(1.dp, if (isPressed) ToolsGoldAccent else borderColor),
    modifier =
      modifier
        .height(58.dp)
        .scale(scale)
        .clip(RoundedCornerShape(14.dp))
        .pointerInput(Unit) {
          detectTapGestures(
            onPress = {
              isPressed = true
              currentOnStep()
              val repeatJob =
                scope.launch {
                  delay(320L)
                  while (true) {
                    currentOnStep()
                    delay(65L)
                  }
                }
              tryAwaitRelease()
              repeatJob.cancel()
              isPressed = false
            },
          )
        },
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = ToolsGoldAccent,
        modifier = Modifier.size(30.dp),
      )
    }
  }
}
