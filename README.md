# 📱 Online4Tech — تطبيق التحكم في رسيفرات Enigma2

تطبيق أندرويد من **Online4Tech** للتحكم الكامل في رسيفرات **Enigma2** (Vu+ و Dreambox) من موبايلك — تيرمنال Telnet، أوامر محفوظة، قائمة قنوات، وواجهة الويب — كل ده من مكان واحد، وبالعربي.

[![الإصدار](https://img.shields.io/badge/الإصدار-1.0.0-blue)](https://github.com/online4tech/Online4Tech-App-v1/releases)
[![أندرويد](https://img.shields.io/badge/Android-7.0%2B-green)](https://github.com/online4tech/Online4Tech-App-v1/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-purple)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-orange)](https://developer.android.com/jetpack/compose)

---

## ⬇️ تحميل التطبيق

حمّل أحدث نسخة من صفحة **[الإصدارات (Releases)](https://github.com/online4tech/Online4Tech-App-v1/releases)** — ملف APK واحد، ثبّته على موبايلك مباشرة.

> **ملحوظة:** أول مرة تثبّت APK من خارج Google Play، الموبايل هيطلب منك السماح بـ "التثبيت من مصادر غير معروفة" — وافق وكمل التثبيت عادي.

**المتطلبات:**
- أندرويد 7.0 أو أحدث.
- الموبايل والرسيفر على نفس شبكة الواي فاي.

---

## ✨ المميزات

| الميزة | الوصف |
|---|---|
| 💻 **تيرمنال Telnet** | اتصال مباشر بالرسيفر (IP + بورت 23) مع تسجيل دخول تلقائي، وإرسال أي أمر، وعرض الناتج لحظيًا |
| ⭐ **أوامر محفوظة** | احفظ أوامر التثبيت والأوامر اللي بتستخدمها كتير، وشغّلها بضغطة واحدة |
| 📺 **القنوات** | تصفح القنوات والباقات من OpenWebif، وابحث عن قناة، وحوّل ليها مباشرة |
| 🌐 **OpenWebif** | افتح واجهة الويب الخاصة بالرسيفر من داخل التطبيق |
| 🧩 **Panel 2020** | افتح بانل Online4Tech من داخل التطبيق |
| 🔗 **مشاركة الأوامر** | شارك أي أمر Telnet من أي تطبيق (واتساب، تيليجرام...) وهيتفتح في التطبيق على طول |
| 🔄 **اتصال مستمر** | خدمة خلفية بتحافظ على جلسة Telnet شغالة حتى لو خرجت من التطبيق |

الواجهة **عربي بالكامل (RTL)** ومبنية بـ Jetpack Compose و Material3.

---

## ⚙️ الإعداد (أول مرة)

1. افتح التطبيق وادخل على **الإعدادات**.
2. اكتب **عنوان IP الرسيفر** (هتلاقيه في إعدادات الشبكة على الرسيفر).
3. اكتب **اسم المستخدم** (الافتراضي `root`) و**كلمة المرور** لو موجودة.
4. البورتات الافتراضية: **Telnet: 23** — **OpenWebif: 80** — **Panel: 2020**.
5. احفظ الإعدادات، واضغط **اتصال**.

> 💡 تقدر تعرف IP الرسيفر من: القائمة ← الإعدادات ← الشبكة، أو من صفحة الراوتر.

---

## 🚀 الاستخدام السريع

- **تثبيت بلجن:** انسخ أمر التثبيت من قناتنا على تيليجرام، والصقه في التيرمنال واضغط إرسال — أو شاركه مباشرة للتطبيق.
- **تشغيل أمر محفوظ:** من شاشة الأوامر المحفوظة اضغط على الأمر وهيتنفذ فورًا.
- **تغيير قناة:** افتح تبويب القنوات، ابحث عن القناة، واضغط عليها.
- **فتح البانل:** من القائمة اضغط "Panel 2020" وهيتفتح داخل التطبيق.

---

## 🛠️ البناء من المصدر

```bash
# المتطلبات: JDK 17 + Gradle 8.9 (الـ workflow بيجهزهم تلقائيًا)
git clone https://github.com/online4tech/Online4Tech-App-v1.git
cd Online4Tech-App-v1
./gradlew assembleDebug
# الـ APK هيطلع في: app/build/outputs/apk/debug/app-debug.apk
```

كل Push على فرع `main` بيبني الـ APK تلقائيًا (workflow: **Build Online4Tech APK**)، والـ APK بيكون متاح كـ Artifact من صفحة الـ Actions.

---

## 🔖 الإصدارات والتحديثات

- أي نسخة جديدة بتتنشر من صفحة **[Releases](https://github.com/online4tech/Online4Tech-App-v1/releases)**.
- عشان ننشر تحديث: نرفع رقم الإصدار في `app/build.gradle.kts` (بـ `versionName` و `versionCode`)، وبعدين نعمل Tag بالشكل `vX.Y.Z` وندفعه — الـ workflow بتاع الـ Release بيبني الـ APK وبينشره تلقائيًا في Release جديد:

```bash
git tag v1.0.1
git push origin v1.0.1
```

---

## 🔗 روابط Online4Tech

- 📢 **تيليجرام:** https://t.me/Online4tech
- 💬 **واتساب:** https://wa.me/201006699169
- 🌐 **الموقع:** https://online4tech.github.io/online4Tech/
- 🛍️ **المتجر:** https://sllr.co/online4tech
- 📸 **إنستجرام:** https://www.instagram.com/dreamb0xman/

---

## 📋 تفاصيل تقنية

- **الحزمة:** `com.online4tech.app` — **الإصدار:** 1.0.0 (versionCode 1)
- **اللغة:** Kotlin — **الواجهة:** Jetpack Compose + Material3
- **أقل إصدار أندرويد:** 7.0 (API 24) — **المستهدف:** Android 15 (API 35)
- **الصلاحيات:** الإنترنت، حالة الشبكة والواي فاي، خدمة أمامية (للحفاظ على الاتصال)، منع النوم (Wake Lock)، إشعارات

---

صُنع بحب ❤️ بواسطة **Online4Tech** — متجر رسيفرات Enigma2 (Vu+ / Dreambox) في مصر.
