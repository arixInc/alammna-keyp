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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlammnaPlusFontFamily

// Black & Champagne Gold palette
private val PickerBlack = Color(0xFF010101)
private val PickerSurface = Color(0xFF1B1B1B)
private val PickerGold = Color(0xFFD6A85F)
private val PickerGoldSoft = Color(0x28D6A85F)
private val PickerGoldBorder = Color(0x66D6A85F)
private val PickerTextPrimary = Color(0xFFF5F5F5)
private val PickerTextMuted = Color(0xFFA0A0A0)
private val PickerDivider = Color(0xFF303030)

private data class EmojiCategory(
  val id: String,
  val label: String,
  val icon: ImageVector? = null,
  val textBadge: String? = null,
  val isKaomoji: Boolean = false,
  val isDecorative: Boolean = false,
  val items: List<String>,
)

private data class QuickFilterChip(
  val id: String,
  val label: String,
  val icon: String,
  val isKaomoji: Boolean = false,
  val items: List<String>,
)

private val QUICK_FILTERS: List<QuickFilterChip> =
  listOf(
    QuickFilterChip(
      id = "laugh",
      label = "ضحك",
      icon = "😂",
      items =
        listOf(
          "😂", "🤣", "😆", "😄", "😁", "😅", "😹", "🤭", "😝", "😜",
          "🤪", "🙃", "😊", "😎", "🥳", "🤡", "😏", "💀", "😭", "🥹",
          "😀", "😃", "🙂", "😌", "😋", "😛", "🤩", "🫶", "👏", "🔥",
        ),
    ),
    QuickFilterChip(
      id = "love",
      label = "حب",
      icon = "❤️",
      items =
        listOf(
          "❤️", "🩷", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎",
          "❤️‍🔥", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "❣️", "💟",
          "😍", "🥰", "😘", "🫶", "🫂", "💋", "🌹", "🌷", "💐", "✨",
        ),
    ),
    QuickFilterChip(
      id = "dua",
      label = "دعاء",
      icon = "🤲",
      items =
        listOf(
          "🤲", "🙏", "🕌", "🕋", "🌙", "☪️", "📿", "🤍", "💚", "🕊️",
          "﷽", "ﷺ", "ﷻ", "﴿", "﴾", "🌟", "✨", "⭐", "🕯️", "🌹",
          "💛", "🫶", "🌸", "🌺", "☀️", "🌈", "✦", "✧", "❖", "«", "»",
        ),
    ),
    QuickFilterChip(
      id = "congrats",
      label = "تهاني",
      icon = "🎉",
      items =
        listOf(
          "🎉", "🎊", "🥳", "🍾", "🥂", "🎈", "🎁", "🎀", "🏆", "🥇",
          "🥈", "🥉", "👑", "💎", "⭐", "🌟", "✨", "💫", "👏", "🙌",
          "💐", "🌹", "🌸", "🎂", "🍰", "❤️", "💖", "💯", "🚀", "🎯",
        ),
    ),
    QuickFilterChip(
      id = "fire",
      label = "نار",
      icon = "🔥",
      items =
        listOf(
          "🔥", "⚡", "💥", "💯", "🚀", "⭐", "🌟", "✨", "👑", "💎",
          "🏆", "🎯", "😎", "🤩", "💪", "🫡", "🙌", "👏", "❤️‍🔥", "🦁",
          "🦅", "💣", "⚔️", "🛡️", "🎵", "🎶", "📣", "🔔", "🥇", "✦",
        ),
    ),
    QuickFilterChip(
      id = "decor",
      label = "زخرفة",
      icon = "✦",
      items =
        listOf(
          "﷽", "ﷺ", "ﷻ", "﴿", "﴾", "«", "»", "•", "✦", "✧",
          "❖", "◈", "◇", "◆", "★", "☆", "✪", "✩", "✿", "❀",
          "❁", "❃", "❋", "❊", "♡", "♥", "❥", "❣", "⚜️", "☾",
          "☽", "─", "━", "│", "▪", "▫", "▸", "◂", "➤", "➜",
        ),
    ),
    QuickFilterChip(
      id = "kaomoji_quick",
      label = "كاوموجي",
      icon = "ツ",
      isKaomoji = true,
      items =
        listOf(
          "(◕‿◕)", "¯\\_(ツ)_/¯", "(っ˘̩╭╮˘̩)っ", "(｡◕‿◕｡)",
          "(✿◠‿◠)", "(*≧ω≦)", "(づ｡◕‿‿◕｡)づ", "(¬‿¬)",
          "(╥﹏╥)", "(๑˃ᴗ˂)ﻭ", "ヽ(>∀<☆)ノ", "ಠ_ಠ",
        ),
    ),
  )

private val EMOJI_CATEGORIES: List<EmojiCategory> =
  listOf(
    EmojiCategory(
      id = "smileys",
      label = "وجوه وأشخاص",
      icon = Icons.Filled.EmojiEmotions,
      items =
        listOf(
          "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "🙃",
          "😉", "😊", "😇", "🥰", "😍", "🤩", "😘", "😗", "😚", "😙",
          "🥲", "😋", "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🫢",
          "🫣", "🤫", "🤔", "🫡", "🤐", "🤨", "😐", "😑", "😶", "🫥",
          "😏", "😒", "🙄", "😬", "😮‍💨", "🤥", "😌", "😔", "😪", "🤤",
          "😴", "😷", "🤒", "🤕", "🤢", "🤮", "🤧", "🥵", "🥶", "🥴",
          "😵", "😵‍💫", "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐", "😕",
          "🫤", "😟", "🙁", "☹️", "😮", "😯", "😲", "😳", "🥺", "🥹",
          "😦", "😧", "😨", "😰", "😥", "😢", "😭", "😱", "😖", "😣",
          "😞", "😓", "😩", "😫", "🥱", "😤", "😡", "😠", "🤬", "😈",
          "👿", "💀", "☠️", "💩", "🤡", "👻", "👽", "👾", "🤖", "😺",
          "😸", "😹", "😻", "😼", "😽", "🙀", "😿", "😾", "👶", "🧒",
          "👦", "👧", "🧑", "👨", "👩", "🧔", "🧕", "👳", "👮", "👷",
          "👸", "🤴", "🧑‍💻", "🧑‍🎓", "🧑‍⚕️", "🧑‍🚀", "🧑‍🎨", "💃", "🕺", "🏃",
        ),
    ),
    EmojiCategory(
      id = "hearts",
      label = "قلوب وإيماءات",
      icon = Icons.Filled.Favorite,
      items =
        listOf(
          "❤️", "🩷", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎",
          "💔", "❤️‍🔥", "❤️‍🩹", "❣️", "💕", "💞", "💓", "💗", "💖", "💘",
          "💝", "💟", "💌", "💋", "💯", "💢", "💥", "💫", "💦", "💨",
          "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘",
          "🤙", "👈", "👉", "👆", "👇", "☝️", "✋", "🤚", "🖐️", "🖖",
          "👋", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅",
          "💪", "🦾", "🫂", "🫵", "🫱", "🫲", "🫳", "🫴", "🫡", "🥹",
          "🔥", "✨", "🌟", "⭐", "🎉", "🎊", "💐", "🌹", "💍", "👑",
        ),
    ),
    EmojiCategory(
      id = "islamic",
      label = "إسلامي وزخرفة وأعلام",
      icon = Icons.Filled.Star,
      isDecorative = true,
      items =
        listOf(
          "﷽", "ﷺ", "ﷻ", "﴿", "﴾", "«", "»", "•", "✦", "✧",
          "❖", "◈", "◇", "◆", "★", "☆", "✪", "✩", "✿", "❀",
          "❁", "❃", "❋", "❊", "♡", "♥", "❥", "❣", "☾", "☽",
          "🕌", "🕋", "🌙", "☪️", "🤲", "📿", "🕯️", "⚜️", "👑",
          "💎", "✨", "🌟", "⭐", "🏆", "🥇", "🥈", "🥉", "🎖️", "🎗️",
          "✅", "☑️", "✔️", "❌", "⭕", "❗", "❓", "‼️", "⁉️", "⚠️",
          "⚡", "🔥", "💧", "❄️", "☀️", "🌈", "🎵", "🎶", "🔔", "🔕",
          "📌", "📍", "🔗", "📎", "🔒", "🔓", "🔑", "🛡️", "🚀", "🎯",
          "─", "━", "│", "▪", "▫", "▸", "◂", "➤", "➜", "❖",
          "🇮🇶", "🇸🇦", "🇪🇬", "🇦🇪", "🇯🇴", "🇸🇾", "🇱🇧", "🇵🇸", "🇰🇼", "🇶🇦",
          "🇧🇭", "🇴🇲", "🇾🇪", "🇲🇦", "🇩🇿", "🇹🇳", "🇱🇾", "🇸🇩", "🇲🇷", "🇸🇴",
          "🇹🇷", "🇺🇸", "🇬🇧", "🇫🇷", "🇩🇪", "🇪🇸", "🇮🇹", "🇯🇵", "🇰🇷", "🇨🇳",
        ).distinct(),
    ),
    EmojiCategory(
      id = "nature",
      label = "حيوانات وطبيعة",
      icon = Icons.Filled.Pets,
      items =
        listOf(
          "🐱", "🐶", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯",
          "🦁", "🐮", "🐷", "🐸", "🐵", "🙈", "🙉", "🙊", "🐴", "🦄",
          "🦓", "🦌", "🐺", "🐗", "🦅", "🦉", "🦚", "🦜", "🕊️", "🦢",
          "🦩", "🦆", "🐧", "🦋", "🐝", "🐞", "🐢", "🐬", "🐳", "🦈",
          "🐙", "🐠", "🐡", "🌹", "🥀", "🌺", "🌸", "🌼", "🌻", "🌷",
          "💐", "🪷", "🌿", "☘️", "🍀", "🍁", "🍂", "🍃", "🌴", "🌵",
          "🌲", "🌳", "🌾", "🌍", "🌎", "🌏", "🌙", "🌑", "🌕", "☀️",
          "🌤️", "⛅", "🌥️", "☁️", "🌧️", "⛈️", "🌩️", "❄️", "☃️", "🌊",
        ),
    ),
    EmojiCategory(
      id = "food",
      label = "طعام وشراب",
      icon = Icons.Filled.Fastfood,
      items =
        listOf(
          "☕", "🍵", "🧋", "🥤", "🧃", "🧊", "🥛", "🫖", "🍯", "🍰",
          "🎂", "🧁", "🥧", "🍫", "🍬", "🍭", "🍩", "🍪", "🥐", "🥖",
          "🍞", "🥨", "🧀", "🥚", "🍳", "🥞", "🧇", "🍕", "🍔", "🍟",
          "🌭", "🥪", "🌮", "🌯", "🥙", "🧆", "🍗", "🍖", "🥩", "🥗",
          "🍝", "🍜", "🍲", "🍛", "🍣", "🍤", "🍚", "🍿", "🍎", "🍏",
          "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐", "🍒", "🍑", "🥭",
          "🍍", "🥥", "🥝", "🍅", "🥑", "🥦", "🥒", "🌶️", "🌽", "🥕",
        ),
    ),
    EmojiCategory(
      id = "objects",
      label = "أنشطة وأشياء",
      icon = Icons.Filled.Work,
      items =
        listOf(
          "⚽", "🏀", "🏈", "⚾", "🎾", "🏐", "🎱", "🏓", "🥊", "🥋",
          "🎮", "🕹️", "🎲", "♟️", "🧩", "🎯", "🎳", "🎬", "🎨", "🎭",
          "🎤", "🎧", "🎼", "🎹", "🥁", "🎸", "📱", "📲", "💻", "🖥️",
          "⌨️", "🖱️", "📷", "📸", "📹", "📺", "⌚", "⏰", "💡", "🔦",
          "🔋", "🔌", "💾", "📂", "📁", "📄", "📝", "✏️", "🖊️", "📚",
          "📖", "🎓", "💼", "💰", "💵", "💳", "🪙", "🎁", "🎈", "🎀",
          "🛒", "🛍️", "🏠", "🏢", "🕌", "🚗", "🚕", "🚙", "🚌", "✈️",
          "🚀", "🛸", "⛵", "🛠️", "⚙️", "🔧", "🔨", "🧲", "🧪", "🩺",
        ),
    ),
    EmojiCategory(
      id = "kaomoji",
      label = "كاوموجي",
      textBadge = "ツ",
      isKaomoji = true,
      items =
        listOf(
          "(◕‿◕)",
          "¯\\_(ツ)_/¯",
          "(っ˘̩╭╮˘̩)っ",
          "(｡◕‿◕｡)",
          "(✿◠‿◠)",
          "(*≧ω≦)",
          "(づ｡◕‿‿◕｡)づ",
          "(¬‿¬)",
          "(╥﹏╥)",
          "(๑˃ᴗ˂)ﻭ",
          "ヽ(>∀<☆)ノ",
          "ಠ_ಠ",
          "(╯°□°）╯︵ ┻━┻",
          "┬─┬ノ( º _ ºノ)",
          "(ง'̀-'́)ง",
          "(⊙_☉)",
          "(´• ω •`)",
          "(っ˘ω˘ς )",
          "(^_−)−☆",
          "(づ￣ ³￣)づ",
          "(≧◡≦)",
          "(；一_一)",
          "( •̀ ω •́ )✧",
          "(｡•̀ᴗ-)✧",
          "(つ✧ω✧)つ",
          "(´｡• ᵕ •｡`)",
          "(ಥ_ಥ)",
          "(ノಠ益ಠ)ノ",
          "ᕕ( ᐛ )ᕗ",
          "(¬_¬)",
          "ʕ•ᴥ•ʔ",
          "(=^･ω･^=)",
          "(*￣3￣)╭",
          "(o^▽^o)",
          "(๑•̀ㅂ•́)و✧",
          "(´;︵;`)",
          "(｡♥‿♥｡)",
          "(˘︶˘).｡*♡",
          "(っ´▽`)っ",
          "ヾ(＠⌒ー⌒＠)ノ",
          "(´･ω･`)",
          "(°ロ°) !",
          "＼(＾▽＾)／",
          "(╯︵╰,)",
          "(￣ω￣;)",
          "(*^‿^*)",
          "(・_・;)",
          "(ง •̀_•́)ง",
          "(人´∀`)",
          "✧*｡٩(ˊᗜˋ*)و✧*｡",
          "♡( ◡‿◡ )",
          "~(˘▾˘~)",
          "(^o^)／",
          "(¬‿¬)✧",
        ),
    ),
  )

private const val RECENT_PREFS = "alammna_recent_emojis"
private const val RECENT_KEY = "recent_list"
private const val RECENT_SEP = "\u001F"
private const val MAX_RECENTS = 36

private val DEFAULT_RECENTS =
  listOf(
    "😂", "❤️", "👍", "🙏", "😊", "🔥", "✨", "🥰", "😭", "😍",
    "🌹", "🤝", "💯", "👌", "🌙", "🕌", "🤲", "🎉", "﷽", "ﷺ",
    "✦", "👑", "🤍", "🖤",
  )

private fun loadRecentEmojis(context: Context): List<String> {
  val raw = context.getSharedPreferences(RECENT_PREFS, Context.MODE_PRIVATE).getString(RECENT_KEY, "")
  if (raw.isNullOrBlank()) {
    return DEFAULT_RECENTS
  }
  val delimiter = if (raw.contains(RECENT_SEP)) RECENT_SEP else ","
  return raw.split(delimiter).filter { it.isNotEmpty() }.distinct().take(MAX_RECENTS)
}

private fun saveRecentEmoji(context: Context, emoji: String): List<String> {
  val current = loadRecentEmojis(context).toMutableList()
  current.remove(emoji)
  current.add(0, emoji)
  val trimmed = current.take(MAX_RECENTS)
  context.getSharedPreferences(RECENT_PREFS, Context.MODE_PRIVATE)
    .edit()
    .putString(RECENT_KEY, trimmed.joinToString(RECENT_SEP))
    .apply()
  return trimmed
}

@Composable
fun EmojiPickerPanel(
  containerBg: Color,
  keyBg: Color,
  borderColor: Color,
  isArabicReturn: Boolean,
  onEmojiSelected: (String) -> Unit,
  onBackspace: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var recents by remember { mutableStateOf(loadRecentEmojis(context)) }
  // 0 = recent, 1..EMOJI_CATEGORIES.size = categories
  var selectedTab by remember { mutableIntStateOf(1) }
  var activeFilterId by remember { mutableStateOf<String?>(null) }

  val activeFilter =
    remember(activeFilterId) {
      activeFilterId?.let { id -> QUICK_FILTERS.firstOrNull { it.id == id } }
    }
  val activeCategory =
    remember(selectedTab) {
      if (selectedTab in 1..EMOJI_CATEGORIES.size) EMOJI_CATEGORIES[selectedTab - 1] else null
    }

  val displayedItems =
    remember(activeFilter, selectedTab, recents) {
      when {
        activeFilter != null -> activeFilter.items
        selectedTab == 0 -> recents
        activeCategory != null -> activeCategory.items
        else -> emptyList()
      }
    }

  val isKaomojiView =
    activeFilter?.isKaomoji == true || (activeFilter == null && activeCategory?.isKaomoji == true)
  val isDecorativeView =
    activeFilter?.id == "decor" ||
      activeFilter?.id == "dua" ||
      (activeFilter == null && activeCategory?.isDecorative == true)
  val scopeKey = activeFilter?.id ?: if (selectedTab == 0) "recent" else (activeCategory?.id ?: "cat")
  val currentTitle =
    activeFilter?.let { "تصفية: ${it.label}" }
      ?: if (selectedTab == 0) "المستخدمة مؤخراً" else (activeCategory?.label ?: "")

  val gridState = rememberLazyGridState()
  LaunchedEffect(scopeKey) {
    gridState.scrollToItem(0)
  }

  val resolvedBg = if (containerBg == Color.Unspecified) PickerBlack else containerBg
  val resolvedKeyBg = if (keyBg == Color.Unspecified) PickerSurface else keyBg
  val resolvedBorder = if (borderColor == Color.Unspecified) PickerDivider else borderColor

  Column(
    modifier = modifier.fillMaxWidth().background(resolvedBg),
  ) {
    // Category tabs bar
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(42.dp)
          .background(resolvedKeyBg)
          .padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      EmojiTabButton(
        icon = Icons.Filled.History,
        textBadge = null,
        contentDescription = "الأخيرة",
        selected = activeFilter == null && selectedTab == 0,
        onClick = {
          activeFilterId = null
          selectedTab = 0
        },
        modifier = Modifier.weight(1f),
      )
      EMOJI_CATEGORIES.forEachIndexed { idx, cat ->
        EmojiTabButton(
          icon = cat.icon,
          textBadge = cat.textBadge,
          contentDescription = cat.label,
          selected = activeFilter == null && selectedTab == idx + 1,
          onClick = {
            activeFilterId = null
            selectedTab = idx + 1
          },
          modifier = Modifier.weight(1f),
        )
      }
    }

    HorizontalDivider(color = PickerDivider, thickness = 0.75.dp)

    // Quick-filter keyword chips row (1-tap instant group switch)
    LazyRow(
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().height(38.dp).background(resolvedBg),
    ) {
      items(QUICK_FILTERS, key = { it.id }) { chip ->
        val selected = activeFilterId == chip.id
        Surface(
          onClick = { activeFilterId = if (selected) null else chip.id },
          shape = RoundedCornerShape(14.dp),
          color = if (selected) PickerGoldSoft else resolvedKeyBg,
          border =
            BorderStroke(
              width = if (selected) 1.dp else 0.75.dp,
              color = if (selected) PickerGold else resolvedBorder,
            ),
          modifier = Modifier.height(28.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = chip.icon,
              fontSize = 12.sp,
              color = if (selected) PickerGold else PickerTextPrimary,
            )
            Text(
              text = chip.label,
              fontFamily = AlammnaPlusFontFamily,
              fontSize = 11.5.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color = if (selected) PickerGold else PickerTextMuted,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Fast LazyVerticalGrid with stable keys and adaptive sizing
    if (displayedItems.isEmpty()) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().height(190.dp),
      ) {
        Text(
          text = "لا توجد رموز حديثة بعد",
          fontFamily = AlammnaPlusFontFamily,
          fontSize = 13.sp,
          color = PickerTextMuted,
        )
      }
    } else {
      LazyVerticalGrid(
        state = gridState,
        columns =
          if (isKaomojiView) GridCells.Fixed(2)
          else GridCells.Adaptive(minSize = 42.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isKaomojiView) 6.dp else 2.dp),
        verticalArrangement = Arrangement.spacedBy(if (isKaomojiView) 6.dp else 2.dp),
        modifier = Modifier.fillMaxWidth().height(190.dp),
      ) {
        itemsIndexed(
          items = displayedItems,
          key = { index, item -> "${scopeKey}_${index}_$item" },
          contentType = { _, _ -> if (isKaomojiView) "kaomoji" else if (isDecorativeView) "symbol" else "emoji" },
        ) { _, item ->
          if (isKaomojiView) {
            Surface(
              onClick = {
                recents = saveRecentEmoji(context, item)
                onEmojiSelected(item)
              },
              shape = RoundedCornerShape(10.dp),
              color = resolvedKeyBg,
              border = BorderStroke(0.75.dp, PickerDivider),
              modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
              ) {
                Text(
                  text = item,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                  color = PickerTextPrimary,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          } else {
            val isCalligraphic = item == "﷽" || item == "ﷺ" || item == "ﷻ"
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier
                  .height(42.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    recents = saveRecentEmoji(context, item)
                    onEmojiSelected(item)
                  },
            ) {
              Text(
                text = item,
                fontSize = if (isCalligraphic) 20.sp else if (isDecorativeView && item.length == 1) 21.sp else 24.sp,
                color = if (isCalligraphic || (isDecorativeView && item in GOLD_SYMBOLS)) PickerGold else PickerTextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }

    HorizontalDivider(color = PickerDivider, thickness = 0.75.dp)

    // Bottom bar: ABC/أبج return + current section label + Backspace
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onClose,
        shape = RoundedCornerShape(12.dp),
        color = resolvedKeyBg,
        border = BorderStroke(1.dp, PickerGoldBorder),
        modifier = Modifier.height(38.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 16.dp),
        ) {
          Text(
            text = if (isArabicReturn) "أبج" else "ABC",
            fontFamily = AlammnaPlusFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = PickerGold,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = currentTitle,
          fontFamily = AlammnaPlusFontFamily,
          style = MaterialTheme.typography.labelMedium,
          color = PickerTextMuted,
          maxLines = 1,
        )
        Box(
          modifier =
            Modifier
              .size(4.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(PickerGold),
        )
        Text(
          text = displayedItems.size.toString(),
          fontSize = 11.sp,
          color = PickerGold,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Surface(
        onClick = onBackspace,
        shape = RoundedCornerShape(12.dp),
        color = resolvedKeyBg,
        border = BorderStroke(1.dp, resolvedBorder),
        modifier = Modifier.width(52.dp).height(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "حذف",
            tint = PickerTextPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

private val GOLD_SYMBOLS: Set<String> =
  setOf("﷽", "ﷺ", "ﷻ", "﴿", "﴾", "✦", "✧", "❖", "◈", "⚜️", "☾", "☽", "★", "✪", "✩")

@Composable
private fun EmojiTabButton(
  icon: ImageVector?,
  textBadge: String?,
  contentDescription: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier =
      modifier
        .height(36.dp)
        .clip(RoundedCornerShape(9.dp))
        .background(if (selected) PickerGoldSoft else Color.Transparent)
        .clickable(onClick = onClick),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (selected) PickerGold else PickerTextMuted,
        modifier = Modifier.size(19.dp),
      )
    } else if (textBadge != null) {
      Text(
        text = textBadge,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = if (selected) PickerGold else PickerTextMuted,
        maxLines = 1,
      )
    }
    if (selected) {
      Box(
        modifier =
          Modifier
            .padding(top = 2.dp)
            .width(16.dp)
            .height(2.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(PickerGold),
      )
    }
  }
}
