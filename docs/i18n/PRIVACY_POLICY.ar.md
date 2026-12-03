# سياسة الخصوصية — SolarArc

**تاريخ السريان:** 2 ديسمبر 2026 · **معرّف الحزمة:** `io.appfactory.solararc` · **للتواصل:** support@appfactory.io

> **اللغات:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | **العربية**

---

## الملخص
صُمّم SolarArc وفق مبادئ صارمة تضع **الخصوصية أولاً والعمل دون إنترنت أولاً**. تبقى مواقع التصوير وخططك والمواقيت الفلكية ملكاً لك وحدك.

## 1. إصدار FOSS (F-Droid / IzzyOnDroid / GitHub Releases)
- **صفر وصول للإنترنت:** لا يصرّح إصدار FOSS عن أي إذن `INTERNET` في ملف AndroidManifest.
- **معالجة 100% على الجهاز:** جميع حسابات الشمس والقمر (جان ميوس وNOAA 1900–2100)، واتجاهات البوصلة، ومعادلات الظلال، وقاعدة بيانات المدن تعمل بالكامل على هاتفك.
- **صفر جمع للبيانات:** لا قياس عن بُعد، ولا تحليلات، ولا متتبعات.

## 2. إصدار Google Play
- **العمل دون إنترنت محفوظ:** تعمل جميع الحاسبات الفلكية وقواعد البيانات دون إنترنت أو حساب.
- **مزامنة سحابية اختيارية:** يمكنك تسجيل الدخول اختيارياً عبر Google أو البريد الإلكتروني وكلمة المرور لنسخ مواقعك المحفوظة وخططك وقواعد التنبيه احتياطياً بشكل مشفر عبر Firebase Auth وFirestore المعزول. لا نبيع بياناتك أو نشاركها أبداً.
- **التحكم في البيانات وحذف الحساب:** صدّر بياناتك إلى CSV/JSON في أي وقت، أو احذف حسابك وبياناتك السحابية نهائياً من **الإعدادات -> الحساب -> حذف الحساب**.

## 3. شرح الأذونات
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (اختياري):** يُستخدم محلياً على الجهاز فقط لجلب إحداثيات موقعك الحالي.
- **`CAMERA` (اختياري، Pro):** يُستخدم حصرياً لطبقة قوس السماء بالواقع المعزز CameraX دون تسجيل أو رفع أي صور.
- **`POST_NOTIFICATIONS` (اختياري):** يُستخدم عبر WorkManager لإرسال تذكيرات محلية للساعة الذهبية والساعة الزرقاء وشروق القمر.

## 4. التواصل
لاستفسارات الخصوصية، افتح تذكرة على [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) أو راسلنا عبر support@appfactory.io.
