package com.example

import com.example.engine.TashkeelEngine
import com.example.engine.TashkeelTextUtils
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class TashkeelEngineTest {

  @Test
  fun matchesHarfBuzzGoldenOutputs() {
    val cases =
      listOf(
        "ذهب الطالب الى المدرسة" to "ذَهَبَ الطَّالِبِ اِلَى الْمَدْرَسَةِ",
        "كتب الولد الدرس" to "كَتَبَ الْوَلَدِ الدَّرْسِ",
        "بسم الله الرحمن الرحيم" to "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
        "لا إله إلا الله" to "لَا إِلَٰهَ إِلَّا اللَّهُ",
        "لأجل الإسلام والآداب" to "لِأَجْلِ الْإِسْلَامِ وَالْآدَابِ",
        "قرأ الطالب كتابا مفيدا" to "قَرَأَ الطَّالِبِ كِتَابًا مُفِيدًا",
        "مؤمن سئل فائز شاطئ" to "مُؤْمِنٍ سُئِلَ فَائِزٍ شَاطِئِ",
        "السلام عليكم ورحمة الله وبركاته" to "اَلسَّلَامُ عَلَيْكُمْ وَرَحْمَةً اللَّٰهِ وَبَرَكَاتُهُ",
        "الحمد لله رب العالمين" to "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
        "عالمنا كيب للتشكيل الفوري" to "عَالَمِنَا كِيبْ لِلتَّشْكِيلِ الْفَوْرِيِّ",
      )

    for ((input, expected) in cases) {
      val actual = engine.tashkeelSentence(input)
      assertEquals("Mismatch for: $input", expected, actual)
    }
  }

  @Test
  fun contextualWordShapingUsesPrecedingWordsAndIsFast() {
    // Warm up JIT
    repeat(10) { engine.tashkeelWordWithContext("ذهب الطالب الى", "المدرسة") }

    val startNs = System.nanoTime()
    val result = engine.tashkeelWordWithContext("ذهب الطالب الى", "المدرسة")
    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0

    assertEquals("الْمَدْرَسَةِ", result)
    assertTrue("Expected < 10 ms shaping time, was ${elapsedMs} ms", elapsedMs < 10.0)
  }

  @Test
  fun preservesMixedLatinDigitsAndPunctuation() {
    val result = engine.tashkeelSentence("مرحبا Android 2026!")
    assertTrue(result.contains("Android"))
    assertTrue(result.contains("2026!"))
    assertTrue(result.any { TashkeelTextUtils.isArabicDiacritic(it) })
  }

  @Test
  fun contextExtractionTakesLastThreePlainWords() {
    val (prefix, current) =
      TashkeelTextUtils.splitTrailingWord("ذَهَبَ الطَّالِبِ اِلَى المدرس")
    assertEquals("المدرس", current)
    val context = TashkeelTextUtils.extractContextWords(prefix, maxWords = 3)
    assertEquals("ذهب الطالب الى", context)
  }

  companion object {
    private lateinit var engine: TashkeelEngine

    @JvmStatic
    @BeforeClass
    fun setup() {
      val candidates =
        listOf(
          File("src/main/assets/TashkeelKitab.ttf"),
          File("app/src/main/assets/TashkeelKitab.ttf"),
        )
      val fontFile =
        candidates.firstOrNull { it.exists() }
          ?: error("TashkeelKitab.ttf not found from ${File(".").absolutePath}")
      engine = fontFile.inputStream().use { TashkeelEngine.fromStream(it) }
    }
  }
}
