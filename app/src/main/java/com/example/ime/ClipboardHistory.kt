package com.example.ime

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlammnaPlusFontFamily
import org.json.JSONArray
import org.json.JSONObject

private val GoldAccent = Color(0xFFD6A85F)
private val TextPrimary = Color(0xFFF5F5F5)
private val TextSecondary = Color(0xFFA0A0A0)
private val DividerDark = Color(0xFF303030)

private const val CLIPBOARD_PREFS_NAME = "alammna_clipboard_history"
private const val CLIPBOARD_ITEMS_KEY = "clipboard_items_json"
private const val MAX_CLIPBOARD_ITEMS = 1000

data class ClipboardItem(
  val text: String,
  val isPinned: Boolean = false,
)

class ClipboardHistoryStore(context: Context) {
  private val prefs =
    context.applicationContext.getSharedPreferences(CLIPBOARD_PREFS_NAME, Context.MODE_PRIVATE)

  fun getItems(): List<ClipboardItem> {
    val raw = prefs.getString(CLIPBOARD_ITEMS_KEY, null) ?: return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val text = obj.optString("text", "")
          if (text.isNotBlank()) {
            add(ClipboardItem(text = text, isPinned = obj.optBoolean("isPinned", false)))
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  fun add(text: String) {
    val cleaned = text.trim()
    if (cleaned.isEmpty()) return

    val existing = getItems().toMutableList()
    val previousIndex = existing.indexOfFirst { it.text == cleaned }
    val wasPinned = if (previousIndex >= 0) existing.removeAt(previousIndex).isPinned else false

    val newItem = ClipboardItem(text = cleaned, isPinned = wasPinned)
    if (wasPinned) {
      existing.add(0, newItem)
    } else {
      val firstUnpinned = existing.indexOfFirst { !it.isPinned }.let { if (it < 0) existing.size else it }
      existing.add(firstUnpinned, newItem)
    }

    save(enforceLimit(existing))
  }

  fun remove(text: String) {
    val updated = getItems().filterNot { it.text == text }
    save(updated)
  }

  fun togglePin(text: String) {
    val current = getItems().toMutableList()
    val index = current.indexOfFirst { it.text == text }
    if (index < 0) return

    val toggled = current.removeAt(index).let { it.copy(isPinned = !it.isPinned) }
    if (toggled.isPinned) {
      current.add(0, toggled)
    } else {
      val firstUnpinned = current.indexOfFirst { !it.isPinned }.let { if (it < 0) current.size else it }
      current.add(firstUnpinned, toggled)
    }

    save(enforceLimit(current))
  }

  fun clearUnpinned() {
    save(getItems().filter { it.isPinned })
  }

  fun clearAll() {
    prefs.edit().remove(CLIPBOARD_ITEMS_KEY).apply()
  }

  private fun enforceLimit(items: List<ClipboardItem>): List<ClipboardItem> {
    if (items.size <= MAX_CLIPBOARD_ITEMS) return items
    val pinned = items.filter { it.isPinned }.take(MAX_CLIPBOARD_ITEMS)
    val remainingSlots = (MAX_CLIPBOARD_ITEMS - pinned.size).coerceAtLeast(0)
    val unpinned = items.filterNot { it.isPinned }.take(remainingSlots)
    return pinned + unpinned
  }

  private fun save(items: List<ClipboardItem>) {
    val array = JSONArray()
    items.forEach { item ->
      array.put(
        JSONObject().apply {
          put("text", item.text)
          put("isPinned", item.isPinned)
        },
      )
    }
    prefs.edit().putString(CLIPBOARD_ITEMS_KEY, array.toString()).apply()
  }
}

@Composable
fun ClipboardHistoryPanel(
  items: List<ClipboardItem>,
  containerBg: Color,
  keyBg: Color,
  borderColor: Color,
  onSelect: (String) -> Unit,
  onDelete: (String) -> Unit,
  onTogglePin: (String) -> Unit,
  onClearAll: () -> Unit,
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
          imageVector = Icons.Rounded.ContentPaste,
          contentDescription = null,
          tint = GoldAccent,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "الحافظة",
          fontFamily = AlammnaPlusFontFamily,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary,
        )
        if (items.isNotEmpty()) {
          Surface(
            shape = CircleShape,
            color = GoldAccent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
          ) {
            Text(
              text = items.size.toString(),
              fontFamily = AlammnaPlusFontFamily,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = GoldAccent,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (items.isNotEmpty()) {
          Surface(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onClearAll()
            },
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, DividerDark),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = "مسح الكل",
                tint = TextSecondary,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "مسح الكل",
                fontFamily = AlammnaPlusFontFamily,
                fontSize = 11.sp,
                color = TextSecondary,
              )
            }
          }
        }

        IconButton(
          onClick = onClose,
          modifier = Modifier.size(34.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "إغلاق",
            tint = TextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    // Divider
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(DividerDark),
    )

    // Body
    if (items.isEmpty()) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().height(232.dp).padding(horizontal = 24.dp),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = keyBg,
            border = BorderStroke(1.dp, DividerDark),
            modifier = Modifier.size(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Icon(
                imageVector = Icons.Rounded.ContentPaste,
                contentDescription = null,
                tint = GoldAccent.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Text(
            text = "لا توجد عناصر محفوظة",
            fontFamily = AlammnaPlusFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
          )
          Text(
            text = "النصوص التي تنسخها ستظهر هنا لسهولة اللصق والتثبيت",
            fontFamily = AlammnaPlusFontFamily,
            fontSize = 11.sp,
            color = TextSecondary,
          )
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().height(232.dp),
      ) {
        items(items = items, key = { it.text }) { item ->
          ClipboardItemCard(
            item = item,
            keyBg = keyBg,
            borderColor = borderColor,
            onSelect = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelect(item.text)
            },
            onTogglePin = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onTogglePin(item.text)
            },
            onDelete = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onDelete(item.text)
            },
          )
        }
      }
    }
  }
}

@Composable
private fun ClipboardItemCard(
  item: ClipboardItem,
  keyBg: Color,
  borderColor: Color,
  onSelect: () -> Unit,
  onTogglePin: () -> Unit,
  onDelete: () -> Unit,
) {
  val cardBorder = if (item.isPinned) GoldAccent.copy(alpha = 0.75f) else borderColor

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = keyBg,
    border = BorderStroke(1.dp, cardBorder),
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onSelect),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (item.isPinned) {
        Box(
          modifier =
            Modifier
              .width(3.dp)
              .height(28.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(GoldAccent),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }

      Text(
        text = item.text,
        fontFamily = AlammnaPlusFontFamily,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      Spacer(modifier = Modifier.width(6.dp))

      IconButton(
        onClick = onTogglePin,
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = if (item.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
          contentDescription = if (item.isPinned) "إلغاء التثبيت" else "تثبيت",
          tint = if (item.isPinned) GoldAccent else TextSecondary,
          modifier = Modifier.size(17.dp),
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "حذف",
          tint = TextSecondary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
