# Ilham — إلهام

تطبيق أندرويد عربي (RTL) للصلاة والقرآن والأذكار والأدعية والأحاديث، مبني بـ Kotlin وJetpack Compose.

## الأقسام

| القسم | الوصف | الحالة |
|---|---|---|
| **الصلاة** | مواقيت الصلاة محسوبة محليًا (طريقة رابطة العالم الإسلامي MWL، ومذهب العصر شافعي أو حنفي)، والتاريخ الهجري، والعد التنازلي للصلاة القادمة، وتنبيه الأذان عند الوقت مع صوت أذان مضمّن. الموقع: افتراضي (مكة)، أو يدوي، أو GPS. | مكتمل |
| **المصحف** | نص القرآن الكريم بالرسم العثماني، مع قائمة السور وآخر آية مقروءة. التلاوة تُحمَّل عند الطلب لكل سورة وتُحفظ على الجهاز للاستماع دون اتصال. | مكتمل |
| **الأذكار** | أذكار الصباح والمساء وأذكار اليوم، مع عداد يومي يُعاد ضبطه مع بداية يوم جديد. | مكتمل |
| **الأدعية** | حصن المسلم: 7 مقاطع و36 فئة و170 عنوانًا و367 دعاءً، مع النص العربي، والنطق والترجمة عند الطلب. | مكتمل |
| **الأحاديث** | رياض الصالحين، الكتابان 15 و16 (103 حديثًا)، مع الراوي والباب والمرجع. | مكتمل |
| **التحفيظ** | شاشة مكانها محجوز. | قيد الإعداد |
| **التحدي** | شاشة مكانها محجوز. | قيد الإعداد |

## البناء والتشغيل

المتطلبات:
- JDK 17
- Android SDK (compileSdk 35، minSdk 24)

الأوامر:

```bash
./gradlew assembleDebug   # بناء APK للتطوير
./gradlew test            # اختبارات الوحدة (JVM)
```

ملف APK يُنتج في `app/build/outputs/apk/debug/`.

الإصدارات الأساسية: Kotlin 1.9.24، AGP 8.5.2، Gradle 8.7، Compose BOM 2024.09.00، و`com.batoulapps.adhan:adhan2:0.0.5` لحساب المواقيت.

> ملاحظة: بناء الإصدار النهائي (release) يتطلب إعداد توقيع (signing config) غير موجود حاليًا في المشروع.

## التكامل المستمر (CI)

ملف `.github/workflows/build.yml` يعمل عند كل `push` و`pull_request`:
1. تثبيت JDK 17 وGradle.
2. تشغيل `./gradlew assembleDebug test`.
3. رفع APK كـ artifact باسم `ilham-debug-apk`.

## مصادر البيانات والإسناد

- **نص القرآن الكريم:** مشروع تنزيل Tanzil Project، النص العثماني الإصدار 1.1، بترخيص [Creative Commons Attribution 3.0](https://creativecommons.org/licenses/by/3.0/)، من <https://tanzil.net>. النص محفوظ كما هو دون تعديل، والبيانات الوصفية ضمن الملف من Tanzil Quran Metadata 1.0. المصدر المستخدم: `ahmed3bead/muslim-companion-data` (الوسم `v1`).
- **التلاوة الصوتية:** تُحمَّل من `cdn.islamic.network` بصوت مشاري راشد العفاسي (128 kbps). للاستخدام الشخصي والتعليمي فقط.
- **الأذكار:** حصن المسلم (الباب 27)، عبر مشروع [getmochi/fortress-of-the-muslim](https://github.com/getmochi/fortress-of-the-muslim). استُبعدت أربعة أذكار ضعيفة السند. المستودع لا يذكر ترخيصًا صريحًا في README، والاستخدام هنا بقرار من مالك المشروع، ولم يُتحقق من ترخيص صريح.
- **الأدعية:** حصن المسلم، عبر [sehalhussain/Hadith-Dua-assets](https://github.com/sehalhussain/Hadith-Dua-assets)، وهو مرخّص open-source.
- **الأحاديث:** رياض الصالحين، الكتابان 15 و16، عبر [sehalhussain/Hadith-Dua-assets](https://github.com/sehalhussain/Hadith-Dua-assets).
- **صوت الأذان:** `assets/adhan.wav` صوت مولّد مؤقت خالٍ من قيود الحقوق (انظر `RESOURCES.md`).
- **مكتبة الأوقات:** [batoulapps/adhan-kotlin](https://github.com/batoulapps/adhan-kotlin)، بترخيص MIT.

الملف `RESOURCES.md` يحتوي على قائمة المصادر والتراخيص الكاملة.

## البيانات المضمنة

- `app/src/main/assets/quran/quran_uthmani_v1.json`
- `app/src/main/assets/adhkar/fortress-of-the-muslim-adhkar.json`
- `app/src/main/assets/duas/duas-adhkar-hisnul-muslim.json`
- `app/src/main/assets/hadith/riyad-salihin-books15-16.json`
- `app/src/main/res/raw/adhan.wav`

## ملاحظات الترخيص

هذا المشروع لا يحمل ترخيصًا بعد. يرجى مراجعة تراخيص المصادر أعلاه قبل أي نشر تجاري أو توزيع.
