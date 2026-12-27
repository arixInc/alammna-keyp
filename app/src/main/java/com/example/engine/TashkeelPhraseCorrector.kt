package com.example.engine

/**
 * Lightweight, zero-regex-hot-path phrase & single-word vocalization corrector layered on top of
 * [TashkeelEngine]'s OpenType GSUB shaper.
 *
 * Fixes common GSUB limitations:
 * 1. Removes spurious leading fatha on alif-lam (`اَلسَّلَامُ` -> `السَّلَامُ`) and normalizes
 *    dagger alif inside Lafz al-Jalalah (`اللَّٰهِ` -> `اللَّهِ`).
 * 2. Applies exact MSA vocalization to 110+ high-frequency everyday Arabic phrases and bigrams
 *    using hamza-normalized (`أ/إ/آ/ٱ` -> `ا`) lookup.
 * 3. Overrides high-frequency single words that the GSUB font often mis-cases out of context.
 */
object TashkeelPhraseCorrector {

  private const val MAX_PHRASE_WORDS = 6

  private val RAW_PHRASES: List<Pair<String, String>> = listOf(
    // Greetings & replies
    "السلام عليكم ورحمة الله وبركاته" to "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ",
    "وعليكم السلام ورحمة الله وبركاته" to "وَعَلَيْكُمُ السَّلَامُ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ",
    "السلام عليكم ورحمة الله" to "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ",
    "وعليكم السلام ورحمة الله" to "وَعَلَيْكُمُ السَّلَامُ وَرَحْمَةُ اللَّهِ",
    "السلام عليكم" to "السَّلَامُ عَلَيْكُمْ",
    "وعليكم السلام" to "وَعَلَيْكُمُ السَّلَامُ",
    "صباح الخير" to "صَبَاحُ الْخَيْرِ",
    "صباح النور" to "صَبَاحُ النُّورِ",
    "صباح الورد" to "صَبَاحُ الْوَرْدِ",
    "مساء الخير" to "مَسَاءُ الْخَيْرِ",
    "مساء النور" to "مَسَاءُ النُّورِ",
    "مساء الورد" to "مَسَاءُ الْوَرْدِ",
    "تصبح على خير" to "تُصْبِحُ عَلَى خَيْرٍ",
    "وأنت من أهله" to "وَأَنْتَ مِنْ أَهْلِهِ",
    "أهلا وسهلا" to "أَهْلًا وَسَهْلًا",
    "أهلا بك" to "أَهْلًا بِكَ",
    "مرحبا بك" to "مَرْحَبًا بِكَ",
    "حياك الله" to "حَيَّاكَ اللَّهُ",
    "كيف حالك" to "كَيْفَ حَالُكَ",
    "كيف حالكم" to "كَيْفَ حَالُكُمْ",
    "كيف الحال" to "كَيْفَ الْحَالُ",
    "بخير والحمد لله" to "بِخَيْرٍ وَالْحَمْدُ لِلَّهِ",
    "الحمد لله بخير" to "الْحَمْدُ لِلَّهِ بِخَيْرٍ",
    "مع السلامة" to "مَعَ السَّلَامَةِ",
    "في أمان الله" to "فِي أَمَانِ اللَّهِ",
    "في حفظ الله" to "فِي حِفْظِ اللَّهِ",
    "أراك لاحقا" to "أَرَاكَ لَاحِقًا",
    "إلى اللقاء" to "إِلَى اللِّقَاءِ",
    "طاب يومك" to "طَابَ يَوْمُكَ",
    "نوم العوافي" to "نَوْمَ الْعَوَافِي",

    // Religious & everyday expressions
    "بسم الله الرحمن الرحيم" to "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
    "بسم الله" to "بِسْمِ اللَّهِ",
    "الحمد لله رب العالمين" to "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
    "الحمد لله" to "الْحَمْدُ لِلَّهِ",
    "الشكر لله" to "الشُّكْرُ لِلَّهِ",
    "سبحان الله وبحمده" to "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
    "سبحان الله العظيم" to "سُبْحَانَ اللَّهِ الْعَظِيمِ",
    "سبحان الله" to "سُبْحَانَ اللَّهِ",
    "أستغفر الله العظيم" to "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ",
    "أستغفر الله" to "أَسْتَغْفِرُ اللَّهَ",
    "الله أكبر" to "اللَّهُ أَكْبَرُ",
    "لا إله إلا الله" to "لَا إِلَٰهَ إِلَّا اللَّهُ",
    "لا حول ولا قوة إلا بالله" to "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
    "حسبي الله ونعم الوكيل" to "حَسْبِيَ اللَّهُ وَنِعْمَ الْوَكِيلُ",
    "توكلت على الله" to "تَوَكَّلْتُ عَلَى اللَّهِ",
    "إن شاء الله" to "إِنْ شَاءَ اللَّهُ",
    "ما شاء الله" to "مَا شَاءَ اللَّهُ",
    "بإذن الله" to "بِإِذْنِ اللَّهِ",
    "على بركة الله" to "عَلَى بَرَكَةِ اللَّهِ",
    "يا الله" to "يَا اللَّهُ",
    "اللهم آمين" to "اللَّهُمَّ آمِينَ",
    "صلى الله عليه وسلم" to "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ",
    "عليه السلام" to "عَلَيْهِ السَّلَامُ",
    "رضي الله عنه" to "رَضِيَ اللَّهُ عَنْهُ",
    "رحمه الله" to "رَحِمَهُ اللَّهُ",
    "إنا لله وإنا إليه راجعون" to "إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ",
    "الله يرحمه" to "اللَّهُ يَرْحَمُهُ",
    "الله يشفيه" to "اللَّهُ يَشْفِيهِ",
    "الله يحفظك" to "اللَّهُ يَحْفَظُكَ",
    "الله يسعدك" to "اللَّهُ يُسْعِدُكَ",
    "الله يوفقك" to "اللَّهُ يُوَفِّقُكَ",
    "الله يبارك فيك" to "اللَّهُ يُبَارِكُ فِيكَ",
    "الله يعطيك العافية" to "اللَّهُ يُعْطِيكَ الْعَافِيَةَ",
    "الله كريم" to "اللَّهُ كَرِيمٌ",
    "الله أعلم" to "اللَّهُ أَعْلَمُ",
    "أعوذ بالله" to "أَعُوذُ بِاللَّهِ",

    // Thanks, duas, apologies & politeness
    "جزاك الله خيرا" to "جَزَاكَ اللَّهُ خَيْرًا",
    "جزاكم الله خيرا" to "جَزَاكُمُ اللَّهُ خَيْرًا",
    "بارك الله فيك" to "بَارَكَ اللَّهُ فِيكَ",
    "بارك الله فيكم" to "بَارَكَ اللَّهُ فِيكُمْ",
    "وفيك بارك الله" to "وَفِيكَ بَارَكَ اللَّهُ",
    "يعطيك العافية" to "يُعْطِيكَ الْعَافِيَةَ",
    "الله يعافيك" to "اللَّهُ يُعَافِيكَ",
    "شكرا جزيلا" to "شُكْرًا جَزِيلًا",
    "شكرا لك" to "شُكْرًا لَكَ",
    "شكرا لكم" to "شُكْرًا لَكُمْ",
    "ألف شكر" to "أَلْفُ شُكْرٍ",
    "لا شكر على واجب" to "لَا شُكْرَ عَلَى وَاجِبٍ",
    "من فضلك" to "مِنْ فَضْلِكَ",
    "لو سمحت" to "لَوْ سَمَحْتَ",
    "عفوا أخي" to "عَفْوًا أَخِي",
    "آسف جدا" to "آسِفٌ جِدًّا",
    "أعتذر منك" to "أَعْتَذِرُ مِنْكَ",
    "لا بأس" to "لَا بَأْسَ",
    "ولا يهمك" to "وَلَا يُهِمُّكَ",
    "سلمت يداك" to "سَلِمَتْ يَدَاكَ",
    "تسلم يدك" to "تَسْلَمُ يَدُكَ",
    "عافاك الله" to "عَافَاكَ اللَّهُ",
    "أحسنت صنعا" to "أَحْسَنْتَ صُنْعًا",
    "ما قصرت" to "مَا قَصَّرْتَ",

    // Occasions & wishes
    "كل عام وأنتم بخير" to "كُلُّ عَامٍ وَأَنْتُمْ بِخَيْرٍ",
    "كل عام وأنت بخير" to "كُلُّ عَامٍ وَأَنْتَ بِخَيْرٍ",
    "عيد مبارك" to "عِيدٌ مُبَارَكٌ",
    "عيد سعيد" to "عِيدٌ سَعِيدٌ",
    "عيد فطر مبارك" to "عِيدُ فِطْرٍ مُبَارَكٌ",
    "عيد أضحى مبارك" to "عِيدُ أَضْحَى مُبَارَكٌ",
    "رمضان كريم" to "رَمَضَانُ كَرِيمٌ",
    "رمضان مبارك" to "رَمَضَانُ مُبَارَكٌ",
    "جمعة مباركة" to "جُمُعَةٌ مُبَارَكَةٌ",
    "تقبل الله منا ومنكم" to "تَقَبَّلَ اللَّهُ مِنَّا وَمِنْكُمْ",
    "تقبل الله" to "تَقَبَّلَ اللَّهُ",
    "ألف مبروك" to "أَلْفُ مَبْرُوكٍ",
    "مبارك عليك" to "مُبَارَكٌ عَلَيْكَ",
    "سنة سعيدة" to "سَنَةٌ سَعِيدَةٌ",
    "يوم سعيد" to "يَوْمٌ سَعِيدٌ",
    "أتمنى لك التوفيق" to "أَتَمَنَّى لَكَ التَّوْفِيقَ",
    "بالتوفيق إن شاء الله" to "بِالتَّوْفِيقِ إِنْ شَاءَ اللَّهُ",
    "في القريب العاجل" to "فِي الْقَرِيبِ الْعَاجِلِ",

    // Common bigrams & connectors
    "على سبيل المثال" to "عَلَى سَبِيلِ الْمِثَالِ",
    "في الوقت الحالي" to "فِي الْوَقْتِ الْحَالِيِّ",
    "في نفس الوقت" to "فِي نَفْسِ الْوَقْتِ",
    "من ناحية أخرى" to "مِنْ نَاحِيَةٍ أُخْرَى",
    "بالإضافة إلى" to "بِالْإِضَافَةِ إِلَى",
    "بناء على" to "بِنَاءً عَلَى",
    "بالنظر إلى" to "بِالنَّظَرِ إِلَى",
    "إلى جانب" to "إِلَى جَانِبِ",
    "بعد ذلك" to "بَعْدَ ذَلِكَ",
    "قبل ذلك" to "قَبْلَ ذَلِكَ",
    "مع ذلك" to "مَعَ ذَلِكَ",
    "على الرغم من" to "عَلَى الرَّغْمِ مِنْ",
    "كما تعلم" to "كَمَا تَعْلَمُ",
    "كما هو معروف" to "كَمَا هُوَ مَعْرُوفٌ",
    "لا شك أن" to "لَا شَكَّ أَنَّ",
    "بطبيعة الحال" to "بِطَبِيعَةِ الْحَالِ",
    "في الحقيقة" to "فِي الْحَقِيقَةِ",
    "على الأقل" to "عَلَى الْأَقَلِّ",
    "على الأكثر" to "عَلَى الْأَكْثَرِ",
    "كل شيء" to "كُلُّ شَيْءٍ",
    "لا شيء" to "لَا شَيْءَ",
    "على أي حال" to "عَلَى أَيِّ حَالٍ",
    "في كل مكان" to "فِي كُلِّ مَكَانٍ",
    "ما اسمك" to "مَا اسْمُكَ",
    "من أين أنت" to "مِنْ أَيْنَ أَنْتَ",
    "كم الساعة" to "كَمِ السَّاعَةُ",
    "ما الجديد" to "مَا الْجَدِيدُ",
    "هذا رائع" to "هَذَا رَائِعٌ",
    "عمل ممتاز" to "عَمَلٌ مُمْتَازٌ",
    "فكرة جميلة" to "فِكْرَةٌ جَمِيلَةٌ",
    "رحلة سعيدة" to "رِحْلَةٌ سَعِيدَةٌ",
    "بالهناء والشفاء" to "بِالْهَنَاءِ وَالشِّفَاءِ",
  )

  private val PHRASE_MAP: Map<String, Array<String>> = HashMap<String, Array<String>>(RAW_PHRASES.size * 2).apply {
    for ((plain, vocalized) in RAW_PHRASES) {
      val key = normalizePhraseKey(plain)
      put(key, vocalized.split(' ').toTypedArray())
    }
  }

  private val WORD_OVERRIDES: Map<String, String> = HashMap<String, String>(48).apply {
    val entries = listOf(
      "إلى" to "إِلَى",
      "على" to "عَلَى",
      "في" to "فِي",
      "من" to "مِنْ",
      "هذا" to "هَذَا",
      "هذه" to "هَذِهِ",
      "ذلك" to "ذَلِكَ",
      "تلك" to "تِلْكَ",
      "التي" to "الَّتِي",
      "الذي" to "الَّذِي",
      "الذين" to "الَّذِينَ",
      "الله" to "اللَّهُ",
      "لله" to "لِلَّهِ",
      "بالله" to "بِاللَّهِ",
      "والله" to "وَاللَّهِ",
      "ورحمة" to "وَرَحْمَةُ",
      "وبركاته" to "وَبَرَكَاتُهُ",
      "عليكم" to "عَلَيْكُمْ",
      "إليكم" to "إِلَيْكُمْ",
      "السلام" to "السَّلَامُ",
      "عفوا" to "عَفْوًا",
      "شكرا" to "شُكْرًا",
      "آمين" to "آمِينَ",
      "أهلا" to "أَهْلًا",
      "مرحبا" to "مَرْحَبًا",
      "نعم" to "نَعَمْ",
      "أيضا" to "أَيْضًا",
      "جدا" to "جِدًّا",
      "دائما" to "دَائِمًا",
      "حقا" to "حَقًّا",
      "فقط" to "فَقَطْ",
      "الآن" to "الْآنَ",
      "اليوم" to "الْيَوْمَ",
      "غدا" to "غَدًا",
      "أمس" to "أَمْسِ",
    )
    for ((plain, vocalized) in entries) {
      put(normalizeWordKey(plain), vocalized)
    }
  }

  private data class Span(val start: Int, val end: Int)

  /**
   * Corrects a full GSUB-shaped sentence using the original [rawText] for phrase matching.
   * Preserves all non-Arabic characters, whitespace, punctuation, digits, and Latin words.
   */
  fun correctSentence(rawText: String, shapedText: String): String {
    if (shapedText.isEmpty()) return ""
    if (rawText.isEmpty()) return normalizeArtifacts(shapedText)

    val rawSpans = extractWordSpans(rawText)
    val shapedSpans = extractWordSpans(shapedText)
    if (rawSpans.isEmpty() || rawSpans.size != shapedSpans.size) {
      return normalizeArtifacts(shapedText)
    }

    val n = rawSpans.size
    val normKeys = Array(n) { i ->
      normalizeWordKey(rawText.substring(rawSpans[i].start, rawSpans[i].end))
    }

    val sb = StringBuilder(shapedText.length + 16)
    var shapedCursor = 0
    var i = 0
    while (i < n) {
      val maxLen = minOf(MAX_PHRASE_WORDS, n - i)
      var matchedLen = 0
      var matchedWords: Array<String>? = null

      if (maxLen >= 2) {
        val keyBuf = StringBuilder(48)
        // Build candidate keys longest-first
        for (len in maxLen downTo 2) {
          keyBuf.setLength(0)
          var allArabic = true
          for (k in 0 until len) {
            val part = normKeys[i + k]
            if (part.isEmpty()) {
              allArabic = false
              break
            }
            if (k > 0) keyBuf.append(' ')
            keyBuf.append(part)
          }
          if (!allArabic) continue
          val hit = PHRASE_MAP[keyBuf.toString()]
          if (hit != null) {
            matchedLen = len
            matchedWords = hit
            break
          }
        }
      }

      if (matchedWords != null && matchedLen > 0) {
        for (k in 0 until matchedLen) {
          val span = shapedSpans[i + k]
          if (span.start > shapedCursor) {
            sb.append(shapedText, shapedCursor, span.start)
          }
          sb.append(matchedWords[k])
          shapedCursor = span.end
        }
        i += matchedLen
      } else {
        val span = shapedSpans[i]
        if (span.start > shapedCursor) {
          sb.append(shapedText, shapedCursor, span.start)
        }
        val key = normKeys[i]
        val override = if (key.isNotEmpty()) WORD_OVERRIDES[key] else null
        if (override != null) {
          sb.append(override)
        } else {
          sb.append(normalizeWordArtifacts(shapedText.substring(span.start, span.end)))
        }
        shapedCursor = span.end
        i++
      }
    }

    if (shapedCursor < shapedText.length) {
      sb.append(shapedText, shapedCursor, shapedText.length)
    }
    return sb.toString()
  }

  /**
   * Corrects a single [currentWord] given up to several preceding [contextWords] and the
   * GSUB-shaped result [shapedWord].
   */
  fun correctWordWithContext(
    contextWords: String,
    currentWord: String,
    shapedWord: String,
  ): String {
    if (currentWord.isEmpty() || shapedWord.isEmpty()) return shapedWord

    val currentKey = normalizeWordKey(currentWord)
    if (currentKey.isEmpty()) return normalizeWordArtifacts(shapedWord)

    if (contextWords.isNotEmpty()) {
      val ctxSpans = extractWordSpans(contextWords)
      val ctxCount = minOf(ctxSpans.size, MAX_PHRASE_WORDS - 1)
      if (ctxCount > 0) {
        val tailKeys = Array(ctxCount) { idx ->
          val span = ctxSpans[ctxSpans.size - ctxCount + idx]
          normalizeWordKey(contextWords.substring(span.start, span.end))
        }
        val keyBuf = StringBuilder(48)
        for (len in ctxCount downTo 1) {
          keyBuf.setLength(0)
          var ok = true
          for (k in (ctxCount - len) until ctxCount) {
            val part = tailKeys[k]
            if (part.isEmpty()) {
              ok = false
              break
            }
            keyBuf.append(part).append(' ')
          }
          if (!ok) continue
          keyBuf.append(currentKey)
          val hit = PHRASE_MAP[keyBuf.toString()]
          if (hit != null) {
            return hit[hit.lastIndex]
          }
        }
      }
    }

    WORD_OVERRIDES[currentKey]?.let { return it }
    return normalizeWordArtifacts(shapedWord)
  }

  /**
   * Normalizes known GSUB font artifacts across an entire string.
   */
  fun normalizeArtifacts(text: String): String {
    if (text.isEmpty()) return text
    val spans = extractWordSpans(text)
    if (spans.isEmpty()) return text
    val sb = StringBuilder(text.length)
    var cursor = 0
    for (span in spans) {
      if (span.start > cursor) sb.append(text, cursor, span.start)
      sb.append(normalizeWordArtifacts(text.substring(span.start, span.end)))
      cursor = span.end
    }
    if (cursor < text.length) sb.append(text, cursor, text.length)
    return sb.toString()
  }

  /**
   * Fixes:
   * - Leading fatha on alif-lam (`اَلسَّلَامُ` -> `السَّلَامُ`, `اَلْ...` -> `الْ...`).
   * - Dagger alif inside Lafz al-Jalalah (`اللَّٰهِ` -> `اللَّهِ`, `لِلَّٰهِ` -> `لِلَّهِ`).
   */
  fun normalizeWordArtifacts(word: String): String {
    var result = word
    // Strip fatha (\u064E) directly after initial alif (\u0627) when followed by lam (\u0644)
    if (result.length >= 3 && result[0] == '\u0627' && result[1] == '\u064E' && result[2] == '\u0644') {
      result = "\u0627" + result.substring(2)
    }
    // Normalize dagger alif (\u0670) in Lafz al-Jalalah
    if (result.indexOf('\u0670') >= 0) {
      result = result
        .replace("اللَّٰهِ", "اللَّهِ")
        .replace("اللَّٰهُ", "اللَّهُ")
        .replace("اللَّٰهَ", "اللَّهَ")
        .replace("لِلَّٰهِ", "لِلَّهِ")
    }
    return result
  }

  private fun normalizePhraseKey(text: String): String {
    val spans = extractWordSpans(text)
    if (spans.isEmpty()) return ""
    val sb = StringBuilder(text.length)
    for (i in spans.indices) {
      if (i > 0) sb.append(' ')
      sb.append(normalizeWordKey(text.substring(spans[i].start, spans[i].end)))
    }
    return sb.toString()
  }

  internal fun normalizeWordKey(word: String): String {
    if (word.isEmpty()) return ""
    val sb = StringBuilder(word.length)
    for (i in 0 until word.length) {
      val ch = word[i]
      if (ch == '\u0640' || TashkeelTextUtils.isArabicDiacritic(ch)) continue
      when (ch) {
        '\u0622', '\u0623', '\u0625', '\u0671' -> sb.append('\u0627') // آ أ إ ٱ -> ا
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  private fun extractWordSpans(text: String): ArrayList<Span> {
    val spans = ArrayList<Span>()
    var i = 0
    val n = text.length
    while (i < n) {
      if (TashkeelTextUtils.isArabicLetterOrDiacritic(text[i])) {
        val start = i
        i++
        while (i < n && TashkeelTextUtils.isArabicLetterOrDiacritic(text[i])) {
          i++
        }
        spans.add(Span(start, i))
      } else {
        i++
      }
    }
    return spans
  }
}
