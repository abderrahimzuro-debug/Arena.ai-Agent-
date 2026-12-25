# موارد مشروع Ilham — جهّزها المشرف (لا حاجة لأي بحث داخل المحادثة الثانية)

## قرارات متفق عليها
- كل النصوص (قرآن/أذكار/أدعية/أحاديث/أحكام/أذان) تُدمج offline داخل التطبيق.
- التلاوة الصوتية: تُحمَّل عند الطلب سورةً بسورة (تُنفَّذ في مهمة المصحف لاحقًا).
- الأحاديث: الصحيحة فقط، من مصدر موثّق (sakina-hadith-data المبني على "شاملة"، مع فحص سلامة).
- نبني نسخة Ilham كاملة أولًا؛ نسخة Flash لاحقًا.
- النموذج في المحادثة الثانية: برمجة فقط. كل المصادر/الأدوات جاهزة هنا.

## الاعتماديات (Dependencies) — استخدم هذه بالضبط
- Kotlin 1.9.24 ، AGP 8.5.2 ، Gradle 8.7 ، compileSdk=targetSdk=35 ، minSdk=24.
- Jetpack Compose BOM 2024.09.00 (أو أحدث متوافق).
- التنقّل: androidx.navigation:navigation-compose:2.7.7
- التفضيلات: androidx.datastore:datastore-preferences:1.1.1
- الأوقات: com.batoulapps.adhan:adhan2:0.0.5  (رخصة MIT)
- (لاحقًا) Media3 للتلاوة، Room لقواعد البيانات.

## مصادر البيانات الموثوقة (للمهام القادمة — جاهزة للاستخدام)
- القرآن (نص): Tanzil Uthmani v1.1 — CC BY 3.0. من: https://tanzil.net/download
  مرجع دراسة: github.com/mrafik92/quran-android (GPL — دراسة فقط، لا نسخ كود).
- الأذكار والأدعية (حصن المسلم):
  - github.com/getmochi/fortress-of-the-muslim  (adhkar.json — صباح/مساء موثوق)
  - github.com/sehalhussain/Hadith-Dua-assets  (duas-adhkar-hisnul-muslim.json)
- الأحاديث الصحيحة: github.com/msayed-io/sakina-hadith-data
  (قواعد SQLite من "شاملة 1448"، موثّقة ومتحقق منها مع checksum).
  ⚠ تجنّب AhmedBaset/hadith-json (مأخوذ من sunnah.com بدون إذن).
- الأذان الصوتي: assets/adhan.wav (بديل مولّد مؤقت، خالٍ من أي قيود حقوق).
  للاستبدال بأذان صوتي حقيقي مرخّص من Wikimedia Commons:
  • "Beautiful Adhan by Adam-synagda" (CC0)
  • "Short adhan by Aishatu98" (CC0)
  • "Adhan by Andrewler" (CC BY-SA 4.0 — يلزم نسب)
  • "The Adhan, Aaqib Azeez by Atcovi" (CC BY-SA 4.0 — يلزم نسب)
  (مصدر مرجعي للأسماء: تطبيق Khalidmamdou7/prayer-app)

## تحذيرات الرخص
- لا تنسخ كودًا من مشاريع GPL (مثل quran/quran_android) — دراسة فقط.
- احترم رخص المصادر وانسب عند الحاجة.
- لا تستخدم بيانات من مصادر بدون إذن/ترخيص واضح.

## تطبيقات مرجعية (للدراسة فقط)
- HassanAhmedshm/Muslim-Hub (MIT) — معماري متكامل offline.
- tahamostafa305/Azan (طه أذان والقرآن).
- AmineMED91/Adhan_islamic — هيكل نظيف بـ Compose.

## البناء التلقائي (CI)
- .github/workflows/build.yml:
  checkout@v4 → setup-java@v4 (temurin 17) → gradle/actions/setup-gradle@v6
  → ./gradlew assembleDebug → upload-artifact@v4 (ilham-debug-apk).
