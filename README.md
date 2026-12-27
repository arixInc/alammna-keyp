<div dir="rtl" align="center">

<img src="docs/screenshots/app_icon.png" alt="Tashkeel Key Icon" width="112" />

# Tashkeel Key — تَشكيل كيب

**لوحة مفاتيح أندرويد عربية وإنجليزية أنيقة مع تشكيل عربي تلقائي فوري 100% أوفلاين (حركات Unicode حقيقية) + نطق النص (TTS).**

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-D6A85F?style=for-the-badge&logo=android&logoColor=010101)](https://github.com/arixInc/alammna-keyp)
[![Language](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-1B1B1B?style=for-the-badge&logo=kotlin&logoColor=D6A85F)](https://kotlinlang.org)
[![Offline](https://img.shields.io/badge/Offline-100%25%20No%20Network-000000?style=for-the-badge&logoColor=D6A85F)](https://github.com/arixInc/alammna-keyp)
[![License](https://img.shields.io/badge/License-MIT-D6A85F?style=for-the-badge)](LICENSE)

<br>

### <img src="docs/icons/download.svg" width="20" height="20" align="absmiddle" /> [تحميل التطبيق مباشرة (أحدث إصدار APK)](https://github.com/arixInc/alammna-keyp/releases/latest)

**الإصدار:** `v1.1.0` · **الحجم:** ~15 MB · **المتطلبات:** Android 7.0 (API 24) أو أحدث

<br>

<img src="docs/screenshots/showcase_banner.png" alt="Tashkeel Key Showcase" width="100%" />

</div>

---

<div dir="rtl">

## <img src="docs/icons/camera.svg" width="22" height="22" align="absmiddle" /> لقطات شاشة من التطبيق

| 1. شاشة التفعيل والتجربة المباشرة | 2. معاينة الكيبورد وتخصيص المظهر |
| :---: | :---: |
| <img src="docs/screenshots/01_onboarding.png" alt="شاشة التفعيل والتجربة" width="260" /> | <img src="docs/screenshots/02_keyboard_preview.png" alt="معاينة وتخصيص الكيبورد" width="260" /> |
| تضم هوية التطبيق **`Tashkeel Key`** ومؤشر الحالة الحي (`مفعّل / معيّن`) مع خطوتي التفعيل السريع وحقل تجربة مباشرة لاختبار التشكيل الفوري مع أمثلة جاهزة. | **معاينة حيّة** للكيبورد داخل الإعدادات تتحدث فوراً مع كل تعديل: نمط الألوان (الذهبي الفاخر / أسود خالص / داكن دافئ)، ارتفاع المفاتيح، استدارة الحواف، حجم الخط، وصف الأرقام. |

| 3. إعدادات التشكيل والتفاعل | 4. الكتابة الذكية وإدارة البيانات |
| :---: | :---: |
| <img src="docs/screenshots/03_tashkeel_settings.png" alt="إعدادات التشكيل والتفاعل" width="260" /> | <img src="docs/screenshots/04_smart_and_data.png" alt="الكتابة الذكية وإدارة البيانات" width="260" /> |
| التحكّم الكامل بوضع التشكيل التلقائي (**فوري مع كل حرف** أو **عند إتمام الكلمة بالمسافة**)، صف الأرقام، إطار المفاتيح، شريط الحركات اليدوية، الاهتزاز، صوت النقر، ومعاينة الحرف. | تفعيل/تعطيل **اقتراحات الكلمات**، **تحريك المؤشر بزر المسافة**، تكبير الحرف الأول بالإنجليزي، النقطة المزدوجة بالمسافة، بالإضافة لبطاقة **إدارة البيانات والقاموس** لمسح الكلمات المتعلّمة أو إعادة الضبط. |

---

## <img src="docs/icons/sparkles.svg" width="22" height="22" align="absmiddle" /> لماذا Tashkeel Key؟

معظم لوحات المفاتيح العربية إمّا تفتقد للتشكيل التلقائي، أو تعتمد على خوادم إنترنت بطيئة. **Tashkeel Key** يدمج محرك تشكيل سياقي يعمل بالكامل **محلياً داخل الهاتف وبدون إنترنت**، ويخرج **حركات Unicode حقيقية** (`\u064B-\u0652`, `\u0670`) تظهر لدى جميع المستقبلين في واتساب وتيليجرام وإنستغرام والملاحظات وأي تطبيق آخر.

---

## <img src="docs/icons/layers.svg" width="22" height="22" align="absmiddle" /> أبرز المميزات

### <img src="docs/icons/type.svg" width="18" height="18" align="absmiddle" /> 1. تشكيل عربي تلقائي فوري (أوفلاين 100%)
- يعتمد على ملف الخط `TashkeelKitab.ttf` (أكثر من **293,810 قاعدة OpenType GSUB**) ويحوّل المخرجات محلياً إلى حركات **Unicode حقيقية**.
- يقرأ سياق الجملة (آخر 3 كلمات قبل المؤشر) لضبط بنية الكلمة والإعراب.
- وضعان للتشكيل:
  - **التشكيل الفوري أثناء كل حرف** (لحظياً أثناء الكتابة).
  - **التشكيل عند إتمام الكلمة بالمسافة** أو علامات الترقيم.
- زر تشغيل/إيقاف سريع بلمسة واحدة من الشريط العلوي للكيبورد.
- **تحرير وتعديل ذكي للحركات:** زر الحذف `⌫` يحذف **الحركة فقط** إذا كانت آخر عنصر في الكلمة دون مسح الكلمة، واختيار حركة جديدة يستبدل الحركة السابقة فقط في مكانها (مع الحفاظ على الشدة).
- شريط حركات يدوية اختياري (`َ  ُ  ِ  ْ  ّ  ً  ٌ  ٍ  ٰ`).
- **تصحيح تشكيل العبارات الشائعة (`TashkeelPhraseCorrector`):** طبقة تصحيح ذكية لأكثر من **110 عبارة عربية يومية** و**35 كلمة مفردة** لضبط التشكيل بدقة أعلى.

### <img src="docs/icons/lightbulb.svg" width="18" height="18" align="absmiddle" /> 2. اقتراحات كلمات وتوقع ذكي
- قاموس محلي مدمج يضم **741 كلمة عربية** (فصحى + لهجات يومية) و**506 كلمة إنجليزية**.
- توقع الكلمة التالية (`Bigrams`) بعد أكثر من **145 سياقاً** عربياً وإنجليزياً شائعاً.
- مطابقة مرنة للهمزات والأخطاء الشائعة (`أ / إ / آ → ا`، `ة → ه`، `ى → ي`).
- يتعلم كلماتك المستخدمة تلقائياً ويحفظها محلياً (مع خيار مسح القاموس الشخصي من الإعدادات).

### <img src="docs/icons/smile.svg" width="18" height="18" align="absmiddle" /> 3. لوحة إيموجي وزخرفة و Kaomoji شاملة
- **8 تبويبات منظمة:** الأخيرة، وجوه وأشخاص، قلوب وإيماءات، **رموز إسلامية وزخرفة وأعلام** (`﷽` `ﷺ` `ﷻ` `﴿ ﴾` `« »` `✦` `❖`)، حيوانات وطبيعة، طعام وشراب، أنشطة وأشياء، و**Kaomoji**.
- شريط فلترة سريعة بلمسة واحدة: `ضحك` · `حب` · `دعاء` · `تهاني` · `نار` · `زخرفة` · `كاوموجي`.
- حفظ تلقائي لآخر الإيموجيات المستخدمة محلياً.

### <img src="docs/icons/clipboard.svg" width="18" height="18" align="absmiddle" /> 4. سجل الحافظة (حتى 1000 عنصر)
- يحفظ آخر **1000 نص منسوخ** محلياً داخل الجهاز.
- إمكانية **التثبيت (Pin)** للعناصر المهمة، اللصق بلمسة، الحذف الفردي، أو مسح الكل.
- شريط لصق سريع يظهر أعلى الكيبورد عند نسخ أي نص جديد.

### <img src="docs/icons/sliders.svg" width="18" height="18" align="absmiddle" /> 5. أدوات تحرير سريعة
- أزرار جاهزة داخل الكيبورد: **تحديد الكل**، **نسخ**، **قص**، **لصق**.
- أسهم تحريك المؤشر يميناً/يساراً مع دعم الضغط المطول والقفز لبداية/نهاية النص.
- **تحريك المؤشر بالسحب على زر المسافة** يميناً ويساراً بدقة.

### <img src="docs/icons/volume.svg" width="18" height="18" align="absmiddle" /> 6. أصوات وتجربة كتابة احترافية
- أصوات نقر مخصصة بأسلوب **iOS** منفصلة لكل نوع مفتاح (الحروف، الحذف، الإدخال، المسافة) عبر `SoundPool` باستجابة فورية.
- اهتزاز لمسي قابل للتخصيص (**خفيف / متوسط / قوي**).
- نقطة تلقائية عند النقر المزدوج على المسافة، وتكبير الحرف الأول تلقائياً في اللغة الإنجليزية.
- نافذة معاينة مكبّرة للحرف عند الضغط، والضغط المطول للهمزات والحروف البديلة.

### <img src="docs/icons/palette.svg" width="18" height="18" align="absmiddle" /> 7. تصميم فاخر وقابل للتخصيص بالكامل
- نظام ألوان **Black & Champagne Gold** (`#010101` · `#1B1B1B` · `#D6A85F` · `#F5F5F5` · `#A0A0A0` · `#303030`).
- **معاينة مباشرة** للكيبورد داخل شاشة الإعدادات أثناء تعديل الخيارات:
  - **نمط الألوان:** الذهبي الفاخر / أسود خالص (AMOLED) / داكن دافئ.
  - **ارتفاع المفاتيح:** مضغوط / قياسي / كبير.
  - **استدارة الحواف:** حاد / ناعم / دائري.
  - **حجم خط المفاتيح:** صغير / متوسط / كبير.
  - إظهار/إخفاء **صف الأرقام العلوي** و**إطار المفاتيح** و**شريط الحركات اليدوية**.
- بطاقة **إدارة البيانات والقاموس** لمسح الكلمات المتعلّمة أو إعادة ضبط الإعدادات الافتراضية.

### <img src="docs/icons/mic.svg" width="18" height="18" align="absmiddle" /> 8. تحويل النص إلى كلام (Text-to-Speech)
- قراءة النصوص العربية والإنجليزية صوتياً مباشرة من داخل لوحة المفاتيح **أوفلاين 100%** مع اكتشاف تلقائي للغة (يقرأ النص المحدد إن وُجد أو آخر نص قبل المؤشر).

---

## <img src="docs/icons/smartphone.svg" width="22" height="22" align="absmiddle" /> طريقة التحميل والتثبيت والتفعيل

1. حمّل ملف APK من صفحة [الإصدارات (Releases)](https://github.com/arixInc/alammna-keyp/releases/latest).
2. ثبّت التطبيق على جهازك (اسمح بالتثبيت من مصادر غير معروفة إن طُلب منك).
3. افتح تطبيق **Tashkeel Key** واتّبع الخطوتين الموضحتين داخل الشاشة الرئيسية:
   - **الخطوة 1:** اضغط على **فتح إعدادات لوحات المفاتيح** وفعّل خيار **Tashkeel Key**.
   - **الخطوة 2:** اضغط على **اختيار لوحة المفاتيح** وعيّن **Tashkeel Key** كلوحة افتراضية.
4. جرّب الكتابة مباشرة في حقل التجربة داخل التطبيق أو في أي تطبيق آخر.

> <img src="docs/icons/shield.svg" width="16" height="16" align="absmiddle" /> **خصوصية 100%:** التطبيق لا يطلب إذن الإنترنت إطلاقاً (`No INTERNET permission`)؛ جميع عمليات التشكيل والاقتراحات والحافظة والنطق الصوتي تتم محلياً على جهازك فقط.

---

## <img src="docs/icons/folder.svg" width="22" height="22" align="absmiddle" /> هيكل المشروع

```text
app/src/main/
├── assets/
│   └── TashkeelKitab.ttf          # خط قواعد التشكيل السياقي (OpenType GSUB)
├── java/com/example/
│   ├── MainActivity.kt            # الواجهة الرئيسية والتفعيل والتجربة
│   ├── SettingsActivity.kt        # شاشة إعدادات الكيبورد
│   ├── data/
│   │   ├── KeyboardSettings.kt    # نماذج الإعدادات والتخصيص
│   │   └── SettingsRepository.kt  # حفظ الإعدادات عبر DataStore
│   ├── engine/
│   │   ├── TashkeelEngine.kt      # محرك قراءة GSUB وتحويله إلى Unicode
│   │   ├── TashkeelPhraseCorrector.kt # تصحيح تشكيل العبارات الشائعة
│   │   ├── TashkeelTextUtils.kt   # معالجة النص والسياق والحركات
│   │   └── SuggestionsEngine.kt   # محرك الاقتراحات وتعلّم الكلمات
│   ├── ime/
│   │   ├── AlamnaInputMethodService.kt  # خدمة لوحة المفاتيح والصوت والاهتزاز
│   │   ├── ImeStateController.kt        # إدارة حالة الكتابة والتشكيل والتحرير
│   │   ├── KeyboardLayouts.kt           # تخطيطات العربي والإنجليزي والرموز
│   │   ├── KeyboardView.kt              # واجهة لوحة المفاتيح الرئيسية
│   │   ├── EmojiPicker.kt               # لوحة الإيموجي والزخرفة و Kaomoji
│   │   ├── ClipboardHistory.kt          # سجل الحافظة (1000 عنصر)
│   │   ├── QuickToolsPanel.kt           # لوحة أدوات التحرير وتحريك المؤشر
│   │   └── KeyboardTtsHelper.kt         # ميزة تحويل النص إلى كلام (TTS)
│   └── ui/
│       ├── MainScreen.kt          # شاشات التطبيق والتخصيص وإدارة البيانات
│       ├── MainViewModel.kt       # إدارة الحالة
│       └── theme/                 # نظام ألوان Black & Champagne Gold والخطوط
└── res/
    ├── font/                      # خطوط التطبيق
    ├── raw/                       # أصوات الكيبورد (default/delete/enter/space)
    ├── values/strings.xml         # النصوص
    └── xml/method.xml             # تعريف خدمة InputMethodService
```

---

## <img src="docs/icons/cpu.svg" width="22" height="22" align="absmiddle" /> التقنيات المستخدمة

- **Kotlin** + **Jetpack Compose** + **Material 3**
- **Android InputMethodService** مع دعم **Lifecycle / SavedStateRegistry**
- **DataStore Preferences** لحفظ الإعدادات والتخصيص
- **Pure-Kotlin OpenType GSUB Shaper** (`TashkeelEngine`) بدون أي اتصال بالشبكة
- **Android TextToSpeech (TTS)** أوفلاين
- **SoundPool** لتشغيل أصوات المفاتيح بدون تأخير

---

## <img src="docs/icons/terminal.svg" width="22" height="22" align="absmiddle" /> بناء المشروع محلياً

```bash
git clone https://github.com/arixInc/alammna-keyp.git
cd alammna-keyp
./gradlew assembleRelease
```

---

## <img src="docs/icons/user.svg" width="22" height="22" align="absmiddle" /> المطور والشكر

- **المطور:** **arixInc**
  - GitHub: [@arixInc](https://github.com/arixInc)
  - المستودع: [arixInc/alammna-keyp](https://github.com/arixInc/alammna-keyp)
- **محرك خط التشكيل:** شكر وتقدير لمشروع [Tashkeel Kitab (iEasyBooks)](https://tashkeel-kitab.ieasybooks.com/) لتوفير خط `TashkeelKitab.ttf`.

---

## <img src="docs/icons/file-text.svg" width="22" height="22" align="absmiddle" /> الترخيص

هذا المشروع مرخص بموجب رخصة [MIT License](LICENSE).

</div>

---

## English Summary

**Tashkeel Key** is a 100% offline Android keyboard (Kotlin & Jetpack Compose) featuring real-time contextual Arabic diacritization (`Unicode` harakat via `TashkeelKitab.ttf` OpenType GSUB rules) with common phrase correction (`TashkeelPhraseCorrector`), built-in offline Text-to-Speech (TTS), smart AR/EN word suggestions & next-word predictions, an 8-tab Emoji/Islamic-symbols/Kaomoji picker, a 1000-item persistent clipboard history, quick text-editing tools, spacebar cursor control, custom iOS-style key sounds, and full visual customization in a minimalist **Black & Champagne Gold** theme.

- **Download Latest APK:** [Releases](https://github.com/arixInc/alammna-keyp/releases/latest)
- **Developer:** [arixInc](https://github.com/arixInc)
- **License:** [MIT](LICENSE)
