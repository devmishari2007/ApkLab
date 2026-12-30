package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * «المساعد المحلي»: instant rule/knowledge engine, no internet, no key.
 * Answers Arabic/English questions about the current project, explains
 * permissions, common Android errors, class/method patterns, and gives
 * step-by-step guidance for app tasks. Honest when it cannot answer.
 */
public final class LocalAssistant {
    private LocalAssistant() {}

    public static final class ProjectInfo {
        public String name, packageName, versionName, report, condensed;
        public long versionCode, size;
        public int classCount = -1, methodCount = -1, fileCount = -1;

        public static ProjectInfo of(String name, String pkg, String versionName,
                                     long versionCode, long size,
                                     String report, String condensed) {
            ProjectInfo p = new ProjectInfo();
            p.name = name;
            p.packageName = pkg;
            p.versionName = versionName;
            p.versionCode = versionCode;
            p.size = size;
            p.report = report;
            p.condensed = condensed;
            return p;
        }
    }

    // ---------------- permission knowledge ----------------
    /** {arabic explanation, risk: منخفضة/متوسطة/عالية} */
    public static String[] permissionInfo(String permission) {
        String p = permission == null ? "" : permission.trim();
        String shortName = p;
        int dot = p.lastIndexOf('.');
        if (dot >= 0) shortName = p.substring(dot + 1);
        String[][] table = {
            {"INTERNET", "الاتصال بالإنترنت (طلبات شبكة وAPI)", "متوسطة"},
            {"ACCESS_NETWORK_STATE", "معرفة حالة الاتصال (متصل/نوع الشبكة)", "منخفضة"},
            {"ACCESS_WIFI_STATE", "معرفة حالة الواي فاي", "منخفضة"},
            {"CHANGE_WIFI_STATE", "تغيير إعدادات الواي فاي", "متوسطة"},
            {"CAMERA", "استخدام الكاميرا للتصوير/المسح", "عالية"},
            {"RECORD_AUDIO", "تسجيل الصوت من الميكروفون", "عالية"},
            {"ACCESS_FINE_LOCATION", "الموقع الدقيق GPS", "عالية"},
            {"ACCESS_COARSE_LOCATION", "الموقع التقريبي", "عالية"},
            {"ACCESS_BACKGROUND_LOCATION", "الموقع في الخلفية حتى والتطبيق مغلق", "عالية"},
            {"READ_EXTERNAL_STORAGE", "قراءة ملفات التخزين الخارجي", "متوسطة"},
            {"WRITE_EXTERNAL_STORAGE", "كتابة ملفات في التخزين الخارجي", "متوسطة"},
            {"READ_MEDIA_IMAGES", "قراءة الصور من المعرض", "متوسطة"},
            {"READ_MEDIA_VIDEO", "قراءة الفيديو من المعرض", "متوسطة"},
            {"READ_MEDIA_AUDIO", "قراءة الصوتيات من الجهاز", "متوسطة"},
            {"MANAGE_EXTERNAL_STORAGE", "وصول واسع لكل الملفات (صلاحية حساسة)", "عالية"},
            {"READ_CONTACTS", "قراءة جهات الاتصال", "عالية"},
            {"WRITE_CONTACTS", "تعديل جهات الاتصال", "عالية"},
            {"READ_CALL_LOG", "قراءة سجل المكالمات", "عالية"},
            {"CALL_PHONE", "إجراء مكالمات مباشرة", "عالية"},
            {"READ_PHONE_STATE", "حالة الهاتف ومعرّفاته", "متوسطة"},
            {"SEND_SMS", "إرسال رسائل SMS (قد يكلّف مالًا)", "عالية"},
            {"READ_SMS", "قراءة رسائل SMS (منها رموز التحقق)", "عالية"},
            {"RECEIVE_SMS", "استقبال رسائل SMS", "عالية"},
            {"POST_NOTIFICATIONS", "إظهار إشعارات للمستخدم", "منخفضة"},
            {"FOREGROUND_SERVICE", "تشغيل خدمة أمامية بإشعار ثابت", "متوسطة"},
            {"RECEIVE_BOOT_COMPLETED", "التشغيل تلقائيًا بعد إعادة إقلاع الجهاز", "متوسطة"},
            {"WAKE_LOCK", "إبقاء المعالج مستيقظًا (يستهلك بطارية)", "متوسطة"},
            {"VIBRATE", "اهتزاز الجهاز", "منخفضة"},
            {"FLASHLIGHT", "تشغيل الكشاف", "منخفضة"},
            {"BLUETOOTH", "استخدام البلوتوث", "متوسطة"},
            {"BLUETOOTH_CONNECT", "الاتصال بأجهزة بلوتوث مقترنة", "متوسطة"},
            {"BLUETOOTH_SCAN", "البحث عن أجهزة بلوتوث قريبة", "متوسطة"},
            {"NFC", "الاتصال قريب المدى NFC", "متوسطة"},
            {"SYSTEM_ALERT_WINDOW", "الرسم فوق التطبيقات الأخرى (نوافذ عائمة)", "عالية"},
            {"REQUEST_INSTALL_PACKAGES", "تثبيت تطبيقات أخرى من داخل التطبيق", "عالية"},
            {"QUERY_ALL_PACKAGES", "رؤية كل التطبيقات المثبتة على الجهاز", "عالية"},
            {"GET_ACCOUNTS", "الوصول لحسابات الجهاز", "عالية"},
            {"USE_BIOMETRIC", "البصمة/الوجه للمصادقة", "متوسطة"},
            {"USE_FINGERPRINT", "بصمة الإصبع للمصادقة", "متوسطة"},
            {"SCHEDULE_EXACT_ALARM", "منبهات دقيقة التوقيت", "متوسطة"},
            {"SET_ALARM", "ضبط منبهات", "منخفضة"},
            {"MODIFY_AUDIO_SETTINGS", "تغيير إعدادات الصوت", "منخفضة"},
            {"BODY_SENSORS", "حساسات الجسم (نبض القلب...)", "عالية"},
            {"ACTIVITY_RECOGNITION", "التعرف على النشاط البدني (مشي/جري)", "متوسطة"},
            {"READ_CALENDAR", "قراءة التقويم", "عالية"},
            {"WRITE_CALENDAR", "تعديل التقويم", "عالية"},
            {"ACCESS_MEDIA_LOCATION", "معرفة مكان التقاط الصور", "عالية"},
            {"NEARBY_WIFI_DEVICES", "اكتشاف أجهزة واي فاي قريبة", "متوسطة"},
            {"FOREGROUND_SERVICE_MEDIA_PLAYBACK", "خدمة أمامية لتشغيل وسائط", "متوسطة"},
            {"FOREGROUND_SERVICE_DATA_SYNC", "خدمة أمامية لمزامنة بيانات", "متوسطة"},
            {"EXPAND_STATUS_BAR", "توسيع شريط الحالة", "منخفضة"},
            {"SET_WALLPAPER", "تغيير خلفية الشاشة", "منخفضة"},
            {"KILL_BACKGROUND_PROCESSES", "إنهاء عمليات الخلفية", "متوسطة"},
            {"REORDER_TASKS", "إعادة ترتيب المهام/الشاشات", "منخفضة"},
            {"DISABLE_KEYGUARD", "تعطيل قفل الشاشة", "عالية"},
            {"TURN_SCREEN_ON", "تشغيل الشاشة", "متوسطة"},
        };
        for (String[] row : table) {
            if (row[0].equals(shortName)) return new String[]{row[1], row[2]};
        }
        if (p.startsWith("android.permission.")) {
            return new String[]{"صلاحية نظام أندرويد: " + shortName, "غير معروفة"};
        }
        return new String[]{"صلاحية خاصة بالتطبيق أو بمكتبة: " + p, "غير معروفة"};
    }

    public static String explainPermission(String permission) {
        String[] info = permissionInfo(permission);
        return permission + "\n• معناها: " + info[0]
                + "\n• مستوى الحساسية: " + info[1];
    }

    // ---------------- report parsing ----------------
    public static List<String> reportPermissions(String report) {
        List<String> out = new ArrayList<String>();
        if (report == null) return out;
        boolean inPerms = false;
        for (String line : report.split("\n")) {
            String t = line.trim();
            if (t.startsWith("الصلاحيات")) { inPerms = true; continue; }
            if (inPerms) {
                if (t.length() == 0) { inPerms = false; continue; }
                if (t.contains(".permission.") || t.matches("[a-zA-Z0-9_.]+\\.[A-Z_]+")) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    public static String reportLine(String report, String prefix) {
        if (report == null) return null;
        for (String line : report.split("\n")) {
            if (line.trim().startsWith(prefix)) return line.trim();
        }
        return null;
    }

    public static int reportCount(String report, String title) {
        String line = reportLine(report, title);
        if (line == null) return -1;
        int open = line.indexOf('('), close = line.indexOf(')');
        if (open >= 0 && close > open) {
            try {
                return Integer.parseInt(line.substring(open + 1, close).trim());
            } catch (Exception ignored) {}
        }
        return -1;
    }

    public static List<String> reportComponents(String report, String title, int cap) {
        List<String> out = new ArrayList<String>();
        if (report == null) return out;
        boolean inside = false;
        for (String line : report.split("\n")) {
            String t = line.trim();
            if (t.startsWith(title)) { inside = true; continue; }
            if (inside) {
                if (t.length() == 0 || t.startsWith("التوقيع")
                        || t.startsWith("الملفات") || t.contains(" (")
                        && !t.contains(".")) {
                    if (t.length() == 0) continue;
                    break;
                }
                if (t.matches("[A-Za-z0-9_.$]+")) {
                    out.add(t);
                    if (out.size() >= cap) break;
                }
            }
        }
        return out;
    }

    // ---------------- normalization ----------------
    public static String normalize(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.US);
        t = t.replaceAll("[ً-ٰٟ]", "");      // diacritics
        t = t.replace("ـ", "");                       // tatweel
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا');
        t = t.replace('ة', 'ه').replace('ى', 'ي').replace('ؤ', 'و')
                .replace('ئ', 'ي');
        return t;
    }

    private static boolean has(String q, String... keys) {
        for (String k : keys) if (q.contains(normalize(k))) return true;
        return false;
    }

    // ---------------- main answer ----------------
    /**
     * @param question user text
     * @param project  current project or null (ideas chat)
     * @param chips    attached context blocks (label + content), may be null
     */
    public static String answer(String question, ProjectInfo project,
                                List<String> chips) {
        String raw = question == null ? "" : question.trim();
        String q = normalize(raw);
        String chipText = "";
        if (chips != null) {
            StringBuilder sb = new StringBuilder();
            for (String c : chips) if (c != null) sb.append(c).append('\n');
            chipText = sb.toString();
        }

        // chip-driven explanation (class/method/file attached from code view)
        if (chipText.length() > 0 && (q.length() == 0
                || has(q, "اشرح", "explain", "المرفق", "هذا", "هذه"))) {
            String explained = explainChip(chipText);
            if (explained != null) return explained;
        }

        // greetings / identity / help
        if (has(q, "هلا", "مرحبا", "السلام", "اهلا", "hello", "hi ")
                && q.length() < 30) {
            return "هلا فيك 👋 أنا المساعد المحلي داخل مختبر APK: أشتغل فورًا "
                    + "بدون نت وبدون مفتاح. اسألني عن مشروعك (الصلاحيات، الكلاسات، "
                    + "التوقيع...) أو عن أي خطأ، أو افتح «الكود» واضغط أي كلاس أو دالة "
                    + "وبشرحها لك. اكتب «مساعدة» لعرض ما أقدر عليه.";
        }
        if (has(q, "مساعده", "وش تقدر", "ماذا تقدر", "help", "قدراتك",
                "كيف استخدمك")) {
            return helpText(project);
        }
        if (has(q, "من انت", "من أنت", "who are you", "انت ذكاء", "هل انت")) {
            return "أنا «المساعد المحلي»: محرك قواعد ومعرفة مكتوب خصيصًا لمجال APK "
                    + "داخل هذا التطبيق. أشتغل بدون نت وبدون مفتاح وأرد فورًا، "
                    + "وأعرف مشروعك الحالي وصلاحياته وكلاساته. للأسئلة العامة الصعبة "
                    + "جرّب Groq أو النموذج الأوفلاين من رأس المحادثة.";
        }

        // errors first (specific tokens)
        String err = explainError(raw, q);
        if (err != null) return err;

        // specific permission mentioned
        String perm = findPermission(raw);
        if (perm != null && has(q, "صلاحيه", "permission", "اشرح", "معنى",
                "ليش", "لماذا", "خطر", "what")) {
            return explainPermission(perm);
        }

        // project questions
        if (project != null) {
            String pa = projectAnswer(q, project);
            if (pa != null) return pa;
        } else if (has(q, "صلاحيات التطبيق", "حزمه التطبيق", "اصدار التطبيق",
                "توقيع التطبيق", "كلاسات التطبيق")) {
            return "أنت في دردشة أفكار عامة بدون مشروع. افتح مشروعًا من تبويب "
                    + "المشاريع أولًا، وبعدها أقدر أجاوبك عن صلاحياته وكلاساته وتوقيعه.";
        }

        // how-to guidance
        String how = howTo(q);
        if (how != null) return how;

        // concepts
        String concept = conceptAnswer(q);
        if (concept != null) return concept;

        // class/method name pattern in the question itself
        String named = namedPattern(raw, q);
        if (named != null) return named;

        // honest fallback
        return "هذا السؤال خارج ما أعرفه محليًا، وما أبغى أخمّن عليك. "
                + "أنا قوي في: مشروعك الحالي وصلاحياته وكلاساته ودوالّه، الأخطاء "
                + "المشهورة، وخطوات التوقيع وإعادة البناء والاستخراج.\n"
                + "للسؤال العام جرّب Groq (مجاني) أو النموذج الأوفلاين من زر المزود "
                + "أعلى المحادثة، أو صِغ سؤالك عن المشروع/الخطأ بشكل مباشر "
                + "مثل: «ما صلاحيات التطبيق؟» أو «اشرح onCreate».";
    }

    private static String helpText(ProjectInfo project) {
        StringBuilder sb = new StringBuilder();
        sb.append("أقدر أساعدك فورًا وبدون نت في:\n");
        sb.append("• مشروعك: «ما صلاحيات التطبيق؟» «لخّص المشروع» «ما إصداره؟» "
                + "«كم عدد الكلاسات؟» «ما توقيعه؟»\n");
        sb.append("• شرح أي كلاس أو دالة أو حقل: افتح «الكود» ← اضغط الكلاس ← "
                + "اضغط أي دالة، أو اسألني «اشرح onCreate».\n");
        sb.append("• الأخطاء: الصق رسالة الخطأ مثل INSTALL_FAILED أو 403 أو "
                + "ClassNotFound وبشرح سببها وحلها.\n");
        sb.append("• خطوات: «كيف أوقّع؟» «كيف أعيد البناء؟» «كيف أستخرج ملفًا؟»\n");
        sb.append("• مفاهيم: «ما هو DEX؟» «ما الفرق بين Activity وFragment؟»\n");
        if (project == null) {
            sb.append("\nملاحظة: أنت في دردشة أفكار بدون مشروع؛ افتح مشروعًا "
                    + "لأجاوب عن تطبيق بعينه.");
        }
        return sb.toString();
    }

    private static String explainChip(String chipText) {
        // chip from class detail: "كلاس: X\nيرث من: Y\nالحقول...\nالدوال..."
        String className = null, methodSig = null, fieldSig = null, fileName = null;
        for (String line : chipText.split("\n")) {
            String t = line.trim();
            if (t.startsWith("كلاس:")) className = t.substring(5).trim();
            if (t.startsWith("دالة:")) methodSig = t.substring(5).trim();
            if (t.startsWith("حقل:")) fieldSig = t.substring(4).trim();
            if (t.startsWith("ملف:")) fileName = t.substring(4).trim();
        }
        if (methodSig != null) {
            DexIndex.MethodInfo m = parseSignature(methodSig);
            DexIndex.ClassInfo owner = new DexIndex.ClassInfo();
            owner.name = className != null ? className : "?";
            owner.defined = true;
            return Explainer.explainMethod(owner, m).body;
        }
        if (fieldSig != null) {
            DexIndex.FieldInfo f = new DexIndex.FieldInfo();
            int sp = fieldSig.lastIndexOf(' ');
            f.type = sp > 0 ? fieldSig.substring(0, sp) : "?";
            f.name = sp > 0 ? fieldSig.substring(sp + 1) : fieldSig;
            DexIndex.ClassInfo owner = new DexIndex.ClassInfo();
            owner.name = className != null ? className : "?";
            owner.defined = true;
            return Explainer.explainField(owner, f).body;
        }
        if (fileName != null) {
            return FileKnowledge.explain(fileName);
        }
        if (className != null) {
            DexIndex.ClassInfo ci = new DexIndex.ClassInfo();
            ci.name = className;
            ci.defined = chipText.contains("الدوال (");
            for (String line : chipText.split("\n")) {
                String t = line.trim();
                if (t.startsWith("يرث من:")) ci.superclass = t.substring(8).trim();
            }
            return Explainer.explainClass(ci).body
                    + "\n\n(للتفاصيل الكاملة افتح الكلاس من «الكود» ← «الكلاسات فقط».)";
        }
        return null;
    }

    /** Parse "void onCreate(android.os.Bundle)" back into a MethodInfo. */
    public static DexIndex.MethodInfo parseSignature(String sig) {
        DexIndex.MethodInfo m = new DexIndex.MethodInfo();
        String s = sig.trim();
        int open = s.indexOf('(');
        int close = s.lastIndexOf(')');
        String head = open >= 0 ? s.substring(0, open).trim() : s;
        int sp = head.lastIndexOf(' ');
        if (sp > 0) {
            m.returnType = head.substring(0, sp).trim();
            m.name = head.substring(sp + 1).trim();
        } else {
            m.returnType = "void";
            m.name = head;
        }
        m.returnDesc = m.returnType;
        if (open >= 0 && close > open) {
            String params = s.substring(open + 1, close).trim();
            if (params.length() > 0) {
                for (String p : params.split(",")) {
                    String pt = p.trim();
                    // strip parameter name if present ("int count")
                    String[] parts = pt.split("\\s+");
                    if (parts.length == 2 && !parts[0].contains(".")) pt = parts[0];
                    else if (parts.length == 2) pt = parts[0];
                    m.paramTypes.add(pt);
                    m.paramDescs.add(pt);
                }
            }
        }
        m.hasCode = true;
        return m;
    }

    private static String findPermission(String raw) {
        for (String token : raw.split("[\\s,،;؛()\\[\\]]+")) {
            String t = token.trim();
            if (t.contains(".permission.") && t.matches("[A-Za-z0-9_.]+")) return t;
            if (t.matches("[A-Z][A-Z0-9_]{3,}")) {
                String[] info = permissionInfo("android.permission." + t);
                if (!info[1].equals("غير معروفة")) return "android.permission." + t;
            }
        }
        return null;
    }

    // ---------------- project answers ----------------
    private static String projectAnswer(String q, ProjectInfo p) {
        String report = p.report;
        if (has(q, "لخص", "ملخص", "نبذه", "summary", "عرفني بالمشروع",
                "ما هذا التطبيق", "وش هذا التطبيق", "اشرح المشروع",
                "اشرح التطبيق")) {
            return summarize(p);
        }
        if (has(q, "صلاحيات", "permissions", "اذونات", "أذونات")) {
            List<String> perms = reportPermissions(report);
            if (perms.isEmpty()) {
                return "حسب التقرير، هذا التطبيق لا يطلب أي صلاحيات معلنة.";
            }
            StringBuilder sb = new StringBuilder();
            sb.append("صلاحيات «").append(p.name).append("» (")
                    .append(perms.size()).append("):\n");
            int high = 0;
            for (String perm : perms) {
                String[] info = permissionInfo(perm);
                if (info[1].equals("عالية")) high++;
                sb.append("• ").append(perm).append(" — ").append(info[0])
                        .append(" (حساسية ").append(info[1]).append(")\n");
            }
            if (high > 0) {
                sb.append("\nتنبيه: ").append(high)
                        .append(" صلاحية عالية الحساسية — راجع هل يحتاجها التطبيق فعلًا.");
            }
            return sb.toString().trim();
        }
        if (has(q, "حزمه", "package", "باكيج")) {
            return "حزمة التطبيق: " + p.packageName
                    + "\nالحزمة هي المعرّف الفريد للتطبيق على الجهاز والمتجر؛ "
                    + "تطبيقان بنفس الحزمة يُعاملان كتطبيق واحد (تحديث)، "
                    + "وتغييرها يجعله تطبيقًا جديدًا منفصلًا.";
        }
        if (has(q, "اصدار", "version", "فيرجن")) {
            return "إصدار «" + p.name + "»: " + p.versionName
                    + " (versionCode " + p.versionCode + ").\n"
                    + "versionName هو ما يراه المستخدم، وversionCode رقم داخلي "
                    + "لازم يزيد مع كل تحديث حتى يقبله النظام كترقية.";
        }
        if (has(q, "sdk", "اندرويد كم", "اقل اصدار", "min")) {
            String line = reportLine(report, "minSdk");
            return (line != null ? line + "\n" : "")
                    + "minSdk هو أقدم إصدار أندرويد يقدر يشغّل التطبيق، "
                    + "وtargetSdk هو الإصدار الذي صُمم واختُبر عليه سلوكه.";
        }
        if (has(q, "توقيع", "شهاده", "signature", "signing", "مفتاح التطبيق")) {
            StringBuilder sb = new StringBuilder();
            String sig = reportLine(report, "التوقيع:");
            if (sig != null) sb.append(sig).append('\n');
            if (report != null) {
                boolean inCert = false;
                for (String line : report.split("\n")) {
                    String t = line.trim();
                    if (t.startsWith("الشهادة:")) inCert = true;
                    else if (inCert && (t.startsWith("الموضوع") || t.startsWith("المُصدِر")
                            || t.startsWith("صالحة") || t.startsWith("SHA-256"))) {
                        sb.append(t).append('\n');
                    } else if (inCert && t.length() == 0) break;
                }
            }
            sb.append("\nالتوقيع يثبت هوية مطوّر التطبيق: التحديث لازم يكون "
                    + "بنفس المفتاح، ولو وقّعت نسخة معدّلة بمفتاحك فلن تُثبّت "
                    + "فوق الأصلية (اختلاف توقيع) وستحتاج حذف الأصلية أولًا.");
            return sb.toString().trim();
        }
        if (has(q, "حجم", "size", "كم ميجا", "مساحه")) {
            return "حجم ملف APK: " + humanSize(p.size) + " (" + p.size + " بايت).";
        }
        if (has(q, "كلاسات", "classes", "كم كلاس", "دوال", "methods")) {
            if (p.classCount >= 0) {
                return "في هذا التطبيق " + p.classCount + " كلاسًا معرّفًا"
                        + (p.methodCount >= 0
                                ? " و" + p.methodCount + " دالة" : "")
                        + ". افتح «الكود» ← «الكلاسات فقط» وابحث واضغط أي كلاس "
                        + "لشرحه ودوالّه.";
            }
            String dex = reportLine(report, "ملفات DEX");
            return (dex != null ? dex + "\n" : "")
                    + "افتح «الكود» ← «الكلاسات فقط» وسيُحسب العدد ويظهر أعلى القائمة، "
                    + "واضغط أي كلاس لشرحه.";
        }
        if (has(q, "انشطه", "activities", "شاشات")) {
            return componentAnswer(report, "الأنشطة", "شاشة (Activity)");
        }
        if (has(q, "خدمات", "services")) {
            return componentAnswer(report, "الخدمات", "خدمة (Service)");
        }
        if (has(q, "مستقبلات", "receivers")) {
            return componentAnswer(report, "المستقبِلات", "مستقبِل بث");
        }
        if (has(q, "مزودون", "providers", "مزوّدون")) {
            return componentAnswer(report, "المزوّدون", "مزوّد محتوى");
        }
        if (has(q, "مكونات", "components")) {
            return "مكونات التطبيق المعلنة:\n"
                    + "• أنشطة (شاشات): " + countOr(report, "الأنشطة") + "\n"
                    + "• خدمات: " + countOr(report, "الخدمات") + "\n"
                    + "• مستقبِلات بث: " + countOr(report, "المستقبِلات") + "\n"
                    + "• مزوّدون: " + countOr(report, "المزوّدون")
                    + "\nاسألني عن أي نوع لعرض أسمائه.";
        }
        if (has(q, "ملفات", "files", "مكتبات", "native", "so", "assets", "dex")) {
            StringBuilder sb = new StringBuilder();
            String[] prefixes = {"الملفات داخل", "ملفات DEX", "مكتبات أصلية", "assets:"};
            for (String pre : prefixes) {
                String line = reportLine(report, pre);
                if (line != null) sb.append(line).append('\n');
            }
            sb.append("\nافتح «الكود» ← «الملفات بالكامل» للتصفح حسب النوع "
                    + "(صور/صوتيات/نصوص...) والبحث والتحرير والاستخراج.");
            return sb.toString().trim();
        }
        if (has(q, "هاش", "hash", "sha", "بصمه")) {
            StringBuilder sb = new StringBuilder();
            String sha = reportLine(report, "SHA-256:");
            String md5 = reportLine(report, "MD5:");
            if (sha != null) sb.append(sha).append('\n');
            if (md5 != null) sb.append(md5).append('\n');
            sb.append("البصمة تتغير لو تغيّر أي بايت في الملف، فهي للتحقق من سلامة النسخة.");
            return sb.toString().trim();
        }
        if (has(q, "اسم التطبيق", "app name")) {
            return "اسم التطبيق: " + p.name + " (" + p.packageName + ")";
        }
        return null;
    }

    private static String countOr(String report, String title) {
        int c = reportCount(report, title);
        return c >= 0 ? String.valueOf(c) : "غير معروف";
    }

    private static String componentAnswer(String report, String title, String kind) {
        int count = reportCount(report, title);
        List<String> names = reportComponents(report, title, 30);
        if (count == 0 || names.isEmpty()) {
            return "لا يوجد " + kind + " معلن في هذا التطبيق حسب التقرير.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(title).append(" (").append(count).append(") — كل واحد ")
                .append(kind).append(":\n");
        for (String n : names) sb.append("• ").append(n).append('\n');
        if (count > names.size()) {
            sb.append("… و").append(count - names.size())
                    .append(" أخرى في التقرير الكامل.");
        }
        return sb.toString().trim();
    }

    public static String summarize(ProjectInfo p) {
        StringBuilder sb = new StringBuilder();
        sb.append("ملخص «").append(p.name).append("»:\n");
        sb.append("• الحزمة: ").append(p.packageName).append('\n');
        sb.append("• الإصدار: ").append(p.versionName)
                .append(" (").append(p.versionCode).append(")\n");
        sb.append("• الحجم: ").append(humanSize(p.size)).append('\n');
        String sdk = reportLine(p.report, "minSdk");
        if (sdk != null) sb.append("• ").append(sdk).append('\n');
        List<String> perms = reportPermissions(p.report);
        int high = 0;
        for (String perm : perms) {
            if (permissionInfo(perm)[1].equals("عالية")) high++;
        }
        sb.append("• الصلاحيات: ").append(perms.size())
                .append(high > 0 ? " (منها " + high + " عالية الحساسية)" : "")
                .append('\n');
        sb.append("• الشاشات: ").append(countOr(p.report, "الأنشطة"))
                .append("، الخدمات: ").append(countOr(p.report, "الخدمات"))
                .append("، المستقبِلات: ").append(countOr(p.report, "المستقبِلات"))
                .append("، المزوّدون: ").append(countOr(p.report, "المزوّدون"))
                .append('\n');
        if (p.classCount >= 0) {
            sb.append("• الكلاسات المعرّفة: ").append(p.classCount)
                    .append("، الدوال: ").append(p.methodCount).append('\n');
        }
        String dex = reportLine(p.report, "ملفات DEX");
        if (dex != null) sb.append("• ").append(dex).append('\n');
        String abi = reportLine(p.report, "مكتبات أصلية");
        if (abi != null) sb.append("• ").append(abi).append('\n');
        String sig = reportLine(p.report, "التوقيع:");
        if (sig != null) sb.append("• ").append(sig).append('\n');
        sb.append("\nاسألني عن الصلاحيات أو الكلاسات أو التوقيع لتفاصيل أكثر، "
                + "أو افتح «الكود» واضغط أي كلاس لشرحه.");
        return sb.toString();
    }

    public static String humanSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        if (bytes < 1024L * 1024 * 1024) {
            return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024));
        }
        return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    // ---------------- errors ----------------
    public static String explainError(String raw, String q) {
        String low = raw == null ? "" : raw.toLowerCase(Locale.US);
        if (low.contains("install_failed_update_incompatible")
                || low.contains("signatures do not match")
                || has(q, "اختلاف التوقيع", "توقيع مختلف", "لا يثبت فوق")) {
            return "السبب: اختلاف التوقيع. النسخة المثبتة موقعة بمفتاح، والجديدة "
                    + "بمفتاح آخر، والنظام يرفض التحديث حمايةً لبيانات التطبيق.\n"
                    + "الحل: احذف النسخة القديمة أولًا ثم ثبّت الجديدة (ستفقد بياناتها)، "
                    + "أو وقّع الجديدة بنفس مفتاح القديمة إن كان عندك.";
        }
        if (low.contains("install_failed_version_downgrade")
                || has(q, "اصدار اقدم", "downgrade")) {
            return "السبب: versionCode النسخة الجديدة أقل من المثبتة، والنظام يرفض "
                    + "الرجوع لإصدار أقدم.\nالحل: احذف المثبتة أولًا، أو ارفع versionCode "
                    + "في النسخة الجديدة.";
        }
        if (low.contains("install_failed_insufficient_storage")
                || has(q, "لا توجد مساحه", "مساحه غير كافيه", "insufficient storage")) {
            return "السبب: مساحة الجهاز غير كافية للتثبيت.\nالحل: حرّر مساحة "
                    + "(احذف ملفات/تطبيقات أو انقلها) ثم أعد التثبيت.";
        }
        if (low.contains("install_failed_invalid_apk")
                || low.contains("install_parse_failed")
                || has(q, "تعذر تحليل", "parse error", "مشكله في تحليل الحزمه")) {
            return "السبب غالبًا: ملف APK ناقص/تالف (تنزيل لم يكتمل) أو غير موقّع، "
                    + "أو مبني لمعمارية/إصدار لا يدعمه جهازك.\n"
                    + "الحل: تأكد من حجم الملف بالبايت وأعد تنزيله، وتأكد أنه موقّع "
                    + "(من تبويب التوقيع)، وأن minSdk لا يتجاوز إصدار أندرويد جهازك.";
        }
        if (low.contains("install_failed_no_matching_abis")
                || has(q, "no matching abis", "معماريه غير مدعومه")) {
            return "السبب: التطبيق فيه مكتبات أصلية (.so) لمعمارية لا يدعمها جهازك "
                    + "(مثل arm64 فقط وجهازك 32-بت).\nالحل: استخدم نسخة بمعمارية جهازك.";
        }
        if (low.contains("install_failed_") || low.contains("install failed")) {
            return "فشل تثبيت من النظام. الأسباب الشائعة: اختلاف التوقيع مع النسخة "
                    + "المثبتة، أو versionCode أقدم، أو مساحة غير كافية، أو ملف ناقص.\n"
                    + "انسخ رمز الخطأ كاملًا (INSTALL_FAILED_...) وأرسله لي لأحدد السبب بالضبط.";
        }
        if (low.contains("classnotfound") || low.contains("noclassdeffound")) {
            return "السبب: الكود يطلب كلاسًا غير موجود وقت التشغيل — مكتبة ناقصة، "
                    + "أو كلاس حُذف/شُوّش اسمه بالتصغير (R8) بينما يُستدعى بالانعكاس "
                    + "(Reflection) باسمه النصي.\nالحل: تأكد من وجود المكتبة، وأضف قواعد "
                    + "keep للكلاسات المستدعاة بالاسم.";
        }
        if (low.contains("nosuchmethod") || low.contains("nosuchfield")) {
            return "السبب: الدالة/الحقل المطلوب غير موجود في النسخة الحالية من الكلاس "
                    + "— اختلاف إصدارات مكتبة، أو تشويش أسماء كسر الاستدعاء بالانعكاس.\n"
                    + "الحل: وحّد إصدار المكتبة بين البناء والتشغيل، وراجع قواعد التشويش.";
        }
        if (low.contains("unsatisfiedlinkerror")) {
            return "السبب: مكتبة أصلية .so مفقودة أو لمعمارية أخرى، أو دالة native "
                    + "غير موجودة فيها.\nالحل: تأكد من وجود lib/<معمارية جهازك>/*.so "
                    + "داخل APK ومن تطابق أسماء دوال JNI.";
        }
        if (low.contains("securityexception") || has(q, "صلاحيه مرفوضه",
                "permission denied", "permission denial")) {
            return "السبب: عملية تحتاج صلاحية غير ممنوحة: إما غير معلنة في "
                    + "AndroidManifest أو لم يوافق عليها المستخدم وقت التشغيل.\n"
                    + "الحل: أعلن الصلاحية في المانيفست واطلبها وقت التشغيل قبل الاستخدام، "
                    + "وتعامل مع الرفض بلطف.";
        }
        if (low.contains("nullpointerexception")) {
            return "السبب: استخدام قيمة null كأنها كائن (استدعاء دالة عليها أو قراءة حقلها).\n"
                    + "الحل: تتبّع سطر الخطأ في Logcat، وتأكد من تهيئة المتغير قبل استعماله "
                    + "أو افحص null قبل الاستدعاء.";
        }
        if (low.contains("outofmemory") || low.contains("oom")) {
            return "السبب: نفدت ذاكرة التطبيق، غالبًا صورة/ملف ضخم حُمّل كاملًا في الذاكرة.\n"
                    + "الحل: صغّر الصور قبل تحميلها، وعالج الملفات على دفعات (streaming) "
                    + "بدل تحميلها كلها.";
        }
        if (low.contains("403") || has(q, "رفض المزود", "permission_denied")) {
            return "خطأ 403 يعني أن الخادم فهم الطلب ورفضه: مفتاح API بلا صلاحية "
                    + "لهذا النموذج/المشروع، أو طبقة مجانية غير متاحة، أو نموذج محظور.\n"
                    + "الحل: اقرأ نص «رد المزود» كاملًا فهو يحدد السبب، وجرّب نموذجًا آخر "
                    + "أو مزودًا مجانيًا آخر (Groq/OpenRouter) من الإعدادات.";
        }
        if (low.contains("401") || has(q, "مفتاح غير صحيح", "invalid api key")) {
            return "خطأ 401 يعني مفتاح API غير صحيح أو منتهٍ أو نُسخ ناقصًا.\n"
                    + "الحل: أنشئ مفتاحًا جديدًا من صفحة المزود والصقه كاملًا بدون مسافات، "
                    + "ثم اضغط «فحص كامل».";
        }
        if (low.contains("429") || has(q, "حد الاستخدام", "rate limit", "quota")) {
            return "خطأ 429 يعني تجاوز حد الاستخدام (طلبات/توكنات) في الخطة الحالية.\n"
                    + "الحل: انتظر قليلًا، أو قصّر السياق المرسل، أو بدّل لنموذج/مزود آخر. "
                    + "الحدود المجانية تتجدد يوميًا غالبًا.";
        }
        if (low.contains("404") && has(q, "نموذج", "model")) {
            return "خطأ 404 للنموذج يعني أن اسمه غير موجود أو أُوقف عند المزود.\n"
                    + "الحل: اترك النموذج Default (تلقائي) ليختار المتاح ويبدّل تلقائيًا.";
        }
        if (has(q, "يغلق فجاه", "ينهار", "crash", "يتوقف التطبيق", "force close")) {
            return "انهيار التطبيق له أسباب كثيرة، وأسرع طريق لمعرفته هو رسالة الخطأ: "
                    + "ابحث عن اسم الاستثناء (مثل NullPointerException أو "
                    + "ClassNotFoundException) وانسخه لي هنا وبشرح سببه وحله. "
                    + "أشهر الأسباب: قيمة null، صلاحية ناقصة، مكتبة .so مفقودة، "
                    + "أو عمل ثقيل على خيط الواجهة.";
        }
        return null;
    }

    // ---------------- how-to ----------------
    private static String howTo(String q) {
        if (has(q, "كيف اوقع", "طريقه التوقيع", "توقيع apk", "اوقع التطبيق",
                "sign apk", "كيف أوقّع")) {
            return "خطوات التوقيع في مختبر APK:\n"
                    + "1) تبويب «التوقيع»: أنشئ مخزن مفاتيح .p12 باسم مستعار وكلمة مرور "
                    + "(أو استورد مخزنك).\n"
                    + "2) اختر APK للتوقيع، أو افتح مشروعًا وسيُوقّع هو.\n"
                    + "3) أدخل الاسم المستعار وكلمة المرور واضغط «توقيع وحفظ».\n"
                    + "الناتج موقّع v1+v2+v3 بمفتاحك. احتفظ بالمخزن وكلمة المرور؛ "
                    + "بدونها لا تقدر تحدّث تطبيقاتك الموقعة به.";
        }
        if (has(q, "اعاده بناء", "اعيد البناء", "ابني المعدل", "rebuild",
                "بناء apk")) {
            return "خطوات بناء نسخة معدّلة:\n"
                    + "1) افتح المشروع ← «الكود» ← «الملفات بالكامل».\n"
                    + "2) عدّل/استبدل/احذف/أضف ملفات — كل تغيير ينحفظ في «التغييرات المعلقة».\n"
                    + "3) اضغط «بناء APK المعدّل» فيُبنى ملف جديد بدون توقيع "
                    + "(الأصلي لا يُمس).\n"
                    + "4) وقّعه بمفتاحك من نفس الشاشة أو تبويب التوقيع، ثم احفظه/شاركه.\n"
                    + "تنبيه: التوقيع الجديد مختلف عن الأصلي، فلن يُثبّت فوق الأصلي "
                    + "وبعض التطبيقات تتحقق من توقيعها. لتطبيقاتك أو ما هو مصرح لك به فقط.";
        }
        if (has(q, "استخراج ملف", "استخرج", "extract")) {
            return "لاستخراج ملف من APK: افتح المشروع ← «الكود» ← «الملفات بالكامل»، "
                    + "تصفح المجلدات أو ابحث، اضغط الملف ثم «استخراج» واختر مكان الحفظ. "
                    + "الصور والصوتيات تقدر تعاينها وتشغّلها قبل الاستخراج.";
        }
        if (has(q, "استبدال ملف", "استبدل", "replace")) {
            return "لاستبدال ملف داخل APK: من «الملفات بالكامل» اضغط الملف ← «استبدال» "
                    + "واختر البديل من جهازك. التغيير يدخل «التغييرات المعلقة» ولا يمس "
                    + "الأصلي، ثم «بناء APK المعدّل» ووقّعه بمفتاحك قبل التثبيت.";
        }
        if (has(q, "تغيير اسم التطبيق", "تغيير الاسم", "rename app",
                "تغيير ايقونه", "تغيير الأيقونة")) {
            return "اسم التطبيق وأيقونته معرّفان في AndroidManifest.xml وموارد res. "
                    + "من «الملفات بالكامل» افتح AndroidManifest.xml لعرضه مفكوكًا "
                    + "وقراءته، واستبدل ملفات الأيقونة في res/mipmap-* بصورك بنفس "
                    + "الأسماء والأبعاد، ثم ابنِ ووقّع. تعديل قيم المانيفست الثنائي "
                    + "مباشرة غير مدعوم هنا حفاظًا على سلامة الملف.";
        }
        if (has(q, "مفتاح groq", "مفتاح openrouter", "مفتاح gemini",
                "من فين المفتاح", "اجيب المفتاح", "أجيب المفتاح")) {
            return "المفاتيح من صفحات المزودين، وكل بطاقة في الإعدادات فيها زر "
                    + "«فتح صفحة إنشاء المفتاح»:\n"
                    + "• Groq: console.groq.com/keys (مجاني)\n"
                    + "• OpenRouter: openrouter.ai/settings/keys (نماذج مجانية)\n"
                    + "• Gemini: aistudio.google.com ثم API keys\n"
                    + "الصق المفتاح في بطاقته واضغط «فحص كامل». لا ترسل مفتاحك في أي محادثة.";
        }
        if (has(q, "النموذج الاوفلاين", "نموذج اوفلاين", "بدون نت",
                "offline model", "تنزيل النموذج")) {
            return "النموذج الأوفلاين ذكاء حقيقي يعمل على جهازك بدون نت بعد تنزيله مرة "
                    + "واحدة. من الإعدادات ← قسم «النموذج الأوفلاين» اختر النموذج "
                    + "(0.5B أسرع وأصغر، 1.5B أذكى) واضغط «تنزيل» بنفسك — لا ينزّل "
                    + "تلقائيًا أبدًا. بعد اكتماله اختره من زر المزود أعلى المحادثة.";
        }
        return null;
    }

    // ---------------- concepts ----------------
    private static String conceptAnswer(String q) {
        if (has(q, "ما هو dex", "ماهو dex", "classes.dex", "ملف dex")) {
            return "ملف classes.dex هو كود التطبيق المترجم بصيغة Dalvik/ART التي "
                    + "يشغّلها أندرويد: فيه الكلاسات والدوال والنصوص. التطبيق الكبير "
                    + "ينقسم لعدة ملفات classes2.dex وclasses3.dex... من «الكلاسات فقط» "
                    + "تقدر تتصفحها وتشرح أي كلاس ودالة فيها.";
        }
        if (has(q, "ما هو apk", "ماهو apk", "صيغه apk")) {
            return "APK هو حزمة تثبيت أندرويد: ملف ZIP فيه الكود (classes.dex) "
                    + "والموارد (res) والأصول (assets) والمكتبات الأصلية (lib/*.so) "
                    + "وملف التعريف AndroidManifest.xml والتوقيع.";
        }
        if (has(q, "manifest", "مانيفست", "AndroidManifest")) {
            return "AndroidManifest.xml هو بطاقة تعريف التطبيق: اسمه وحزمته وصلاحياته "
                    + "ومكوناته (شاشات/خدمات/مستقبِلات) وأقل إصدار أندرويد يدعمه. "
                    + "داخل APK يكون بصيغة ثنائية، ومن «الملفات بالكامل» افتحه: "
                    + "يُعرض مفكوكًا، وتقدر تحرّر قيمه أو تستخدم «محرر المانيفست "
                    + "الموجّه» للاسم والإصدار والصلاحيات.";
        }
        if (has(q, "الفرق بين activity", "activity و fragment", "ما هو activity",
                "ما هي activity")) {
            return "Activity شاشة كاملة يراها المستخدم ويتنقل بينها، وFragment جزء "
                    + "شاشة يعيش داخل Activity ويمكن تبديله أو إعادة استخدامه في شاشات "
                    + "أخرى. لكل منهما دورة حياة: onCreate للبناء وonResume للمقدمة "
                    + "وonPause للمغادرة وonDestroy للنهاية.";
        }
        if (has(q, "ما هو smali", "سمالي")) {
            return "Smali هي لغة التجميع المقروءة لكود DEX: كل دالة تتحول لتعليمات "
                    + "نصية (invoke, move, return...). أدوات مثل apktool تفك DEX إلى "
                    + "Smali وتعيد بناءه. هنا: الكود ← الكلاسات فقط ← أي كلاس ← "
                    + "«تحرير Smali» يفكّه ويعيد تجميعه ويحفظه في التغييرات "
                    + "المعلقة، ومن ملف dex نفسه تقدر تبحث وتستبدل النصوص.";
        }
        if (has(q, "resources.arsc", "ما هو arsc")) {
            return "resources.arsc هو جدول موارد التطبيق المترجم: النصوص والألوان "
                    + "والأبعاد ومعرّفات كل مورد في res. من «الملفات بالكامل» افتحه "
                    + "واختر «محرر الموارد» لبحث وتحرير النصوص والألوان والقيم "
                    + "والبحث برقم المورد؛ القيم المركبة (styles) للعرض فقط.";
        }
        if (has(q, "hex", "ست عشري", "هيكس")) {
            return "محرر Hex يعدّل بايتات أي ملف مباشرة: افتح الملف من «الملفات "
                    + "بالكامل» ثم «محرر Hex» لتعديل/إدراج/حذف بايتات مع بحث وقفز "
                    + "لإزاحة وتراجع. خطأ بايت واحد قد يكسر الملف، فجرّب على نسخة "
                    + "من تطبيقك واحتفظ بالأصلي.";
        }
        if (has(q, "ملف so", ".so", "مكتبه اصليه", "jni")) {
            return "ملفات .so مكتبات أصلية بلغة C/C++ داخل مجلد lib حسب المعمارية "
                    + "(arm64-v8a غالبًا)، يستدعيها كود جافا عبر JNI في دوال native. "
                    + "تُستخدم للسرعة والألعاب والحماية والمكتبات الجاهزة.";
        }
        if (has(q, "obfuscat", "تشويش", "proguard", "r8")) {
            return "التشويش (Obfuscation) بأدوات مثل R8/ProGuard يصغّر التطبيق ويبدّل "
                    + "أسماء الكلاسات والدوال لأسماء قصيرة مثل a وb حتى يصعب فهم الكود. "
                    + "لذلك قد ترى كلاسات بلا معنى؛ اعرف دورها من الكلاس الأب والدوال "
                    + "والنصوص المرتبطة.";
        }
        if (has(q, "ما هو كلاس", "ما الكلاس", "what is a class")) {
            return "الكلاس قالب يعرّف شيئًا: حقوله (بياناته) ودوالّه (أفعاله). "
                    + "من القالب تُنشأ نسخ (Objects) بكلمة new. مثال: كلاس User فيه "
                    + "حقل name ودالة getName، وكل مستخدم نسخة منه.";
        }
        if (has(q, "ما هي داله", "ما الداله", "what is a method", "function")) {
            return "الدالة قطعة كود باسم، تستلم معاملات وتنفّذ عملًا وترجع نتيجة "
                    + "أو لا ترجع (void). تتكرر أنماطها: get للقراءة وset للكتابة "
                    + "وon... للأحداث ودوال دورة الحياة — واضغط أي دالة في «الكود» "
                    + "وبشرح نمطها.";
        }
        return null;
    }

    private static String namedPattern(String raw, String q) {
        // "اشرح onCreate" / "ما هي getName" / a bare method/class name
        String[] tokens = raw.split("[\\s,،;؛()]+");
        for (String token : tokens) {
            String t = token.trim();
            if (t.matches("[A-Za-z_$][A-Za-z0-9_$]*") && t.length() >= 3
                    && (has(q, "اشرح", "ما هي", "ما هو", "معنى", "explain", "what")
                            || tokens.length <= 2)) {
                DexIndex.MethodInfo m = new DexIndex.MethodInfo();
                m.name = t;
                m.returnType = t.startsWith("is") || t.startsWith("has")
                        ? "boolean" : "void";
                m.hasCode = true;
                DexIndex.ClassInfo owner = new DexIndex.ClassInfo();
                owner.name = "?";
                owner.defined = true;
                Explainer.Explanation ex = Explainer.explainMethod(owner, m);
                if (ex.badge != null && !ex.badge.contains("مشوّش")) {
                    return ex.body.replace("في الكلاس: ?\n", "");
                }
            }
            if (t.matches("([a-z][a-z0-9_]*\\.)+[A-Z][A-Za-z0-9_$]*")) {
                DexIndex.ClassInfo ci = new DexIndex.ClassInfo();
                ci.name = t;
                ci.defined = false;
                return Explainer.explainClass(ci).body;
            }
        }
        return null;
    }
}
