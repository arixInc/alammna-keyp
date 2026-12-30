package com.example.ime

import java.util.Locale

enum class KeyboardLayoutMode {
  ARABIC,
  ARABIC_ALT,
  ENGLISH,
  TURKISH,
  SYMBOLS_1,
  SYMBOLS_2,
  EMOJI,
  CLIPBOARD,
  QUICK_TOOLS,
}

enum class KeyboardLanguage {
  ARABIC,
  ENGLISH,
  TURKISH,
}

sealed interface KeyAction {
  data class Text(val value: String, val isArabicWordPart: Boolean = true) : KeyAction

  data object Backspace : KeyAction

  data object Space : KeyAction

  data object Enter : KeyAction

  data object Shift : KeyAction

  data object SwitchLanguage : KeyAction

  data class SwitchLayout(val target: KeyboardLayoutMode) : KeyAction
}

data class KeySpec(
  val label: String,
  val action: KeyAction,
  val weight: Float = 1f,
  val alternates: List<String> = emptyList(),
  val isModifier: Boolean = false,
  val isAccentAction: Boolean = false,
  val subHint: String? = null,
)

data class HarakatKey(
  val mark: String,
  val displayLabel: String,
  val name: String,
)

object KeyboardLayouts {

  val harakatBar: List<HarakatKey> =
    listOf(
      HarakatKey("\u064E", "ـَ", "فتحة"),
      HarakatKey("\u064F", "ـُ", "ضمة"),
      HarakatKey("\u0650", "ـِ", "كسرة"),
      HarakatKey("\u0652", "ـْ", "سكون"),
      HarakatKey("\u0651", "ـّ", "شدة"),
      HarakatKey("\u064B", "ـً", "تنوين فتح"),
      HarakatKey("\u064C", "ـٌ", "تنوين ضم"),
      HarakatKey("\u064D", "ـٍ", "تنوين كسر"),
      HarakatKey("\u0670", "ـٰ", "ألف خنجرية"),
    )

  private fun arKey(
    ch: String,
    alternates: List<String> = emptyList(),
    subHint: String? = null,
    weight: Float = 1f,
  ) =
    KeySpec(
      label = ch,
      action = KeyAction.Text(ch, isArabicWordPart = true),
      weight = weight,
      alternates = alternates,
      subHint = subHint ?: alternates.firstOrNull(),
    )

  private fun enKey(
    ch: String,
    upper: Boolean,
    alternates: List<String> = emptyList(),
    subHint: String? = null,
  ): KeySpec {
    // Locale-stable casing: on Turkish-locale devices "i".uppercase() would
    // otherwise become "İ" and corrupt the English layout.
    val shown = if (upper) ch.uppercase(Locale.ENGLISH) else ch
    val alts = if (upper) alternates.map { enUpper(it) } else alternates
    return KeySpec(
      label = shown,
      action = KeyAction.Text(shown, isArabicWordPart = false),
      alternates = alts,
      subHint = subHint ?: alts.firstOrNull(),
    )
  }

  private fun enUpper(ch: String): String = ch.uppercase(Locale.ENGLISH)

  private fun trKey(
    ch: String,
    upper: Boolean,
    alternates: List<String> = emptyList(),
    subHint: String? = null,
  ): KeySpec {
    val shown = if (upper) enUpper(ch) else ch
    val alts = if (upper) alternates.map { enUpper(it) } else alternates
    return KeySpec(
      label = shown,
      action = KeyAction.Text(shown, isArabicWordPart = false),
      alternates = alts,
      subHint = subHint ?: alts.firstOrNull(),
    )
  }

  private fun symKey(
    ch: String,
    alternates: List<String> = emptyList(),
    weight: Float = 1f,
  ) =
    KeySpec(
      label = ch,
      action = KeyAction.Text(ch, isArabicWordPart = false),
      weight = weight,
      alternates = alternates,
      subHint = alternates.firstOrNull(),
    )

  fun rowsFor(
    mode: KeyboardLayoutMode,
    isLatinUpper: Boolean,
    language: KeyboardLanguage,
    showNumberRow: Boolean = false,
  ): List<List<KeySpec>> {
    val baseRows =
      when (mode) {
        KeyboardLayoutMode.ARABIC -> arabicMainRows()
        KeyboardLayoutMode.ARABIC_ALT -> arabicAltRows()
        KeyboardLayoutMode.ENGLISH -> englishRows(isLatinUpper)
        KeyboardLayoutMode.TURKISH -> turkishRows(isLatinUpper)
        KeyboardLayoutMode.SYMBOLS_1 -> symbols1Rows(language)
        KeyboardLayoutMode.SYMBOLS_2 -> symbols2Rows(language)
        KeyboardLayoutMode.EMOJI,
        KeyboardLayoutMode.CLIPBOARD,
        KeyboardLayoutMode.QUICK_TOOLS -> emptyList()
      }
    val includeDigits =
      showNumberRow &&
        (mode == KeyboardLayoutMode.ARABIC ||
          mode == KeyboardLayoutMode.ARABIC_ALT ||
          mode == KeyboardLayoutMode.ENGLISH ||
          mode == KeyboardLayoutMode.TURKISH)
    return if (includeDigits) {
      listOf(numberRow(isArabic = mode == KeyboardLayoutMode.ARABIC || mode == KeyboardLayoutMode.ARABIC_ALT)) + baseRows
    } else {
      baseRows
    }
  }

  private fun numberRow(isArabic: Boolean): List<KeySpec> {
    val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val arabicDigits = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠")
    val base =
      digits.mapIndexed { idx, d ->
        val ar = arabicDigits[idx]
        KeySpec(
          label = d,
          action = KeyAction.Text(d, isArabicWordPart = false),
          alternates = if (isArabic) listOf(ar) else emptyList(),
          subHint = if (isArabic) ar else null,
        )
      }
    return if (isArabic) {
      base +
        KeySpec(
          label = "؟",
          action = KeyAction.Text("؟", isArabicWordPart = false),
          alternates = listOf("@", "?"),
          subHint = "@",
        )
    } else {
      base
    }
  }

  private fun arabicMainRows(): List<List<KeySpec>> =
    listOf(
      // Row 1 (matches screenshot L -> R)
      listOf(
        arKey("ض", listOf("="), "="),
        arKey("ص", listOf("×"), "×"),
        arKey("ث", listOf("+"), "+"),
        arKey("ق", listOf("ڨ", "٤"), "ڨ"),
        arKey("ف", listOf("ڤ", "٥"), "ڤ"),
        arKey("غ", listOf("٦")),
        arKey("ع", listOf("%", "٧"), "%"),
        arKey("ه", listOf("ة", "٨")),
        arKey("خ", listOf("÷", "٩"), "÷"),
        arKey("ح", listOf("٠")),
        arKey("ج", listOf("چ"), "چ"),
      ),
      // Row 2 (matches screenshot L -> R)
      listOf(
        arKey("ش"),
        arKey("س", listOf("$"), "$"),
        arKey("ي", listOf("ئ", "ى"), "ئ"),
        arKey("ب", listOf("پ"), "پ"),
        arKey("ل", listOf("لا", "لأ", "لإ", "لآ"), "لا"),
        arKey("ا", listOf("أ", "إ", "آ", "ٱ"), "أ"),
        arKey("ت", listOf("#", "ة"), "#"),
        arKey("ن"),
        arKey("م"),
        arKey("ك", listOf("گ"), "گ"),
        arKey("ط", listOf("ظ")),
      ),
      // Row 3 (matches screenshot L -> R)
      listOf(
        arKey("ذ", listOf("*"), "*"),
        arKey("ء"),
        arKey("ؤ"),
        arKey("ر"),
        arKey("ى", listOf("ئ", "ي"), "ئ"),
        arKey("ة", listOf("ه")),
        arKey("و", listOf("ؤ")),
        arKey("ز", listOf("ژ"), "ژ"),
        arKey("ظ", listOf("!"), "!"),
        arKey("د"),
        KeySpec(
          label = "⌫",
          action = KeyAction.Backspace,
          weight = 1.55f,
          isModifier = true,
        ),
      ),
      // Row 4 (matches screenshot L -> R)
      listOf(
        KeySpec(
          label = "@?!",
          action = KeyAction.SwitchLayout(KeyboardLayoutMode.SYMBOLS_2),
          weight = 1.15f,
          isModifier = true,
        ),
        KeySpec(
          label = "123",
          action = KeyAction.SwitchLayout(KeyboardLayoutMode.SYMBOLS_1),
          weight = 1.15f,
          isModifier = true,
        ),
        KeySpec(
          label = "،",
          action = KeyAction.Text("،", isArabicWordPart = false),
          weight = 0.9f,
          alternates = listOf(",", "؛", "؟"),
          subHint = "؛",
        ),
        KeySpec(
          label = "Tashkeel Key",
          action = KeyAction.Space,
          weight = 4.0f,
        ),
        KeySpec(
          label = ".",
          action = KeyAction.Text(".", isArabicWordPart = false),
          weight = 0.95f,
          alternates = listOf("؟", "!", ":", "-", "\""),
          subHint = "؟!",
        ),
        KeySpec(
          label = "↵",
          action = KeyAction.Enter,
          weight = 1.55f,
          isAccentAction = true,
        ),
      ),
    )

  private fun arabicAltRows(): List<List<KeySpec>> =
    listOf(
      listOf(
        arKey("١"),
        arKey("٢"),
        arKey("٣"),
        arKey("٤"),
        arKey("٥"),
        arKey("٦"),
        arKey("٧"),
        arKey("٨"),
        arKey("٩"),
        arKey("٠"),
      ),
      listOf(
        arKey("أ"),
        arKey("إ"),
        arKey("آ"),
        arKey("ٱ"),
        arKey("ؤ"),
        arKey("ئ"),
        arKey("ء"),
        arKey("ة"),
        arKey("ى"),
        arKey("ذ"),
      ),
      listOf(
        KeySpec(
          label = "ا ب",
          action = KeyAction.Shift,
          weight = 1.35f,
          isModifier = true,
        ),
        arKey("لأ"),
        arKey("لإ"),
        arKey("لآ"),
        arKey("لا"),
        arKey("پ"),
        arKey("چ"),
        arKey("ڤ"),
        arKey("گ"),
        KeySpec(
          label = "ـ",
          action = KeyAction.Text("ـ", isArabicWordPart = true),
        ),
        KeySpec(
          label = "⌫",
          action = KeyAction.Backspace,
          weight = 1.35f,
          isModifier = true,
        ),
      ),
      listOf(
        KeySpec(
          label = "١٢٣",
          action = KeyAction.SwitchLayout(KeyboardLayoutMode.SYMBOLS_1),
          weight = 1.25f,
          isModifier = true,
        ),
        KeySpec(
          label = "EN",
          action = KeyAction.SwitchLanguage,
          weight = 1.15f,
          isModifier = true,
        ),
        KeySpec(
          label = "؟",
          action = KeyAction.Text("؟", isArabicWordPart = false),
          weight = 0.9f,
        ),
        KeySpec(
          label = "مسافة",
          action = KeyAction.Space,
          weight = 4.2f,
        ),
        KeySpec(
          label = "!",
          action = KeyAction.Text("!", isArabicWordPart = false),
          weight = 0.9f,
        ),
        KeySpec(
          label = "↵",
          action = KeyAction.Enter,
          weight = 1.6f,
          isAccentAction = true,
        ),
      ),
    )

  private fun englishRows(upper: Boolean): List<List<KeySpec>> =
    listOf(
      listOf(
        enKey("q", upper, listOf("1"), "1"),
        enKey("w", upper, listOf("2"), "2"),
        enKey("e", upper, listOf("3", "é", "è"), "3"),
        enKey("r", upper, listOf("4"), "4"),
        enKey("t", upper, listOf("5"), "5"),
        enKey("y", upper, listOf("6"), "6"),
        enKey("u", upper, listOf("7", "ü", "ú"), "7"),
        enKey("i", upper, listOf("8", "í"), "8"),
        enKey("o", upper, listOf("9", "ó", "ö"), "9"),
        enKey("p", upper, listOf("0"), "0"),
      ),
      listOf(
        enKey("a", upper, listOf("@", "á", "ä")),
        enKey("s", upper, listOf("#", "ß")),
        enKey("d", upper, listOf("$")),
        enKey("f", upper, listOf("&")),
        enKey("g", upper, listOf("-")),
        enKey("h", upper, listOf("+")),
        enKey("j", upper, listOf("(")),
        enKey("k", upper, listOf(")")),
        enKey("l", upper, listOf("/")),
      ),
      listOf(
        KeySpec(
          label = if (upper) "⬆" else "⇧",
          action = KeyAction.Shift,
          weight = 1.4f,
          isModifier = true,
        ),
        enKey("z", upper, listOf("*")),
        enKey("x", upper, listOf("\"")),
        enKey("c", upper, listOf("'", "ç")),
        enKey("v", upper, listOf(":")),
        enKey("b", upper, listOf(";")),
        enKey("n", upper, listOf("!", "ñ")),
        enKey("m", upper, listOf("?")),
        KeySpec(
          label = "⌫",
          action = KeyAction.Backspace,
          weight = 1.4f,
          isModifier = true,
        ),
      ),
      listOf(
        KeySpec(
          label = "?123",
          action = KeyAction.SwitchLayout(KeyboardLayoutMode.SYMBOLS_1),
          weight = 1.25f,
          isModifier = true,
        ),
        KeySpec(
          label = "ع",
          action = KeyAction.SwitchLanguage,
          weight = 1.15f,
          isModifier = true,
        ),
        symKey(",", weight = 0.9f),
        KeySpec(
          label = "alammna keyp",
          action = KeyAction.Space,
          weight = 4.2f,
        ),
        symKey(".", alternates = listOf("!", "?", ":", "-", "_"), weight = 0.9f),
        KeySpec(
          label = "↵",
          action = KeyAction.Enter,
          weight = 1.6f,
          isAccentAction = true,
        ),
      ),
    )

  private fun symbols1Rows(language: KeyboardLanguage): List<List<KeySpec>> {
    val backTarget =
      when (language) {
        KeyboardLanguage.ARABIC -> KeyboardLayoutMode.ARABIC
        KeyboardLanguage.TURKISH -> KeyboardLayoutMode.TURKISH
        else -> KeyboardLayoutMode.ENGLISH
      }
    val backLabel = when (language) {
      KeyboardLanguage.ARABIC -> "أ ب ج"
      KeyboardLanguage.TURKISH -> "ABC (TR)"
      else -> "ABC"
    }
    return listOf(
      listOf(
        symKey("1", listOf("١")),
        symKey("2", listOf("٢")),
        symKey("3", listOf("٣")),
        symKey("4", listOf("٤")),
        symKey("5", listOf("٥")),
        symKey("6", listOf("٦")),
        symKey("7", listOf("٧")),
        symKey("8", listOf("٨")),
        symKey("9", listOf("٩")),
        symKey("0", listOf("٠")),
      ),
      listOf(
        symKey("@"),
        symKey("#"),
        symKey("$", listOf("€", "£", "﷼")),
        symKey("_"),
        symKey("&"),
        symKey("-"),
        symKey("+"),
        symKey("("),
        symKey(")"),
        symKey("/"),
      ),
      listOf(
        KeySpec(
          label = "=\\<",
          action = KeyAction.SwitchLayout(KeyboardLayoutMode.SYMBOLS_2),
          weight = 1.4f,
          isModifier = true,
        ),
        symKey("*"),
        symKey("\""),
        symKey("'"),
        symKey(":"),
        symKey(";"),
        symKey("!"),
        symKey(if (language == KeyboardLanguage.ARABIC) "؟" else "?"),
        KeySpec(
          label = "⌫",
          action = KeyAction.Backspace,
          weight = 1.4f,
          isModifier = true,
        ),
      ),
      listOf(
        KeySpec(
          label = backLabel,
          action = KeyAction.SwitchLayout(backTarget),
          weight = 1.35f,
          isModifier = true,
        ),
        KeySpec(
          label = if (language == KeyboardLanguage.ARABIC) "EN" else "ع",
          action = KeyAction.SwitchLanguage,
          weight = 1.1f,
          isModifier = true,
        ),
        symKey(if (language == KeyboardLanguage.ARABIC) "،" else ",", weight = 0.9f),
        KeySpec(
          label = if (language == KeyboardLanguage.ARABIC) "مسافة" else "space",
          action = KeyAction.Space,
          weight = 4.1f,
        ),
        symKey(".", weight = 0.9f),
        KeySpec(
          label = "↵",
          action = KeyAction.Enter,
          weight = 1.6f,
          isAccentAction = true,
        ),
      ),
    )
  }

  private fun symbols2Rows(language: KeyboardLanguage): List<List<KeySpec>> {
    val backTarget =
      when (language) {
        KeyboardLanguage.ARABIC -> KeyboardLayoutMode.ARABIC
        KeyboardLanguage.TURKISH -> KeyboardLayoutMode.TURKISH
        else -> KeyboardLayoutMode.ENGLISH
      }
    val backLabel = when (language) {
      KeyboardLanguage.ARABIC -> "أ ب ج"
      KeyboardLanguage.TURKISH -> "ABC (TR)"
      else -> "ABC"
    }
    return listOf(
      listOf(
        symKey("~"),
        symKey("`"),
        symKey("|"),
        symKey("•"),
        symKey("√"),
        symKey("π"),
        symKey("÷"),
        symKey("×"),
        symKey("«"),
        symKey("»"),
      ),
      listOf(
        symKey("£"),
        symKey("¢"),
        symKey("€"),
        symKey("¥"),
        symKey("^"),
        symKey("°"),
        symKey("="),
        symKey("{"),
        symKey("}"),
        symKey("\\"),
      ),
      listOf(
        KeySpec(
          label = "123",
          action = KeyAction.SwitchLayout(KeyboardLayoutMode.SYMBOLS_1),
          weight = 1.4f,
          isModifier = true,
        ),
        symKey("%"),
        symKey("©"),
        symKey("®"),
        symKey("™"),
        symKey("✓"),
        symKey("["),
        symKey("]"),
        KeySpec(
          label = "⌫",
          action = KeyAction.Backspace,
          weight = 1.4f,
          isModifier = true,
        ),
      ),
      listOf(
        KeySpec(
          label = backLabel,
          action = KeyAction.SwitchLayout(backTarget),
          weight = 1.35f,
          isModifier = true,
        ),
        KeySpec(
          label = when (language) {
            KeyboardLanguage.ARABIC -> "EN"
            KeyboardLanguage.TURKISH -> "ع"
            else -> "ع"
          },
          action = KeyAction.SwitchLanguage,
          weight = 1.1f,
          isModifier = true,
        ),
        symKey("<", weight = 0.9f),
        KeySpec(
          label = if (language == KeyboardLanguage.ARABIC) "مسافة" else "space",
          action = KeyAction.Space,
          weight = 4.1f,
        ),
        symKey(">", weight = 0.9f),
        KeySpec(
          label = "↵",
          action = KeyAction.Enter,
          weight = 1.6f,
          isAccentAction = true,
        ),
      ),
    )
  }

  /** Turkish-Q keyboard (standard Turkish Android layout). */
  private fun turkishRows(upper: Boolean): List<List<KeySpec>> =
    listOf(
      listOf(
        trKey("q", upper, listOf("1"), "1"),
        trKey("w", upper, listOf("2"), "2"),
        trKey("e", upper, listOf("3", "€"), "3"),
        trKey("r", upper, listOf("4"), "4"),
        trKey("t", upper, listOf("5", "₺"), "5"),
        trKey("y", upper, listOf("6"), "6"),
        trKey("u", upper, listOf("7", "ü", "û"), "7"),
        trKey("ı", upper, listOf("8", "i", "î"), "8"),
        trKey("o", upper, listOf("9", "ö", "ô"), "9"),
        trKey("p", upper, listOf("0"), "0"),
      ),
      listOf(
        trKey("a", upper, listOf("@", "â", "ä")),
        trKey("s", upper, listOf("#", "ş")),
        trKey("d", upper, listOf("$")),
        trKey("f", upper, listOf("&")),
        trKey("g", upper, listOf("-", "ğ")),
        trKey("h", upper, listOf("+")),
        trKey("j", upper, listOf("(")),
        trKey("k", upper, listOf(")")),
        trKey("l", upper, listOf("/")),
      ),
      listOf(
        KeySpec(
          label = if (upper) "⬆" else "⇧",
          action = KeyAction.Shift,
          weight = 1.4f,
          isModifier = true,
        ),
        trKey("z", upper, listOf("*")),
        trKey("x", upper, listOf("\"")),
        trKey("c", upper, listOf("'", "ç")),
        trKey("v", upper, listOf(":")),
        trKey("b", upper, listOf(";")),
        trKey("n", upper, listOf("!")),
        trKey("m", upper, listOf("?")),
        KeySpec(
          label = "⌫",
          action = KeyAction.Backspace,
          weight = 1.4f,
          isModifier = true,
        ),
      ),
      listOf(
        KeySpec(
          label = "?123",
          action = KeyAction.SwitchLayout(KeyboardLayoutMode.SYMBOLS_1),
          weight = 1.25f,
          isModifier = true,
        ),
        KeySpec(
          label = "ع",
          action = KeyAction.SwitchLanguage,
          weight = 1.15f,
          isModifier = true,
        ),
        symKey(",", weight = 0.9f),
        KeySpec(
          label = "boşluk",
          action = KeyAction.Space,
          weight = 4.2f,
        ),
        symKey(".", alternates = listOf("!", "?", ":", "-", "_"), weight = 0.9f),
        KeySpec(
          label = "↵",
          action = KeyAction.Enter,
          weight = 1.6f,
          isAccentAction = true,
        ),
      ),
    )
}
