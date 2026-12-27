package com.example.data

enum class TashkeelMode {
  INSTANT_PER_CHAR,
  ON_SPACE_COMPLETION,
}

enum class KeyboardHeightPreset(val heightDp: Int, val labelAr: String) {
  COMPACT(44, "مضغوط"),
  STANDARD(49, "قياسي"),
  TALL(55, "كبير"),
}

enum class KeyRadiusPreset(val radiusDp: Int, val labelAr: String) {
  SHARP(5, "حاد"),
  ROUNDED(9, "ناعم"),
  PILL(15, "دائري"),
}

enum class KeyFontSizePreset(val sizeSp: Int, val labelAr: String) {
  SMALL(17, "صغير"),
  MEDIUM(20, "متوسط"),
  LARGE(23, "كبير"),
}

enum class KeyboardSurfaceStyle(val labelAr: String) {
  CLASSIC_GOLD("الذهبي الفاخر"),
  PURE_AMOLED("أسود خالص"),
  WARM_DARK("داكن دافئ"),
}

enum class HapticStrength(val durationMs: Long, val labelAr: String) {
  LIGHT(8L, "خفيف"),
  MEDIUM(15L, "متوسط"),
  STRONG(28L, "قوي"),
}

data class KeyboardSettings(
  val autoTashkeelEnabled: Boolean = true,
  val tashkeelMode: TashkeelMode = TashkeelMode.INSTANT_PER_CHAR,
  val showSuggestions: Boolean = true,
  val showHarakatBar: Boolean = false,
  val hapticFeedbackEnabled: Boolean = true,
  val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
  val soundFeedbackEnabled: Boolean = true,
  val keyPreviewPopupEnabled: Boolean = true,
  val spacebarCursorControl: Boolean = true,
  val autoCapitalizeEnglish: Boolean = true,
  val doubleSpacePeriod: Boolean = true,
  val showNumberRow: Boolean = true,
  val showKeyBorders: Boolean = true,
  val keyHeightPreset: KeyboardHeightPreset = KeyboardHeightPreset.STANDARD,
  val keyRadiusPreset: KeyRadiusPreset = KeyRadiusPreset.PILL,
  val keyFontSizePreset: KeyFontSizePreset = KeyFontSizePreset.MEDIUM,
  val surfaceStyle: KeyboardSurfaceStyle = KeyboardSurfaceStyle.CLASSIC_GOLD,
)
