package com.defha.apklab.core;

import java.util.Locale;

/** Arabic explanation of a file inside an APK: type, role, edit safety. */
public final class FileKnowledge {
    private FileKnowledge() {}

    public static final int CAT_ALL = 0;
    public static final int CAT_IMAGE = 1;
    public static final int CAT_AUDIO = 2;
    public static final int CAT_VIDEO = 3;
    public static final int CAT_TEXT = 4;
    public static final int CAT_DEX = 5;
    public static final int CAT_NATIVE = 6;
    public static final int CAT_FONT = 7;
    public static final int CAT_OTHER = 8;

    public static final String[] CATEGORY_NAMES = {
            "الكل", "صور", "صوتيات", "فيديو", "نصوص/XML", "DEX",
            "مكتبات .so", "خطوط", "أخرى"
    };

    public static String extension(String name) {
        if (name == null) return "";
        String base = name;
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        int dot = base.lastIndexOf('.');
        return dot >= 0 ? base.substring(dot + 1).toLowerCase(Locale.US) : "";
    }

    public static int categoryOf(String name) {
        String ext = extension(name);
        String lower = name == null ? "" : name.toLowerCase(Locale.US);
        if (ext.equals("png") || ext.equals("jpg") || ext.equals("jpeg")
                || ext.equals("webp") || ext.equals("gif") || ext.equals("bmp")
                || ext.equals("ico") || ext.equals("avif")) return CAT_IMAGE;
        if (ext.equals("mp3") || ext.equals("ogg") || ext.equals("wav")
                || ext.equals("m4a") || ext.equals("aac") || ext.equals("flac")
                || ext.equals("opus") || ext.equals("mid") || ext.equals("midi")
                || ext.equals("amr")) return CAT_AUDIO;
        if (ext.equals("mp4") || ext.equals("mkv") || ext.equals("webm")
                || ext.equals("3gp") || ext.equals("mov") || ext.equals("avi")) {
            return CAT_VIDEO;
        }
        if (ext.equals("dex")) return CAT_DEX;
        if (ext.equals("so")) return CAT_NATIVE;
        if (ext.equals("ttf") || ext.equals("otf") || ext.equals("woff")
                || ext.equals("woff2")) return CAT_FONT;
        if (isTextLike(name)) return CAT_TEXT;
        if (lower.startsWith("res/") && ext.equals("xml")) return CAT_TEXT;
        return CAT_OTHER;
    }

    public static boolean isTextLike(String name) {
        String ext = extension(name);
        return ext.equals("txt") || ext.equals("json") || ext.equals("xml")
                || ext.equals("properties") || ext.equals("html")
                || ext.equals("htm") || ext.equals("js") || ext.equals("css")
                || ext.equals("csv") || ext.equals("md") || ext.equals("ini")
                || ext.equals("cfg") || ext.equals("conf") || ext.equals("yaml")
                || ext.equals("yml") || ext.equals("smali") || ext.equals("java")
                || ext.equals("kt") || ext.equals("sql") || ext.equals("log")
                || ext.equals("svg") || ext.equals("plist");
    }

    public static boolean isImage(String name) {
        return categoryOf(name) == CAT_IMAGE;
    }

    public static boolean isAudio(String name) {
        return categoryOf(name) == CAT_AUDIO;
    }

    public static boolean isVideo(String name) {
        return categoryOf(name) == CAT_VIDEO;
    }

    /** Binary XML inside APK (manifest + res layouts), not plain-text XML. */
    public static boolean isBinaryXmlCandidate(String name) {
        if (name == null) return false;
        if (name.equals("AndroidManifest.xml")) return true;
        return name.startsWith("res/") && name.endsWith(".xml");
    }

    public static String explain(String name) {
        StringBuilder sb = new StringBuilder();
        sb.append("ملف: ").append(name).append('\n');
        sb.append(roleOf(name)).append('\n');
        String safety = editSafety(name);
        if (safety != null) sb.append('\n').append(safety);
        return sb.toString().trim();
    }

    public static String roleOf(String name) {
        String lower = name.toLowerCase(Locale.US);
        String ext = extension(name);
        if (name.equals("AndroidManifest.xml")) {
            return "بطاقة تعريف التطبيق بصيغة XML ثنائية: الحزمة والاسم والصلاحيات "
                    + "والمكونات. اضغطه لعرضه مفكوكًا وتحرير قيمه أو فتح محرر "
                    + "المانيفست الموجّه.";
        }
        if (lower.matches("classes[0-9]*\\.dex")) {
            return "كود التطبيق المترجم (كلاسات ودوال ونصوص) بصيغة DEX التي "
                    + "يشغّلها أندرويد. تصفحه من «الكلاسات فقط»، وحرّر Smali أي "
                    + "كلاس، أو ابحث واستبدل النصوص من صفحة ملف dex نفسه.";
        }
        if (name.equals("resources.arsc")) {
            return "جدول الموارد المترجم: النصوص والألوان والأبعاد ومعرّفات موارد "
                    + "res. افتحه واختر «محرر الموارد» لبحث وتحرير القيم والبحث "
                    + "برقم المورد.";
        }
        if (lower.startsWith("meta-inf/")) {
            return "ملفات توقيع APK (شهادة وبصمات الملفات). عند إعادة البناء "
                    + "تُحذف ويُعاد إنشاؤها عند التوقيع بمفتاحك.";
        }
        if (lower.startsWith("lib/") && ext.equals("so")) {
            String[] parts = name.split("/");
            String abi = parts.length >= 3 ? parts[1] : "?";
            return "مكتبة أصلية C/C++ لمعمارية " + abi + " يستدعيها الكود عبر "
                    + "JNI في دوال native. حذفها أو استبدالها بمعمارية أخرى "
                    + "يسبب UnsatisfiedLinkError.";
        }
        if (lower.startsWith("assets/")) {
            return "ملف أصول يقرأه التطبيق وقت التشغيل كما هو (بيانات/خطوط/"
                    + "صفحات/قواعد بيانات...). غالبًا آمن للاستبدال بنفس الصيغة.";
        }
        if (lower.startsWith("res/layout") && ext.equals("xml")) {
            return "تخطيط واجهة شاشة بصيغة XML ثنائية: ترتيب العناصر وأحجامها. "
                    + "اضغطه لعرضه مفكوكًا.";
        }
        if (lower.startsWith("res/drawable") || lower.startsWith("res/mipmap")) {
            return "مورد رسومي: صورة أو أيقونة أو وصف رسم. استبداله بصورة بنفس "
                    + "الأبعاد والصيغة يغيّر مظهر التطبيق.";
        }
        if (lower.startsWith("res/values")) {
            return "قيم موارد (نصوص/ألوان/أبعاد/أنماط) مترجمة داخل resources.arsc "
                    + "غالبًا، وقد تظهر هنا كملفات XML ثنائية.";
        }
        if (lower.startsWith("res/raw")) {
            return "مورد خام يقرأه التطبيق كما هو (صوت/فيديو/بيانات).";
        }
        if (lower.startsWith("res/")) {
            return "ملف موارد التطبيق (واجهات/صور/قيم) مترجم لصيغة أندرويد الثنائية.";
        }
        switch (categoryOf(name)) {
            case CAT_IMAGE:
                return "صورة (" + ext + "). اضغطها للمعاينة أو الاستبدال أو الاستخراج.";
            case CAT_AUDIO:
                return "ملف صوتي (" + ext + "). اضغطه للتشغيل أو الاستبدال أو الاستخراج.";
            case CAT_VIDEO:
                return "ملف فيديو (" + ext + "). اضغطه للمعاينة أو الاستبدال أو الاستخراج.";
            case CAT_FONT:
                return "خط (" + ext + ") يستخدمه التطبيق لعرض النصوص.";
            case CAT_TEXT:
                return "ملف نصي (" + ext + "). اضغطه لفتحه في المحرر مع بحث واستبدال.";
            case CAT_DEX:
                return "ملف كود DEX.";
            case CAT_NATIVE:
                return "مكتبة أصلية .so.";
            default:
                return "ملف داخل حزمة التطبيق بصيغة " + (ext.length() > 0 ? ext : "غير معروفة")
                        + ". افتحه بمحرر Hex لفحص بايتاته وتعديلها مع تراجع.";
        }
    }

    public static String editSafety(String name) {
        String lower = name.toLowerCase(Locale.US);
        if (name.equals("AndroidManifest.xml") || name.equals("resources.arsc")
                || lower.matches("classes[0-9]*\\.dex")) {
            return "⚠ ملف متقدم: استبداله أو حذفه قد يكسر التطبيق. العرض والشرح "
                    + "آمنان، والتعديل على مسؤوليتك مع إعادة توقيع.";
        }
        if (lower.startsWith("meta-inf/")) {
            return "لا تعدّله يدويًا؛ يُعاد إنشاؤه عند التوقيع.";
        }
        if (lower.startsWith("lib/")) {
            return "استبدله فقط بمكتبة لنفس المعمارية ونفس واجهة JNI.";
        }
        return "استبداله بنفس الصيغة والأبعاد غالبًا آمن، ثم ابنِ ووقّع بمفتاحك.";
    }
}
