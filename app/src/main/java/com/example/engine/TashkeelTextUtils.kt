package com.example.engine

import java.text.Normalizer

object TashkeelTextUtils {
  private val ARABIC_DIACRITICS_REGEX =
    Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E4\u06E7\u06E8\u06EA-\u06ED]")

  fun isArabicDiacritic(ch: Char): Boolean {
    val code = ch.code
    return code in 0x064B..0x065F ||
      code == 0x0670 ||
      code in 0x0610..0x061A ||
      code in 0x06D6..0x06DC ||
      code in 0x06DF..0x06E4 ||
      code == 0x06E7 ||
      code == 0x06E8 ||
      code in 0x06EA..0x06ED
  }

  fun isArabicLetter(ch: Char): Boolean {
    val code = ch.code
    return (code in 0x0621..0x063A) ||
      (code in 0x0640..0x064A) ||
      (code in 0x066E..0x066F) ||
      (code in 0x0671..0x06D3) ||
      code == 0x06D5
  }

  fun isArabicLetterOrDiacritic(ch: Char): Boolean =
    isArabicLetter(ch) || isArabicDiacritic(ch)

  fun stripDiacritics(text: String): String =
    ARABIC_DIACRITICS_REGEX.replace(text, "")

  fun normalizeNfc(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFC)

  /**
   * Extracts up to [maxWords] preceding Arabic words from [textBeforeCurrentWord]
   * as plain (unvocalized) space-separated context for GSUB contextual shaping.
   */
  fun extractContextWords(textBeforeCurrentWord: CharSequence, maxWords: Int = 3): String {
    if (textBeforeCurrentWord.isEmpty()) return ""
    val raw = textBeforeCurrentWord.toString()
    val tokens = raw.trimEnd().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return ""
    val recent = tokens.takeLast(maxWords).map { stripDiacritics(it) }.filter { it.isNotEmpty() }
    return recent.joinToString(" ")
  }

  /**
   * Splits [textBeforeCursor] into (contextBeforeCurrentWord, currentWord).
   * Returns empty currentWord if cursor immediately follows whitespace or punctuation.
   */
  fun splitTrailingWord(textBeforeCursor: CharSequence): Pair<String, String> {
    if (textBeforeCursor.isEmpty()) return "" to ""
    var idx = textBeforeCursor.length
    while (idx > 0 && isArabicLetterOrDiacritic(textBeforeCursor[idx - 1])) {
      idx--
    }
    val prefix = textBeforeCursor.subSequence(0, idx).toString()
    val currentWord = textBeforeCursor.subSequence(idx, textBeforeCursor.length).toString()
    return prefix to currentWord
  }
}
