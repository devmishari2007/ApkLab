# مختبر APK — APK Lab

**أدوات هندسة تطبيقاتك من هاتفك: فحص وتحرير وبناء وتوقيع ملفات APK**
**APK engineering tools on your phone: inspect, edit, rebuild and sign APK files**

مختبر APK تطبيق عربي (RTL) لمن يطوّر تطبيقاته بعيدًا عن كمبيوتره: يفتح
ملف APK كمشروع، يعرض كلاساته وملفاته وصفحاته وصلاحياته وتوقيعه،
ويحرّر Smali وAXML وresources.arsc والنصوص، ثم يعيد البناء ويوقّع
بمفتاحك أنت. الصلاحية الوحيدة INTERNET، لمزودي المساعد بمفاتيحك
الخاصة فقط.

APK Lab is an Arabic (RTL) app for developers away from their computer:
open an APK as a project, browse its classes, files, pages, permissions
and signature, edit Smali, AXML, resources.arsc and strings, then rebuild
and sign with your own key. Its only permission is INTERNET, used solely
for assistant providers with your own API keys.

## حدود الاستخدام / Intended use

- لتطبيقاتك أنت أو ما صرّح لك صاحبه بتعديله فقط.
- For your own apps, or apps you are authorized to modify, only.
- لا فكّ حماية أو تراخيص، ولا انتحال توقيع، ولا فكّ تشفير بدون مفتاحك.
  التوقيع بمفتاح جديد يجعل النسخة لا تُثبّت كتحديث فوق الأصلية،
  والتطبيق يقول ذلك صراحة قبل البناء.
- No protection or license bypass, no signature impersonation, and no
  decryption without your key. Signing with a new key means the result
  will not install as an update over the original, and the app says so
  plainly before building.

## المزايا / Features

- **مشاريع**: كل APK مشروع محفوظ بمحادثاته وتغييراته المعلقة؛ الأصلي
  لا يُمسّ أبدًا، والتعديلات تُطبّق عند البناء فقط.
- **Projects**: each APK is a saved project with its chats and pending
  changes; the original is never touched, edits apply only at build time.
- **مستكشف كلاسات ودوال** من DEX مباشرة، مع بحث و«من يستدعيها؟».
- **Class and method explorer** straight from DEX, with search and xrefs.
- **تحرير حقيقي**: Smali (فك/تجميع)، AXML والمانيفست، resources.arsc،
  Hex، نصوص DEX، إعادة تسمية كلاس/دالة/حقل وحزمة.
- **Real editing**: Smali (disassemble/assemble), AXML and manifest,
  resources.arsc, hex, DEX strings, rename class/method/field/package.
- **قسم الصفحات**: أنشطة وتخطيطات التطبيق مع معاينة بصرية تقريبية
  وتوليد مشروع بداية قريب البنية.
- **Pages section**: the app's activities and layouts with an approximate
  visual preview and near-structure starter-project generation.
- **تطبيقات الجهاز** وفحص أوفلاين ومقارنة مشروعين ووصفات عربية أوفلاين.
- **Installed apps**, offline audit, project comparison, offline Arabic recipes.
- **مساعد محلي** بحزمة معرفة عربية مدمجة، ونموذج أوفلاين اختياري
  يُنزَّل يدويًا فقط، ومزودون سحابيون بمفاتيحك المشفرة على الجهاز.
- **Local assistant** with a bundled Arabic knowledge pack, an optional
  offline model downloaded manually only, and cloud providers using your
  own keys encrypted on-device.
- **توقيع**: إنشاء/استيراد مخزن PKCS12 وتوقيع v1+v2+v3 بمكتبة apksig
  الرسمية، والتحقق من توقيع أي APK.
- **Signing**: create/import a PKCS12 keystore, sign v1+v2+v3 with the
  official apksig library, and verify any APK signature.

## الخصوصية / Privacy

- مفاتيح المزودين مشفرة بـ Android Keystore ولا تغادر جهازك إلا إلى
  المزود الذي اخترته.
- Provider keys are encrypted with the Android Keystore and leave your
  device only to the provider you chose.
- النموذج الأوفلاين لا يُنزَّل تلقائيًا أبدًا؛ التنزيل بزر صريح مع
  الحجم الدقيق.
- The offline model is never downloaded automatically; it is an explicit
  tap with the exact size shown.

## البناء / Building

المتطلبات: JDK 17 وAndroid SDK (platform 34، build-tools 34). لا Gradle.
لا توجد ثنائيات في المستودع. **ضغطة واحدة أول مرة بالنت**:
`./fetch-deps.sh` ينزّل كل المكتبات والحزم الكبيرة من مصادرها الرسمية
(Google Maven / Maven Central) مع استئناف عند الانقطاع، ويتحقق من بصمة
SHA-256 لكل حزمة، ويحفظها محليًا في `libs/` خارج نواتج البناء فلا
تُحذف بالتنظيف. إعادة تشغيله لا تعيد تنزيل الموجود السليم، وأي فشل
يظهر برسالة عربية باسم الحزمة وخطوة الإصلاح. **بعدها بناء أوفلاين
كامل أي وقت** بدون شبكة. `assets/knowledge.pack` تُولَّد محليًا من
`tools/make_knowledge_pack.py`.

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34).
No Gradle. No binaries are committed. **One command, once, online**:
`./fetch-deps.sh` downloads every library from its official repository
(Google Maven / Maven Central) with resume on interruption, verifies
each SHA-256, and keeps them locally in `libs/`, outside build output,
so cleaning never deletes them. Re-running downloads nothing already
valid, and any failure names the package with the fix step. **After
that, full offline builds any time.** `assets/knowledge.pack` is
generated locally by `tools/make_knowledge_pack.py`.

```sh
export ANDROID_HOME="$HOME/Android/Sdk"
./fetch-deps.sh       # مرة واحدة بالنت / once, online
./build.sh --offline  # بعدها دائمًا أوفلاين / offline forever after
```

عند أول بناء يولّد السكربت مفتاح توقيع خاصًا بك (`apklab-release.p12`
و`signing.properties`) — احتفظ بهما خارج Git ولا تشاركهما.

On first build the script generates your own signing key
(`apklab-release.p12` and `signing.properties`) — keep both out of Git
and never share them.

- **قسم «معلوماتي»** في «حول»: المطور Dev Mishari وروابطه وزر
  GitHub لهذا المستودع (https://github.com/devmishari2007/ApkLab).
- **«My info» section** under About: developer Dev Mishari, his links,
  and a GitHub button for this repository
  (https://github.com/devmishari2007/ApkLab).

## المكتبات / Libraries

apksig وMediaPipe وGuava وprotobuf-javalite (Google، Apache-2.0/BSD)،
وsmali/baksmali/dexlib2 وANTLR (BSD-3)، وJCommander (Apache-2.0).
المصادر والبصمات والتراخيص في
[THIRD-PARTY-NOTICES.txt](THIRD-PARTY-NOTICES.txt).

apksig, MediaPipe, Guava and protobuf-javalite (Google, Apache-2.0/BSD),
smali/baksmali/dexlib2 and ANTLR (BSD-3), and JCommander (Apache-2.0).
Sources, hashes and licenses are in
[THIRD-PARTY-NOTICES.txt](THIRD-PARTY-NOTICES.txt).

## الرخصة / License

MIT — انظر [LICENSE](LICENSE). / MIT — see [LICENSE](LICENSE).
