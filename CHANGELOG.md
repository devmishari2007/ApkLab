# سجل التغييرات / Changelog

## v2.2.1
- إصلاح دمج موارد AAR: دمج بأولوية حتمية (التطبيق ثم المكتبات
  بترتيبها) وإزالة تعريفات values المكررة قبل aapt2، فيزول تعارض
  styleable/SearchView بين AppCompat وMaterial. رسالة خطأ البناء
  سطر عربي واحد وخطوة تالية، والتفاصيل الخام تحت نسخ التفاصيل.
- «تنزيل كل الحزم مسبقًا»: كل الكتالوج (أدوات بناء + مكتبات
  وتبعيات AndroidX) دفعة واحدة بتقدم إجمالي واستئناف وبصمات، في
  مخزن مشترك دائم بين كل المشاريع، مع حالة كل حزمة والمساحة
  المستخدمة والحجم الكلي قبل البدء. بعدها بناء Java أوفلاين كامل.
- AAR resource merge fix: deterministic priority merge (app, then
  libraries in order) deduplicating values definitions before aapt2,
  removing the styleable/SearchView conflict between AppCompat and
  Material. Build errors are one plain line plus a next step; raw
  detail lives under copy-details only.
- "Download all packages in advance": the whole catalog (build
  tools + libraries + AndroidX transitive deps) in one resumable,
  hash-verified pass into a shared persistent store, with per-package
  state, used space, and total size shown before starting. Java
  builds are then fully offline.

## v2.2
- مشاريع السورس: استيراد ZIP بفك آمن، شجرة ملفات وبحث وتحرير، كشف نوع
  المشروع، تصدير ZIP معدّل.
- تحميلات المكتبات: كتالوج رسمي المصدر بالحجم والبصمة، تنزيل بضغطة مع
  استئناف وتحقق، ورابط مباشر من المستخدم.
- بناء APK كامل على الهاتف لمشاريع Java: aapt2 وD8 مضمّنان، ECJ
  وandroid.jar ينزّلان مرة واحدة ثم بناء أوفلاين، توقيع بمفتاح داخل
  التطبيق وسجل بناء عربي. Kotlin/Gradle الكامل مؤجل ومصرّح به.
- Source projects: safe ZIP import, file tree/search/edit, project-type
  detection, edited-ZIP export.
- Library downloads: official-source catalog with size and SHA-256,
  one-tap resumable verified downloads, user direct links.
- Full on-device APK builds for Java projects: bundled aapt2 and D8,
  ECJ and android.jar downloaded once then offline builds, in-app
  signing key, Arabic build log. Full Kotlin/Gradle is deferred and
  stated as such.

## v2.1
- سورس مكتمل يبني أوفلاين: `./fetch-deps.sh` بضغطة واحدة ينزّل كل
  المكتبات والحزم الكبيرة مرة واحدة مع استئناف وبصمة SHA-256 لكل حزمة،
  محفوظة محليًا خارج نواتج البناء، وإعادة تشغيله لا تعيد تنزيل السليم،
  والفشل يظهر بالعربية باسم الحزمة وخطوة الإصلاح. بعدها
  `./build.sh --offline` بناء كامل بدون شبكة.
- Gemini: حقول طلب حسب جيل النموذج (thinkingLevel لجيل 3+،
  thinkingBudget لجيل 2.5) مع سلّم تراجع عند HTTP 400، وبطاقة عربية
  واضحة عند 403 فوترة/طبقة مجانية تشرح أن المشكلة حساب Google لا
  التطبيق مع الخطوة التالية، وGroq/OpenRouter الافتراضي المجاني عند
  غياب مفتاح Gemini شغال.
- Complete offline-buildable source: one `./fetch-deps.sh` downloads
  every library once with resume and per-package SHA-256, kept locally
  outside build output; re-running fetches nothing already valid, and
  failures name the package and the fix in Arabic. Then
  `./build.sh --offline` builds with no network.
- Gemini: per-generation request fields (thinkingLevel for 3+,
  thinkingBudget for 2.5) with an HTTP 400 fallback ladder, a clear
  Arabic billing/free-tier 403 card explaining the Google account —
  not the app — is the problem, and Groq/OpenRouter as the free
  default when no working Gemini key exists.

## v2.0
- قسم «معلوماتي» في «حول»: Dev Mishari وروابط التواصل وزر GitHub
  لهذا المستودع، بأيقونات ملونة.
- «My info» section under About: Dev Mishari, contact links and a
  GitHub button for this repository, with colour icons.

## v1.9
- ترتيب وتخفيف وأداء: رئيسية خفيفة، شريط سفلي ودرج «المزيد» بمجموعات،
  إعدادات فئات بصفحات فرعية، صفحات ثقيلة تُبنى عند أول فتح.
- Reorganisation and performance: light home, bottom bar and grouped
  drawer, category settings, heavy pages built lazily.

## v1.8
- لوحة تحكم، تطبيقات الجهاز، لوحتا ملفات، تلوين صياغة، مقارنة Diff،
  SQLite وPDF وSVG وELF، سلة تغييرات، محول ألوان، متصفح ويب.
- Dashboard, installed apps, dual-pane files, syntax highlighting, diff,
  SQLite/PDF/SVG/ELF viewers, changes trash, colour converter, browser.

## v1.7
- قسم الصفحات مع معاينة بصرية وتوليد سورس قريب، فكّ dex إلى مجلد
  Smali، حزمة معرفة عربية مدمجة أوفلاين.
- Pages section with visual preview and near-source generation, dex to
  Smali folder, bundled offline Arabic knowledge pack.

## v1.6
- استبدال بملف شامل، إعادة تسمية أي شيء وحزمة، فحص أوفلاين شامل،
  مكتبة وصفات عربية أوفلاين.
- Replace-with-file everywhere, rename anything and package, full offline
  audit, offline Arabic recipes library.

## v1.5
- تحرير Smali وAXML وresources.arsc وHex حقيقي، مقارنة مشروعين.
- Real Smali, AXML, resources.arsc and hex editing; project comparison.

## v1.4
- مساعد محلي أوفلاين، نموذج أوفلاين يدوي التنزيل، مستكشف كلاسات
  ودوال، مدير ملفات داخل APK، تغييرات معلقة وإعادة بناء.
- Offline local assistant, manually downloaded offline model, class and
  method explorer, in-APK file manager, pending changes and rebuild.

## v1.0
- أول إصدار: مشاريع APK، فحص وتقرير، أدوات، توقيع بمفتاحك.
- First release: APK projects, inspection and report, tools, sign with
  your own key.
