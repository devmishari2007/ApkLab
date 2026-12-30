package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * «مكتبة وصفات» (v1.6): offline Arabic snippets library — smali
 * patterns, manifest/gradle snippets, adb commands, error fixes.
 * Pure Java data + search; works fully offline.
 */
public final class Recipes {
    private Recipes() {}

    public static final class Recipe {
        public String title;
        public String category;
        public String body;

        Recipe(String title, String category, String body) {
            this.title = title;
            this.category = category;
            this.body = body;
        }
    }

    private static final String[][] DATA = {
        {"قراءة onCreate في Smali", "Smali",
         ".method protected onCreate(Landroid/os/Bundle;)V\n"
         + "    .locals 1\n"
         + "    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V\n"
         + "    const v0, 0x7f0a001c   # R.layout.activity_main\n"
         + "    invoke-virtual {p0, v0}, Lcom/example/Main;->setContentView(I)V\n"
         + "    return-void\n.end method\n\n"
         + "p0 = this، p1 = أول وسيط. الرقم 0x7f… معرف مورد: ابحث عنه"
         + " في محرر arsc برقم المورد لتعرف اسمه."},
        {"const-string وتعديل نص", "Smali",
         "const-string v0, \"النص القديم\"\n\n"
         + "لاستبدال نص في كل dex: الملفات ← classes.dex ←"
         + " «بحث واستبدال نص داخل dex». النصوص في resources.arsc"
         + " تُحرّر من محرر الموارد."},
        {"استدعاء دالة instance", "Smali",
         "invoke-virtual {v0, v1}, Lcom/example/Foo;->bar(Ljava/lang/String;)V\n"
         + "v0 = الكائن (this للهدف)، v1 = الوسيط.\n"
         + "invoke-static للدوال الثابتة، invoke-direct للبانية"
         + " والدوال private، invoke-interface لواجهة."},
        {"شرط if-eqz و if-nez", "Smali",
         "if-eqz v0, :cond_0   # اقفز إن كان v0 == 0 / false / null\n"
         + "if-nez v0, :cond_0   # اقفز إن كان v0 != 0\n"
         + "if-eq / if-ne / if-lt / if-ge لمقارنة مسجلين.\n"
         + "قلب الشرط يقلب منطق الفرع — وثّق سببك قبل التعديل."},
        {"إرجاع قيمة ثابتة", "Smali",
         "const/4 v0, 0x1\nreturn v0        # true / 1\n\n"
         + "const/4 v0, 0x0\nreturn v0        # false / 0\n\n"
         + "return-void      # لدالة void فقط"},
        {"الحقول: iget و iput و sget", "Smali",
         "iget v0, p0, Lcom/example/Foo;->count:I     # قراءة حقل كائن\n"
         + "iput v0, p0, Lcom/example/Foo;->count:I     # كتابة\n"
         + "sget-object v0, Lcom/example/Foo;->INSTANCE:Lcom/example/Foo;\n"
         + "sput-object v0, Lcom/example/Foo;->INSTANCE:Lcom/example/Foo;"},
        {"إنشاء كائن جديد", "Smali",
         "new-instance v0, Ljava/lang/StringBuilder;\n"
         + "invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V\n"
         + "const-string v1, \"مرحبا\"\n"
         + "invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;\n"
         + "move-result-object v0"},
        {"move-result بعد الاستدعاء", "Smali",
         "invoke-virtual {v0}, Lcom/example/Foo;->getName()Ljava/lang/String;\n"
         + "move-result-object v1   # النتيجة في v1\n\n"
         + "move-result للأعداد، move-result-wide لـ long/double،"
         + " وبدونها تُهمل النتيجة."},
        {"صلاحية إنترنت في المانيفست", "مانيفست",
         "<uses-permission android:name=\"android.permission.INTERNET\" />\n\n"
         + "تُضاف قبل <application>. من التطبيق: الملفات ←"
         + " AndroidManifest.xml ← محرر المانيفست الموجّه ←"
         + " إضافة صلاحية."},
        {"نشاط رئيسي (Launcher)", "مانيفست",
         "<activity android:name=\".MainActivity\" android:exported=\"true\">\n"
         + "    <intent-filter>\n"
         + "        <action android:name=\"android.intent.action.MAIN\" />\n"
         + "        <category android:name=\"android.intent.category.LAUNCHER\" />\n"
         + "    </intent-filter>\n"
         + "</activity>"},
        {"تعطيل debuggable و allowBackup", "مانيفست",
         "<application android:debuggable=\"false\"\n"
         + "             android:allowBackup=\"false\" …>\n\n"
         + "لنسخة النشر دائمًا. عدّلهما من محرر المانيفست الموجّه."},
        {"منع HTTP الصريح", "مانيفست",
         "<application android:usesCleartextTraffic=\"false\" …>\n\n"
         + "يفرض HTTPS. إن احتجت استثناء نطاق واحد استخدم"
         + " networkSecurityConfig في res/xml."},
        {"build.gradle أساسي", "Gradle",
         "plugins { id 'com.android.application' }\n"
         + "android {\n"
         + "    namespace 'com.example.app'\n"
         + "    compileSdk 34\n"
         + "    defaultConfig {\n"
         + "        applicationId 'com.example.app'\n"
         + "        minSdk 26\n"
         + "        targetSdk 34\n"
         + "        versionCode 1\n"
         + "        versionName '1.0'\n"
         + "    }\n"
         + "}"},
        {"توقيع نسخة Release", "Gradle",
         "signingConfigs {\n"
         + "    release {\n"
         + "        storeFile file('release.p12')\n"
         + "        storePassword System.getenv('KS_PASS')\n"
         + "        keyAlias 'app'\n"
         + "        keyPassword System.getenv('KS_PASS')\n"
         + "    }\n"
         + "}\n"
         + "لا تضع كلمات المرور في الكود أو git أبدًا."},
        {"تثبيت APK عبر ADB", "ADB",
         "adb install -r app.apk        # تثبيت/تحديث مع بقاء البيانات\n"
         + "adb install -d app.apk        # السماح بإصدار أقدم\n"
         + "adb uninstall com.example.app"},
        {"سجل الأخطاء Logcat", "ADB",
         "adb logcat --pid=$(adb shell pidof com.example.app)\n"
         + "adb logcat *:E                # الأخطاء فقط\n"
         + "ابحث عن FATAL EXCEPTION واسم حزمتك."},
        {"معلومات تطبيق مثبّت", "ADB",
         "adb shell dumpsys package com.example.app\n"
         + "adb shell pm path com.example.app\n"
         + "adb shell pm clear com.example.app   # مسح البيانات"},
        {"INSTALL_FAILED_UPDATE_INCOMPATIBLE", "أخطاء",
         "التوقيع مختلف عن النسخة المثبتة. الحلول: وقّع بنفس"
         + " المفتاح الأصلي، أو احذف النسخة القديمة أولًا"
         + " (تضيع بياناتها). لا يوجد تجاوز مشروع لهذا."},
        {"INSTALL_FAILED_VERSION_DOWNGRADE", "أخطاء",
         "versionCode الجديد أصغر من المثبت. ارفع versionCode"
         + " من محرر المانيفست، أو ثبّت بـ adb install -d."},
        {"ClassNotFoundException", "أخطاء",
         "كلاس مذكور (غالبًا في المانيفست أو Reflection) غير موجود"
         + " في DEX. تحقق من الاسم الكامل، ومن أن الكلاس لم يُحذف"
         + " أو يُعاد تسميته دون تحديث المرجع."},
        {"NoSuchMethodError", "أخطاء",
         "الدالة غير موجودة بالتوقيع المطلوب — اختلاف إصدار مكتبة"
         + " أو إعادة تسمية دالة دون تحديث المستدعين. ابحث"
         + " «من يستدعيها؟» قبل أي إعادة تسمية."},
        {"UnsatisfiedLinkError", "أخطاء",
         "مكتبة .so مفقودة أو لمعمارية مختلفة. تحقق من lib/arm64-v8a"
         + " وأن اسم المكتبة في System.loadLibrary يطابق الملف"
         + " بدون lib و .so."},
        {"403 من مزود ذكاء", "أخطاء",
         "المفتاح وصل لكن التوليد مرفوض: طبقة مجانية غير متاحة"
         + " للمشروع، أو نموذج غير مسموح، أو فوترة مطلوبة."
         + " جرّب «فحص كامل» واقرأ نص رد المزود، أو بدّل المزود."},
        {"429 حد الطلبات", "أخطاء",
         "تجاوزت حد الخطة المجانية (طلبات/دقيقة أو يوم). انتظر،"
         + " قصّر السياق، أو بدّل النموذج/المزود. Default التلقائي"
         + " يبدّل النموذج عند الرفض القابل للتبديل."},
        {"ألوان وموارد arsc", "موارد",
         "اللون #AARRGGBB: FF شفافية كاملة.\n"
         + "معرف مورد 0x7f0a001c: 7f حزمة التطبيق، 0a نوع المورد،"
         + " 001c رقمه. ابحث بالرقم في محرر arsc لتعرف الاسم."},
        {"صور mipmap و drawable", "موارد",
         "أيقونة التطبيق في res/mipmap-*/ic_launcher*.png بكثافات"
         + " متعددة. عند الاستبدال فعّل «تغيير الأبعاد لأبعاد"
         + " الأصلية» حتى لا تتمدد الأيقونة."},
    };

    public static List<Recipe> all() {
        List<Recipe> out = new ArrayList<Recipe>();
        for (String[] d : DATA) out.add(new Recipe(d[0], d[1], d[2]));
        return out;
    }

    public static List<String> categories() {
        List<String> out = new ArrayList<String>();
        for (String[] d : DATA) {
            if (!out.contains(d[1])) out.add(d[1]);
        }
        return out;
    }

    public static List<Recipe> search(String query) {
        String q = query == null ? ""
                : query.trim().toLowerCase(Locale.US);
        List<Recipe> out = new ArrayList<Recipe>();
        for (Recipe r : all()) {
            if (q.length() == 0
                    || r.title.toLowerCase(Locale.US).contains(q)
                    || r.category.toLowerCase(Locale.US).contains(q)
                    || r.body.toLowerCase(Locale.US).contains(q)) {
                out.add(r);
            }
        }
        return out;
    }
}
