package com.example.engine

import android.content.Context
import android.content.SharedPreferences

/**
 * Fast, zero-network, in-memory word suggestion & next-word prediction engine
 * with Arabic (MSA + everyday Iraqi/Gulf/Egyptian/Levantine conversational) and
 * English vocabularies, hamza/ta-marbuta/alif-maqsura normalized matching, and
 * persisted user-learned word frequencies.
 */
class SuggestionsEngine private constructor(context: Context?) {

  private val prefs: SharedPreferences? =
    context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val userWordCounts = HashMap<String, Int>()

  init {
    prefs?.all?.forEach { (key, value) ->
      if (value is Int && value > 0) {
        userWordCounts[key] = value
      }
    }
  }

  fun recordWord(rawWord: String) {
    val clean = TashkeelTextUtils.stripDiacritics(rawWord.trim())
    if (clean.length < 2 || clean.length > 28) return
    val nextCount = (userWordCounts[clean] ?: 0) + 1
    userWordCounts[clean] = nextCount
    prefs?.edit()?.putInt(clean, nextCount)?.apply()
  }

  fun clearUserDictionary() {
    userWordCounts.clear()
    prefs?.edit()?.clear()?.apply()
  }

  fun userWordCount(): Int = userWordCounts.size

  fun suggest(
    currentPrefix: String,
    previousWord: String,
    language: com.example.ime.KeyboardLanguage,
    maxResults: Int = 4,
  ): List<String> {
    if (maxResults <= 0) return emptyList()
    return when (language) {
      com.example.ime.KeyboardLanguage.TURKISH ->
        suggestTurkish(currentPrefix, previousWord, maxResults)
      com.example.ime.KeyboardLanguage.ENGLISH ->
        suggestEnglish(currentPrefix, previousWord, maxResults)
      com.example.ime.KeyboardLanguage.ARABIC ->
        suggestArabic(currentPrefix, previousWord, maxResults)
    }
  }

  private fun suggestArabic(
    currentPrefix: String,
    previousWord: String,
    maxResults: Int,
  ): List<String> {
    val isArabic = true
    val cleanPrefix = TashkeelTextUtils.stripDiacritics(currentPrefix.trim())

    if (cleanPrefix.isEmpty()) {
      val cleanPrev = TashkeelTextUtils.stripDiacritics(previousWord.trim())
      val fromBigram =
        arabicBigrams[cleanPrev] ?: normalizedArabicBigrams[normalizeArabic(cleanPrev)]
      if (!fromBigram.isNullOrEmpty()) return fromBigram.take(maxResults)
      return arabicStarterSuggestions.take(maxResults)
    }

    val results = LinkedHashSet<String>()

    if (isArabic) {
      val normPrefix = normalizeArabic(cleanPrefix)

      // 1. User-learned words: exact prefix first, then normalized prefix (by frequency desc)
      if (userWordCounts.isNotEmpty()) {
        val exactUser = ArrayList<Map.Entry<String, Int>>()
        val normUser = ArrayList<Map.Entry<String, Int>>()
        for (entry in userWordCounts.entries) {
          val word = entry.key
          if (word == cleanPrefix) continue
          if (word.startsWith(cleanPrefix)) {
            exactUser.add(entry)
          } else if (normalizeArabic(word).startsWith(normPrefix)) {
            normUser.add(entry)
          }
        }
        if (exactUser.isNotEmpty()) {
          exactUser.sortByDescending { it.value }
          for (entry in exactUser) {
            results.add(entry.key)
            if (results.size >= maxResults) return results.toList()
          }
        }
        if (normUser.isNotEmpty()) {
          normUser.sortByDescending { it.value }
          for (entry in normUser) {
            results.add(entry.key)
            if (results.size >= maxResults) return results.toList()
          }
        }
      }

      // 2. Built-in Arabic dictionary: exact prefix matches first
      for (word in arabicWords) {
        if (word != cleanPrefix && word.startsWith(cleanPrefix)) {
          results.add(word)
          if (results.size >= maxResults) return results.toList()
        }
      }

      // 3. Built-in Arabic dictionary: normalized prefix fallback
      // (e.g. الي -> إلى, احمد -> أحمد, مدرسه -> مدرسة)
      for (i in arabicWords.indices) {
        val word = arabicWords[i]
        if (word != cleanPrefix && arabicWordsNormalized[i].startsWith(normPrefix)) {
          results.add(word)
          if (results.size >= maxResults) return results.toList()
        }
      }
    }

    return results.toList().take(maxResults)
  }

  private fun suggestEnglish(
    currentPrefix: String,
    previousWord: String,
    maxResults: Int,
  ): List<String> {
    val cleanPrefix = currentPrefix.trim().lowercase()

    if (cleanPrefix.isEmpty()) {
      val cleanPrev = previousWord.trim().lowercase()
      val fromBigram = englishBigrams[cleanPrev]
      if (!fromBigram.isNullOrEmpty()) return fromBigram.take(maxResults)
      return englishStarterSuggestions.take(maxResults)
    }

    val results = LinkedHashSet<String>()

    // 1. User-learned English words matching prefix (highest priority)
    if (userWordCounts.isNotEmpty()) {
      userWordCounts.entries
        .asSequence()
        .filter { (word, _) ->
          val lower = word.lowercase()
          lower != cleanPrefix && lower.startsWith(cleanPrefix)
        }
        .sortedByDescending { it.value }
        .map { it.key }
        .take(maxResults)
        .forEach { results.add(it) }
    }

    // 2. Built-in English dictionary prefix matches
    if (results.size < maxResults) {
      for (i in englishWords.indices) {
        val lower = englishWordsLower[i]
        if (lower != cleanPrefix && lower.startsWith(cleanPrefix)) {
          results.add(englishWords[i])
          if (results.size >= maxResults) break
        }
      }
    }

    return results.toList().take(maxResults)
  }

  private fun suggestTurkish(
    currentPrefix: String,
    previousWord: String,
    maxResults: Int,
  ): List<String> {
    val cleanPrefix = currentPrefix.trim().lowercase()

    if (cleanPrefix.isEmpty()) {
      val cleanPrev = previousWord.trim().lowercase()
      val fromBigram = turkishBigrams[cleanPrev]
      if (!fromBigram.isNullOrEmpty()) return fromBigram.take(maxResults)
      return turkishStarterSuggestions.take(maxResults)
    }

    val results = LinkedHashSet<String>()

    // 1. User-learned words matching prefix (highest priority)
    if (userWordCounts.isNotEmpty()) {
      userWordCounts.entries
        .asSequence()
        .filter { (word, _) ->
          val lower = word.lowercase()
          lower != cleanPrefix && lower.startsWith(cleanPrefix)
        }
        .sortedByDescending { it.value }
        .map { it.key }
        .take(maxResults)
        .forEach { results.add(it) }
    }

    // 2. Built-in Turkish dictionary prefix matches (accent-insensitive:
    // "sagol" finds "sağol", "gonder" finds "gönder", "yapmay" finds "yapmayacağım")
    if (results.size < maxResults) {
      for (i in turkishWords.indices) {
        val normalized = turkishWordsNormalized[i]
        val original = turkishWords[i]
        if (normalized != cleanPrefix && normalized.startsWith(cleanPrefix)) {
          results.add(original)
          if (results.size >= maxResults) break
        }
      }
    }

    return results.toList().take(maxResults)
  }

  companion object {
    private const val PREFS_NAME = "alammna_user_dict"

    @Volatile private var instance: SuggestionsEngine? = null

    fun getInstance(context: Context): SuggestionsEngine {
      instance?.let { return it }
      return synchronized(this) {
        instance ?: SuggestionsEngine(context).also { instance = it }
      }
    }

    fun forTests(): SuggestionsEngine = SuggestionsEngine(null)

    /**
     * Lightweight Arabic normalization for lookup only:
     * أ/إ/آ -> ا, ة -> ه, ى -> ي.
     */
    private fun normalizeArabic(text: String): String {
      if (text.isEmpty()) return text
      var sb: StringBuilder? = null
      for (i in text.indices) {
        val ch = text[i]
        val mapped =
          when (ch) {
            'أ', 'إ', 'آ' -> 'ا'
            'ة' -> 'ه'
            'ى' -> 'ي'
            else -> ch
          }
        if (mapped != ch) {
          if (sb == null) {
            sb = StringBuilder(text.length)
            sb.append(text, 0, i)
          }
          sb.append(mapped)
        } else {
          sb?.append(ch)
        }
      }
      return sb?.toString() ?: text
    }

    private val arabicStarterSuggestions = listOf("السلام", "مرحبا", "الله", "شكراً")
    private val englishStarterSuggestions = listOf("Hello", "Thanks", "The", "I")
    private val turkishStarterSuggestions = listOf("Merhaba", "Teşekkürler", "Evet", "Nasıl")

    private val arabicBigrams: Map<String, List<String>> =
      mapOf(
        "السلام" to listOf("عليكم", "ورحمة", "الله"),
        "عليكم" to listOf("ورحمة", "السلام", "أهلاً"),
        "ورحمة" to listOf("الله", "وبركاته"),
        "رحمة" to listOf("الله", "وبركاته"),
        "بسم" to listOf("الله"),
        "الله" to listOf("يرحمك", "يحفظك", "يعافيك", "أكبر", "يبارك", "كريم"),
        "إن" to listOf("شاء", "الله"),
        "ان" to listOf("شاء", "الله"),
        "شاء" to listOf("الله"),
        "ما" to listOf("شاء", "أخبارك", "المشكلة", "عليه", "أقدر", "أدري"),
        "الحمد" to listOf("لله"),
        "صباح" to listOf("الخير", "النور", "الورد", "العافية"),
        "مساء" to listOf("الخير", "النور", "الورد", "السعادة"),
        "كيف" to listOf("حالك", "الحال", "أمورك", "أخبارك"),
        "شلونك" to listOf("شخبارك", "زين", "أخوي", "حبيبي"),
        "شخبارك" to listOf("شلونك", "إن", "الحمدلله", "تمام"),
        "أخبارك" to listOf("إيه", "إن", "تمام", "الحمدلله"),
        "إزيك" to listOf("عامل", "أخبارك", "تمام"),
        "عامل" to listOf("إيه", "شنو", "زين"),
        "هلا" to listOf("والله", "بيك", "حبيبي", "وغلا"),
        "أهلاً" to listOf("وسهلاً", "بك", "بيك", "حبيبي"),
        "مرحبا" to listOf("بك", "أهلاً", "حبيبي", "شباب"),
        "يا" to listOf("الله", "رب", "أخي", "حبيبي", "سلام", "غالي"),
        "بارك" to listOf("الله", "فيك", "بيك"),
        "جزاك" to listOf("الله", "خيراً"),
        "شكرا" to listOf("جزيلاً", "لك", "على", "حبيبي"),
        "شكراً" to listOf("جزيلاً", "لك", "على", "حبيبي"),
        "لا" to listOf("حول", "إله", "مشكلة", "توجد", "تنسى", "أدري"),
        "في" to listOf("أمان", "الوقت", "حالة", "هذا", "البيت", "الطريق"),
        "على" to listOf("كل", "خير", "الراس", "بركة", "راحتك", "موعدنا"),
        "كل" to listOf("عام", "خير", "شيء", "واحد", "يوم", "الاحترام"),
        "عام" to listOf("وأنتم", "بخير"),
        "وأنتم" to listOf("بخير", "طيبين"),
        "من" to listOf("فضلك", "الله", "جديد", "هنا", "عيوني", "قلبي"),
        "مع" to listOf("السلامة", "تحياتي", "الأسف", "الوقت"),
        "بإذن" to listOf("الله"),
        "سبحان" to listOf("الله", "ربي"),
        "أستغفر" to listOf("الله"),
        "إلى" to listOf("اللقاء", "الأمام", "هناك", "اليوم"),
        "تصبح" to listOf("على", "بخير"),
        "رمضان" to listOf("كريم", "مبارك"),
        "عيد" to listOf("سعيد", "مبارك", "ميلاد"),
        "جمعة" to listOf("مباركة", "طيبة"),
        "ألف" to listOf("مبروك", "سلامة", "شكر", "خير"),
        "مبروك" to listOf("عليك", "والله", "لك", "تتهنى"),
        "تسلم" to listOf("يا", "حبيبي", "يدك", "لي"),
        "يعطيك" to listOf("العافية", "الصحة", "ألف"),
        "تقبل" to listOf("الله", "تحياتي"),
        "يرجى" to listOf("إرسال", "التأكد", "الانتظار", "المتابعة"),
        "تم" to listOf("إرسال", "الحفظ", "التحديث", "الاستلام"),
        "هل" to listOf("يمكنك", "لديك", "أنت", "هناك"),
        "أريد" to listOf("أن", "هذا", "المساعدة", "معرفة"),
        "ممكن" to listOf("ترسل", "سؤال", "المساعدة", "رقمك"),
        "لازم" to listOf("نروح", "تكون", "نشوف", "نتكلم"),
        "أرسلت" to listOf("لك", "الصورة", "الرابط", "الملف"),
        "وصلت" to listOf("الرسالة", "البيت", "بالسلامة"),
        "أنا" to listOf("في", "بخير", "جاهز", "موجود"),
        "نحن" to listOf("في", "جاهزين", "بخير", "ننتظر"),
        "شو" to listOf("أخبارك", "رأيك", "صار", "فيه"),
        "شنو" to listOf("رأيك", "صار", "الأخبار", "تريد"),
        "وين" to listOf("رايح", "صرت", "أنت", "البيت"),
        "ليش" to listOf("ما", "تأخرت", "هيك", "مو"),
        "ميشان" to listOf("الله", "هيك"),
        "عشان" to listOf("كده", "الله", "هيك"),
        "تمام" to listOf("الحمدلله", "شكراً", "موافق", "والله"),
        "بالتوفيق" to listOf("إن", "لك", "والنجاح"),
        "تحياتي" to listOf("لك", "الحارة", "للجميع"),
        "دقيقة" to listOf("واحدة", "وبرد", "بس"),
        "بعد" to listOf("شوي", "قليل", "الظهر", "المغرب"),
        "قبل" to listOf("شوي", "قليل", "النوم", "السفر"),
        "حتى" to listOf("الآن", "لو", "أقدر"),
        "إذا" to listOf("ممكن", "سمحت", "كان", "تقدر"),
        "لو" to listOf("سمحت", "ممكن", "تقدر", "تريد"),
        "غداً" to listOf("إن", "صباحاً", "مساءً"),
        "اليوم" to listOf("في", "عندي", "المساء", "الصبح"),
        "عندي" to listOf("سؤال", "شغل", "موضوع", "مشكلة"),
        "مافي" to listOf("مشكلة", "شي", "داعي"),
        "أحبك" to listOf("يا", "والله", "كثير", "حبيبي"),
        "مشتاق" to listOf("لك", "إلك", "والله", "كثير"),
        "سلامتك" to listOf("يا", "ألف", "ما", "قدامك"),
        "يعني" to listOf("إن", "ما", "شلون", "هيك"),
        "صلي" to listOf("على", "النبي"),
        "صلى" to listOf("الله"),
        "لا إله" to listOf("إلا"),
        "حسبي" to listOf("الله"),
        "توكلت" to listOf("على"),
      ).let { raw ->
        // Preserve unique first-defined lists cleanly
        val clean = LinkedHashMap<String, List<String>>(raw.size)
        for ((k, v) in raw) clean[k] = v
        clean
      }

    private val normalizedArabicBigrams: Map<String, List<String>> =
      arabicBigrams.entries.associate { (k, v) -> normalizeArabic(k) to v }

    private val englishBigrams: Map<String, List<String>> =
      mapOf(
        "how" to listOf("are", "is", "to", "about", "much"),
        "are" to listOf("you", "we", "they", "there"),
        "thank" to listOf("you", "god", "so"),
        "thanks" to listOf("a lot", "for", "bro", "so much"),
        "good" to listOf("morning", "night", "luck", "job", "evening"),
        "i" to listOf("am", "will", "have", "think", "need"),
        "i'm" to listOf("good", "here", "sorry", "on", "ready"),
        "i'll" to listOf("be", "send", "call", "check"),
        "i've" to listOf("been", "sent", "done", "got"),
        "you" to listOf("are", "can", "have", "need", "should"),
        "we" to listOf("are", "can", "will", "have", "need"),
        "they" to listOf("are", "will", "have", "can"),
        "it" to listOf("is", "was", "will", "looks"),
        "it's" to listOf("okay", "fine", "great", "not"),
        "that" to listOf("is", "was", "sounds", "would"),
        "this" to listOf("is", "one", "week", "morning"),
        "what" to listOf("is", "are", "about", "do", "time"),
        "where" to listOf("are", "is", "do", "did"),
        "when" to listOf("are", "is", "will", "you"),
        "why" to listOf("not", "are", "is", "did"),
        "who" to listOf("is", "are", "did", "sent"),
        "see" to listOf("you", "soon", "later", "there"),
        "have" to listOf("a", "to", "been", "fun"),
        "can" to listOf("you", "i", "we", "help"),
        "could" to listOf("you", "we", "be", "i"),
        "would" to listOf("you", "like", "be", "love"),
        "should" to listOf("i", "we", "be", "have"),
        "please" to listOf("send", "let", "check", "wait", "help"),
        "let" to listOf("me", "us", "know", "go"),
        "let's" to listOf("go", "do", "meet", "start"),
        "on" to listOf("my", "the", "your", "time"),
        "my" to listOf("way", "friend", "phone", "home", "name"),
        "in" to listOf("the", "a", "my", "touch"),
        "at" to listOf("the", "home", "work", "least"),
        "for" to listOf("you", "me", "the", "sure"),
        "to" to listOf("be", "do", "go", "get", "see"),
        "don't" to listOf("worry", "know", "forget", "mind"),
        "do" to listOf("you", "it", "not", "this"),
        "need" to listOf("to", "help", "some", "more"),
        "want" to listOf("to", "some", "it", "more"),
        "going" to listOf("to", "home", "now", "out"),
        "call" to listOf("me", "you", "back", "later"),
        "send" to listOf("me", "it", "the", "a"),
        "wait" to listOf("a", "for", "here", "one"),
        "just" to listOf("a", "now", "got", "wanted"),
        "no" to listOf("problem", "worries", "way", "thanks"),
        "so" to listOf("good", "much", "sorry", "happy"),
        "very" to listOf("good", "much", "nice", "soon"),
        "happy" to listOf("birthday", "new", "to", "for"),
        "congrats" to listOf("on", "bro", "my", "to"),
        "welcome" to listOf("to", "back", "home", "my"),
        "take" to listOf("care", "it", "your", "a"),
        "be" to listOf("there", "right", "careful", "safe"),
        "right" to listOf("now", "back", "here", "away"),
        "as" to listOf("soon", "well", "usual", "possible"),
        "soon" to listOf("as", "possible"),
        "talk" to listOf("to", "later", "soon"),
        "get" to listOf("it", "back", "ready", "home"),
        "make" to listOf("sure", "it", "a", "sense"),
      )

    // 450+ unique high-frequency Arabic words (MSA + Iraqi/Gulf/Egyptian/Levantine,
    // verbs, tech/social, Islamic phrases, greetings, time/dates, places, names)
    private val arabicWords: List<String> =
      listOf(
        // Greetings & polite phrases
        "السلام", "عليكم", "ورحمة", "وبركاته", "مرحبا", "مرحباً", "أهلاً", "وسهلاً", "هلا", "وغلا",
        "حياك", "صباح", "مساء", "الخير", "النور", "الورد", "العافية", "السلامة", "اللقاء", "تحياتي",
        "تصبح", "وداعاً", "تفضل", "تفضّل", "معذرة", "عفواً", "شكراً", "شكرا", "جزيلاً", "مشكور",
        "تسلم", "مبروك", "تتهنى", "سلامتك", "آسف", "أعتذر", "سمحت", "فضلك", "يسعدك", "منور",
        // Islamic phrases
        "الله", "بسم", "الرحمن", "الرحيم", "الحمد", "لله", "الحمدلله", "سبحان", "أستغفر", "أكبر",
        "شاء", "بإذن", "بارك", "جزاك", "خيراً", "يرحمك", "يحفظك", "يعافيك", "يبارك", "يعطيك",
        "تقبل", "صلى", "صلي", "النبي", "محمد", "القرآن", "الصلاة", "الدعاء", "الجنة", "الأجر",
        "الثواب", "الرزق", "البركة", "رمضان", "كريم", "مبارك", "العيد", "جمعة", "مباركة", "حول",
        "إله", "الرسول", "الإسلام", "المسجد", "الزكاة", "الصوم", "الحج", "العمرة", "حسبي", "توكلت",
        // Conversational MSA + Iraqi / Gulf / Egyptian / Levantine
        "كيف", "حالك", "الحال", "أخبارك", "شخبارك", "شلونك", "شلونكم", "زين", "زينة", "بخير",
        "تمام", "تماماً", "والله", "يعني", "بصراحة", "أصلاً", "عادي", "تقريباً", "طبعاً", "فعلاً",
        "أكيد", "بالتأكيد", "شنو", "شو", "إيه", "ليش", "وين", "هيك", "كده", "عشان",
        "ميشان", "مافي", "أكو", "ماكو", "خوش", "هواي", "وايد", "كتير", "كثير", "قليل",
        "شوي", "شوية", "بسرعة", "يلا", "خلينا", "تعا", "تعال", "روح", "روحي", "رايح",
        "جاي", "صاير", "صار", "مضبوط", "صح", "غلط", "ياخوي", "أخوي", "أختي", "حبيبي",
        "حبيبتي", "صديقي", "صاحبي", "شباب", "بنات", "غالي", "عيوني", "قلبي", "تؤمر", "أمرك",
        "مشتاق", "موجود", "مشغول", "مرتاح", "تعبان", "سعيد", "فرحان", "زعلان", "خايف", "متأكد",
        "أبشر", "تدلل", "عوافي", "بالهناء", "والشفاء", "ألف", "إزيك", "عامل", "بتعمل", "عايز",
        "محتاج", "فاهم", "عارف", "شايف", "سامع", "رايي", "رأيك", "ممكن", "لازم", "ضروري",
        // Common pronouns, prepositions & particles
        "أنا", "أنت", "أنتِ", "أنتم", "نحن", "هو", "هي", "هم", "هذا", "هذه",
        "ذلك", "تلك", "الذي", "التي", "الذين", "هنا", "هناك", "مع", "بدون", "قبل",
        "بعد", "عند", "عندما", "لأن", "ولكن", "لكن", "إذا", "حتى", "من", "إلى",
        "على", "عن", "في", "بين", "فوق", "تحت", "أمام", "خلف", "حول", "خلال",
        "نحو", "ضد", "منذ", "لو", "أو", "أم", "ثم", "بل", "كل", "بعض",
        "جميع", "غير", "سوى", "فقط", "أيضاً", "جداً", "كثيراً", "قليلاً", "مباشرة", "هل",
        // Verbs (present / past / everyday actions)
        "أريد", "أحتاج", "أعرف", "أفهم", "أرسل", "أرسلت", "أكتب", "أقرأ", "أعمل", "أذهب",
        "آتي", "أقول", "أرى", "أسمع", "أحب", "أحبك", "أشكر", "أتمنى", "أعتقد", "يمكن",
        "يمكنك", "يجب", "أقدر", "أدري", "أنتظر", "أرجو", "يرجى", "أسأل", "أجاوب", "أحاول",
        "أخلص", "أبدأ", "أفتح", "أغلق", "أحفظ", "أمسح", "أبحث", "أتصل", "أرد", "أتكلم",
        "أنام", "أقوم", "آكل", "أشرب", "أشتري", "أبيع", "أدفع", "أوصل", "وصلت", "أنسى",
        "تنسى", "تذكر", "أشوف", "نشوف", "نتكلم", "نروح", "نبدأ", "تأكد", "استلم", "الاستلام",
        "ذهب", "رجع", "دخل", "خرج", "جلس", "وقف", "بدأ", "انتهى", "قال", "سأل",
        "كتب", "قرأ", "شاهد", "سمع", "أخذ", "أعطى", "ساعد", "ساعدني", "غير", "غيّر",
        "عدل", "حدّث", "نزّل", "حمّل", "شغّل", "أوقف", "توقف", "تابع", "شارك", "علّق",
        // Tech, keyboard & social media
        "عالمنا", "كيب", "تشكيل", "التشكيل", "تلقائي", "فوري", "كيبورد", "لوحة", "المفاتيح", "تطبيق",
        "التطبيق", "إعدادات", "الإعدادات", "تحديث", "النسخة", "الجديدة", "السريع", "هاتف", "الهاتف", "جوال",
        "موبايل", "كمبيوتر", "حاسوب", "إنترنت", "الإنترنت", "شبكة", "الشبكة", "واي", "فاي", "بلوتوث",
        "بطارية", "الشحن", "شاحن", "شاشة", "الشاشة", "صوت", "الصوت", "كاميرا", "رسالة", "الرسالة",
        "رسائل", "صورة", "الصورة", "صور", "فيديو", "الفيديو", "ملف", "الملف", "رابط", "الرابط",
        "رقم", "الرقم", "اسم", "الاسم", "عنوان", "العنوان", "موقع", "الموقع", "صفحة", "الصفحة",
        "حساب", "الحساب", "كلمة", "المرور", "باسورد", "تسجيل", "الدخول", "الخروج", "إشعار", "إشعارات",
        "بحث", "البحث", "تحميل", "تنزيل", "مشاركة", "تعليق", "إعجاب", "متابعة", "متابعين", "قروب",
        "مجموعة", "محادثة", "دردشة", "مكالمة", "واتساب", "تليجرام", "إنستغرام", "فيسبوك", "تيكتوك", "يوتيوب",
        "قوقل", "أندرويد", "آيفون", "النظام", "الذاكرة", "مساحة", "برنامج", "ميزة", "خطأ", "مشكلة",
        "المشكلة", "الحل", "إصلاح", "دعم", "الدعم", "فني", "بريد", "إلكتروني", "إيميل", "نسخ",
        "لصق", "حذف", "حفظ", "إرسال", "استقبال", "قاموس", "اللغة", "العربية", "الإنجليزية", "ترجمة",
        // Time, days, months & dates
        "اليوم", "أمس", "البارحة", "غداً", "بكرة", "الآن", "هسه", "دائماً", "أبداً", "الوقت",
        "الساعة", "الدقيقة", "الثانية", "الأسبوع", "الشهر", "السنة", "الصباح", "الصبح", "الظهر", "العصر",
        "المغرب", "العشاء", "المساء", "الليل", "الليلة", "الفجر", "السبت", "الأحد", "الإثنين", "الثلاثاء",
        "الأربعاء", "الخميس", "الجمعة", "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو",
        "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر", "موعد", "موعدنا", "تاريخ", "التاريخ", "باكر",
        // Numbers
        "واحد", "اثنين", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة", "ثمانية", "تسعة", "عشرة",
        "عشرين", "ثلاثين", "مئة", "مليون", "الأول", "الثاني", "الثالث", "أول", "ثاني", "آخر",
        // Nouns: life, people, study, work, food
        "الشخص", "الناس", "العالم", "الإنسان", "العائلة", "الأهل", "الوالد", "الوالدة", "الأم", "الأب",
        "الأخ", "الأخت", "الابن", "البنت", "الزوج", "الزوجة", "البيت", "المنزل", "الغرفة", "المدرسة",
        "الجامعة", "الكلية", "الصف", "العمل", "الشغل", "المكتب", "الشركة", "المشروع", "الطريق", "الشارع",
        "السيارة", "السفر", "المطار", "المستشفى", "الصيدلية", "السوق", "المحل", "المطعم", "القهوة", "الماء",
        "الشاي", "الأكل", "الطعام", "الخبز", "الفطور", "الغداء", "العشاء", "الحلويات", "النوم", "الراحة",
        "الطالب", "الكتاب", "الدرس", "العلم", "المعلم", "المدرس", "الامتحان", "النتيجة", "الكلام", "الحديث",
        "الحياة", "النجاح", "التوفيق", "الصحة", "القلب", "السعادة", "الأمل", "المستقبل", "الماضي", "الحاضر",
        "الحقيقة", "الصحيح", "الخطأ", "فكرة", "الفكرة", "سؤال", "جواب", "إجابة", "معلومة", "معلومات",
        "موضوع", "الموضوع", "المال", "السعر", "التكلفة", "مجاني", "مجاناً", "هدية", "أخبار", "الأخبار",
        // Adjectives
        "ممتاز", "رائع", "جميل", "جميلة", "حلو", "حلوة", "لطيف", "طيب", "طيبة", "جيد",
        "جيدة", "أفضل", "الأفضل", "أسوأ", "كبير", "الكبير", "صغير", "الصغير", "طويل", "الطويل",
        "قصير", "القصير", "سهل", "السهل", "صعب", "الصعب", "قريب", "القريب", "بعيد", "البعيد",
        "جديد", "الجديد", "قديم", "القديم", "مهم", "المهم", "جاهز", "جاهزة", "واضح", "واضحة",
        "صحيح", "موافق", "موافقة", "سريع", "بطيء", "قوي", "ضعيف", "غريب", "حقيقي", "خاص",
        // Places & countries
        "بغداد", "البصرة", "الموصل", "أربيل", "النجف", "كربلاء", "العراق", "السعودية", "الرياض", "جدة",
        "مكة", "المدينة", "مصر", "القاهرة", "الإسكندرية", "الإمارات", "دبي", "أبوظبي", "الأردن", "عمان",
        "سوريا", "دمشق", "لبنان", "بيروت", "فلسطين", "القدس", "غزة", "الكويت", "قطر", "الدوحة",
        "البحرين", "المنامة", "عُمان", "مسقط", "اليمن", "صنعاء", "المغرب", "الجزائر", "تونس", "ليبيا",
        "السودان", "الخرطوم", "تركيا", "إسطنبول", "أوروبا", "أمريكا",
        // Common Arabic names (great for hamza-normalization tests like احمد -> أحمد)
        "أحمد", "إبراهيم", "أسامة", "إسماعيل", "أيمن", "آدم", "أنس", "أمير", "علي", "حسين",
        "حسن", "عمر", "خالد", "يوسف", "مصطفى", "كريم", "طارق", "ماجد", "فيصل", "فاطمة",
        "زينب", "مريم", "سارة", "نور", "أمل", "إيمان", "آمنة", "ياسمين", "رنا", "هدى",
      ).distinct()

    private val arabicWordsNormalized: Array<String> =
      Array(arabicWords.size) { i -> normalizeArabic(arabicWords[i]) }

    // 340+ unique high-frequency English words
    private val englishWords: List<String> =
      listOf(
        // Core grammar & high-frequency
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I", "it", "for", "not", "on",
        "with", "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we",
        "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their",
        "what", "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when",
        "make", "can", "like", "time", "no", "just", "him", "know", "take", "people", "into",
        "year", "your", "good", "some", "could", "them", "see", "other", "than", "then", "now",
        "look", "only", "come", "its", "over", "think", "also", "back", "after", "use", "two",
        "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any",
        "these", "give", "day", "most", "us", "is", "are", "was", "were", "been", "being", "has",
        "had", "did", "does", "done", "doing", "am", "may", "might", "must", "shall", "should",
        "while", "where", "why", "before", "between", "under", "again", "further", "once", "here",
        "both", "each", "few", "more", "same", "such", "too", "very", "own", "still", "every",
        "much", "many", "down", "off", "through", "around", "without", "against", "during", "until",
        // Greetings & conversation
        "hello", "hi", "hey", "greetings", "welcome", "thanks", "thank", "please", "sorry", "excuse",
        "yes", "yeah", "yep", "nope", "okay", "ok", "sure", "alright", "fine", "great", "awesome",
        "amazing", "perfect", "wonderful", "nice", "cool", "sweet", "lovely", "best", "better",
        "worse", "bad", "happy", "glad", "sad", "angry", "tired", "busy", "free", "ready", "safe",
        "congrats", "congratulations", "cheers", "goodbye", "bye", "later", "soon", "tomorrow",
        "today", "yesterday", "tonight", "morning", "afternoon", "evening", "night", "weekend",
        "always", "never", "sometimes", "usually", "already", "yet", "maybe", "perhaps", "probably",
        "definitely", "exactly", "actually", "really", "truly", "honestly", "basically", "especially",
        "please", "bro", "brother", "sister", "friend", "friends", "family", "mom", "dad", "baby",
        "love", "miss", "care", "peace", "luck", "bless", "respect", "trust", "hope", "dream",
        // Common verbs & actions
        "help", "need", "send", "sent", "receive", "received", "reply", "answer", "ask", "tell",
        "talk", "speak", "listen", "hear", "watch", "read", "write", "type", "edit", "save",
        "delete", "remove", "clear", "add", "create", "build", "make", "open", "close", "start",
        "stop", "wait", "hold", "keep", "put", "set", "change", "move", "run", "walk", "drive",
        "eat", "drink", "sleep", "wake", "buy", "sell", "pay", "check", "find", "search", "try",
        "learn", "study", "teach", "play", "win", "lose", "share", "post", "follow", "like",
        "comment", "call", "meet", "leave", "stay", "return", "arrive", "forget", "remember",
        "understand", "agree", "disagree", "promise", "believe", "feel", "mean", "show", "bring",
        // Tech, apps & keyboard
        "app", "apps", "keyboard", "alammna", "keyp", "android", "iphone", "phone", "mobile", "device",
        "screen", "battery", "charger", "wifi", "internet", "network", "data", "bluetooth", "camera",
        "sound", "volume", "settings", "theme", "update", "version", "install", "download", "upload",
        "backup", "cloud", "account", "login", "logout", "password", "profile", "status", "message",
        "chat", "group", "notification", "file", "files", "folder", "link", "url", "photo", "image",
        "video", "audio", "voice", "text", "word", "words", "language", "arabic", "english", "emoji",
        "copy", "paste", "cut", "undo", "redo", "search", "button", "error", "bug", "fix", "issue",
        "problem", "solution", "support", "fast", "slow", "smooth", "smart", "simple", "easy", "hard",
        // Everyday nouns & places
        "home", "house", "room", "school", "university", "class", "office", "company", "store", "shop",
        "market", "restaurant", "cafe", "hospital", "airport", "street", "city", "country", "world",
        "water", "coffee", "tea", "food", "lunch", "dinner", "breakfast", "money", "price", "cost",
        "question", "idea", "plan", "news", "story", "book", "music", "movie", "game", "sport",
        "name", "number", "address", "email", "date", "week", "month", "hour", "minute", "second",
        "birthday", "holiday", "party", "meeting", "trip", "flight", "weather", "rain", "sun", "life",
        // Numbers & adjectives
        "three", "four", "five", "six", "seven", "eight", "nine", "ten", "hundred", "million",
        "big", "small", "long", "short", "high", "low", "hot", "cold", "old", "young", "true",
        "false", "right", "wrong", "real", "fake", "public", "private", "important", "different",
        "special", "normal", "strong", "weak", "clean", "dirty", "full", "empty", "early", "late",
        "i'm", "i'll", "i've", "don't", "can't", "won't", "it's", "that's", "what's", "let's",
      ).distinct()

    private val englishWordsLower: Array<String> =
      Array(englishWords.size) { i -> englishWords[i].lowercase() }

    // High-frequency Turkish words (greetings, pronouns, verbs, everyday nouns).
    private val turkishWords: List<String> =
      listOf(
        // Greetings & polite phrases
        "merhaba", "selam", "günaydın", "iyiakşamlar", "iyigeceler", "hoşgeldin",
        "görüşürüz", "hoşça", "kal", "teşekkürler", "teşekkür", "sağol", "sağolun",
        "lütfen", "özür", "dilerim", "rica", "ederim", "buyurun", "afedersiniz",
        "başarılar", "doğum", "günün", "kutlu", "olsun", "hayırlı", "olsun",
        // Pronouns, particles & questions
        "ben", "sen", "o", "biz", "siz", "onlar", "bu", "şu", "şey",
        "bir", "iki", "ve", "ama", "için", "gibi", "ile", "değil", "daha",
        "çok", "az", "var", "yok", "evet", "hayır", "tamam", "tabii",
        "nasıl", "neden", "nerede", "kim", "ne", "zaman", "şimdi", "bugün",
        "yarın", "dün", "her", "zaman", "asla", "belki", "gerçekten", "de",
        // Verbs
        "olmak", "yapmak", "etmek", "gitmek", "gelmek", "almak", "vermek",
        "görmek", "bilmek", "istemek", "sevmek", "söylemek", "bakmak",
        "anlamak", "konuşmak", "yazmak", "okumak", "duymak", "beklemek",
        "başlamak", "bitirmek", "bulmak", "düşünmek", "çalışmak", "yaşamak",
        "güzel", "iyi", "kötü", "yeni", "eski", "büyük", "küçük", "uzun",
        "kolay", "zor", "hızlı", "yavaş", "mutlu", "üzgün", "yorgun",
        // Everyday nouns
        "ev", "iş", "okul", "üniversite", "araba", "yol", "para", "su",
        "yemek", "çay", "kahve", "ekmek", "kitap", "telefon", "bilgisayar",
        "internet", "mesaj", "resim", "fotoğraf", "video", "müzik", "film",
        "zaman", "saat", "gün", "hafta", "ay", "yıl", "sabah", "akşam",
        "gece", "arkadaş", "aile", "anne", "baba", "kardeş", "abla", "abi",
        "sevgi", "kalp", "hayat", "dünya", "ülke", "şehir", "Türkiye",
        "İstanbul", "Ankara", "İzmir", "Türk", "Türkçe", "kelime", "dil",
        // Common phrases (compound keys for bigrams)
        "iyigünler", "iyiakşamlar", "herşey", "kolaygelsin", "geçmişolsun",
        "allahın", "selamı", "en", "iyisi", "yanii", "yani", "hmm", "falan",
      ).distinct()

    private val turkishWordsNormalized: Array<String> =
      Array(turkishWords.size) { i -> normalizeTurkish(turkishWords[i]) }

    /** Accent-insensitive Turkish lookup: ğ→g, ü→u, ş→s, ı→i, ö→o, ç→c, İ→i. */
    private fun normalizeTurkish(text: String): String {
      val sb = StringBuilder(text.length)
      for (ch in text) {
        sb.append(
          when (ch) {
            'ğ' -> 'g'
            'ü' -> 'u'
            'ş' -> 's'
            'ı' -> 'i'
            'ö' -> 'o'
            'ç' -> 'c'
            'İ' -> 'i'
            else -> ch
          }
        )
      }
      return sb.toString().lowercase()
    }

    private val turkishBigrams: Map<String, List<String>> =
      mapOf(
        "merhaba" to listOf("nasılsın", "dostum", "efendim"),
        "nasılsın" to listOf("iyiyim", "sen", "nasılsın"),
        "iyiyim" to listOf("sen", "teşekkürler", "sağol"),
        "teşekkür" to listOf("ederim", "ler"),
        "teşekkürler" to listOf("çok", "dostum", "efendim"),
        "sağol" to listOf("dostum", "kardeşim", "çok"),
        "günaydın" to listOf("efendim", "iyigünler"),
        "iyi" to listOf("günler", "akşamlar", "geceler", "şanslar"),
        "kolay" to listOf("gelsin"),
        "geçmiş" to listOf("olsun"),
        "başarılar" to listOf("dilerim"),
        "hoşça" to listOf("kal", "kalin"),
        "görüşürüz" to listOf("dostum", "yarın"),
        "ben" to listOf("de", "bir", "iyiyim", "sana"),
        "sen" to listOf("nasılsın", "de", "bunu", "biliyor"),
        "biz" to listOf("gidelim", "yapalım", "gidiyoruz"),
        "çok" to listOf("güzel", "teşekkürler", "iyi", "az"),
        "ne" to listOf("yapıyorsun", "oldu", "kadar", "zaman"),
        "nasıl" to listOf("yani", "böyle", "istersen"),
        "neden" to listOf("yok", "böyle"),
        "bu" to listOf("ne", "nedir", "arada"),
        "tamam" to listOf("dostum", "hadi"),
        "hadi" to listOf("bakalım", "gidelim", "buyur"),
      )
  }
}
