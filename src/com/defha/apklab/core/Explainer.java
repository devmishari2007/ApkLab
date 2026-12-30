package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pattern-based Arabic explainer for classes, methods and fields.
 * Recognises the repeated Android/Java patterns (lifecycle, listeners,
 * getters/setters, constructors, adapters, builders, singletons...)
 * from the name + signature + containing class. Pure Java.
 */
public final class Explainer {
    private Explainer() {}

    public static final class Explanation {
        public String title;
        public String badge;   // «نمط متكرر: ...» or null
        public String body;
    }

    // ---------------- flags ----------------
    public static String flagsArabic(int flags, boolean isClass) {
        List<String> out = new ArrayList<String>();
        if ((flags & DexIndex.ACC_PUBLIC) != 0) out.add("عام (public) — متاح من أي مكان");
        if ((flags & DexIndex.ACC_PRIVATE) != 0) out.add("خاص (private) — داخل الكلاس فقط");
        if ((flags & DexIndex.ACC_PROTECTED) != 0) out.add("محمي (protected) — للكلاس وأبنائه وحزمته");
        if ((flags & DexIndex.ACC_STATIC) != 0) out.add("ثابت (static) — تابع للكلاس نفسه لا لنسخة منه");
        if ((flags & DexIndex.ACC_FINAL) != 0) {
            out.add(isClass ? "نهائي (final) — لا يمكن الوراثة منه"
                    : "نهائي (final) — لا يمكن تغييره/تجاوزه بعد تعريفه");
        }
        if ((flags & DexIndex.ACC_ABSTRACT) != 0) {
            out.add(isClass ? "مجرد (abstract) — قالب لا يُنشأ مباشرة، لازم كلاس يرثه ويكمله"
                    : "مجردة (abstract) — معلنة بدون تنفيذ، والكلاس الوارث ينفذها");
        }
        if ((flags & DexIndex.ACC_INTERFACE) != 0) out.add("واجهة (interface) — عقد يحدد دوالًا لازم تنفيذها");
        if ((flags & DexIndex.ACC_ANNOTATION) != 0) out.add("تعليق توضيحي (annotation)");
        if ((flags & DexIndex.ACC_ENUM) != 0) out.add("تعداد (enum) — قيم ثابتة محدودة");
        if ((flags & DexIndex.ACC_NATIVE) != 0) out.add("أصلية (native) — تنفيذها في مكتبة .so بلغة C/C++");
        if ((flags & DexIndex.ACC_SYNTHETIC) != 0) out.add("مولّدة (synthetic) — أنشأها المترجم، ليست مكتوبة يدويًا");
        if ((flags & DexIndex.ACC_CONSTRUCTOR) != 0) out.add("بانية (constructor)");
        if ((flags & DexIndex.ACC_SYNCHRONIZED) != 0
                || (flags & DexIndex.ACC_DECLARED_SYNCHRONIZED) != 0) {
            out.add("متزامنة (synchronized) — خيط واحد فقط ينفذها في نفس الوقت");
        }
        if (out.isEmpty()) out.add("بدون معدّلات ظاهرة (package-private افتراضيًا)");
        StringBuilder sb = new StringBuilder();
        for (String s : out) sb.append("• ").append(s).append('\n');
        return sb.toString().trim();
    }

    public static boolean isObfuscated(String name) {
        if (name == null) return true;
        String simple = DexIndex.simpleName(name);
        int dollar = simple.indexOf('$');
        if (dollar > 0) simple = simple.substring(0, dollar);
        if (simple.length() <= 2) return true;
        // a, b, a1, aa, x0 ... style names
        return simple.matches("[a-z]{1,2}[0-9]*");
    }

    // ---------------- class explanation ----------------
    public static Explanation explainClass(DexIndex.ClassInfo ci) {
        Explanation ex = new Explanation();
        ex.title = ci.name;
        String simple = ci.simpleName();
        StringBuilder sb = new StringBuilder();
        String role = classRole(ci);
        if (role != null) {
            ex.badge = "نمط معروف: " + roleBadge(ci);
            sb.append(role).append("\n\n");
        } else if (isObfuscated(ci.name)) {
            ex.badge = "اسم مشوّش (obfuscated)";
            sb.append("اسم هذا الكلاس قصير ومشوّش، غالبًا بفعل أدوات تصغير/تشويش "
                    + "مثل R8/ProGuard، فالاسم وحده ما يدل على دوره. اعرف دوره من: "
                    + "الكلاس الأب والواجهات، وأسماء دواله وحقوله، والنصوص المرتبطة به، "
                    + "ومن يستدعيه.\n\n");
        } else {
            sb.append("كلاس «").append(simple).append("» في الحزمة ")
                    .append(ci.packageName().length() > 0 ? ci.packageName() : "(بدون حزمة)")
                    .append(". دوره يُستنتج من اسمه ودوالّه وحقوله تحت.\n\n");
        }
        if (!ci.defined) {
            sb.append("هذا الكلاس مرجعي فقط: التطبيق يستخدمه لكن تعريفه ليس داخل "
                    + "ملفات DEX لهذا التطبيق (غالبًا من نظام أندرويد أو مكتبة خارجية)، "
                    + "لذلك لا توجد قائمة دوال له هنا.\n\n");
        }
        if (ci.superclass != null) {
            sb.append("يرث من: ").append(ci.superclass).append('\n');
            String superRole = superclassRole(ci.superclass);
            if (superRole != null) sb.append(superRole).append('\n');
        }
        if (!ci.interfaces.isEmpty()) {
            sb.append("ينفّذ واجهات: ");
            for (int i = 0; i < ci.interfaces.size(); i++) {
                if (i > 0) sb.append("، ");
                sb.append(ci.interfaces.get(i));
            }
            sb.append('\n');
        }
        sb.append("\nالمعدّلات:\n").append(flagsArabic(ci.accessFlags, true)).append('\n');
        if (ci.defined) {
            sb.append("\nالحقول: ").append(ci.fields.size())
                    .append("  •  الدوال: ").append(ci.methods.size())
                    .append(" (مباشرة ").append(ci.directMethods().size())
                    .append("، افتراضية ").append(ci.virtualMethods().size()).append(")\n");
            List<String> highlights = classHighlights(ci);
            if (!highlights.isEmpty()) {
                sb.append("\nأبرز ما فيه:\n");
                for (String h : highlights) sb.append("• ").append(h).append('\n');
            }
        }
        ex.body = sb.toString().trim();
        return ex;
    }

    private static List<String> classHighlights(DexIndex.ClassInfo ci) {
        List<String> out = new ArrayList<String>();
        int lifecycle = 0, listeners = 0, getters = 0, setters = 0, ctors = 0;
        boolean hasInstance = false, hasBuilder = false;
        for (DexIndex.MethodInfo m : ci.methods) {
            if (isLifecycle(m.name)) lifecycle++;
            if (m.name.startsWith("on") && m.name.length() > 2
                    && Character.isUpperCase(m.name.charAt(2))) listeners++;
            if (isGetter(m)) getters++;
            if (isSetter(m)) setters++;
            if (m.isConstructor()) ctors++;
            if (m.name.equals("getInstance")) hasInstance = true;
            if (m.name.equals("builder") || m.name.equals("build")) hasBuilder = true;
        }
        if (ctors > 0) out.add(ctors + " دالة بانية <init> لإنشاء نسخ من الكلاس");
        if (lifecycle > 0) out.add(lifecycle + " دالة دورة حياة (onCreate/onResume...)");
        if (listeners > lifecycle) out.add("دوال استجابة لأحداث (onClick/on...Changed...)");
        if (getters + setters > 0) {
            out.add(getters + " دالة قراءة (get/is/has) و" + setters
                    + " دالة كتابة (set) — نمط بيانات/إعدادات");
        }
        if (hasInstance) out.add("getInstance — نمط النسخة الوحيدة (Singleton)");
        if (hasBuilder) out.add("builder/build — نمط الباني (Builder)");
        for (DexIndex.FieldInfo f : ci.fields) {
            if ((f.accessFlags & DexIndex.ACC_STATIC) != 0
                    && (f.accessFlags & DexIndex.ACC_FINAL) != 0
                    && f.name.matches("[A-Z][A-Z0-9_]*")) {
                out.add("ثابت " + f.name + " من نوع " + DexIndex.shortType(f.type));
                if (out.size() >= 6) break;
            }
        }
        return out;
    }

    private static String roleBadge(DexIndex.ClassInfo ci) {
        String s = ci.superclass == null ? "" : ci.superclass;
        String n = ci.simpleName();
        if (s.endsWith("Activity") || n.endsWith("Activity")) return "شاشة (Activity)";
        if (s.endsWith("Fragment") || n.endsWith("Fragment")) return "جزء شاشة (Fragment)";
        if (s.endsWith("Service") || n.endsWith("Service")) return "خدمة (Service)";
        if (s.contains("BroadcastReceiver") || n.endsWith("Receiver")) return "مستقبِل بث";
        if (s.contains("ContentProvider") || n.endsWith("Provider")) return "مزوّد محتوى";
        if (s.contains("Adapter") || n.endsWith("Adapter")) return "محول قائمة (Adapter)";
        if (s.contains("ViewModel") || n.endsWith("ViewModel")) return "ViewModel";
        if (s.contains("Application") || n.endsWith("Application")) return "كلاس التطبيق";
        if (n.endsWith("Builder")) return "باني (Builder)";
        if (n.endsWith("Listener") || n.endsWith("Callback")) return "مستمع/رد نداء";
        if (n.contains("$")) return "كلاس داخلي";
        return "كلاس معروف الدور";
    }

    private static String classRole(DexIndex.ClassInfo ci) {
        String s = ci.superclass == null ? "" : ci.superclass;
        String n = ci.simpleName();
        String base = DexIndex.simpleName(n.contains("$")
                ? n.substring(n.indexOf('$') + 1) : n);
        if (s.endsWith("Activity") || n.endsWith("Activity")) {
            return "هذا كلاس شاشة (Activity): يمثل واجهة يراها المستخدم، "
                    + "ودوال دورة حياته مثل onCreate وonResume وonPause تُستدعى "
                    + "من النظام عند فتح الشاشة والرجوع لها وإغلاقها.";
        }
        if (s.endsWith("Fragment") || n.endsWith("Fragment")) {
            return "هذا جزء شاشة (Fragment): قطعة واجهة تعيش داخل Activity، "
                    + "لها دورة حياة خاصة (onCreateView لبناء الواجهة، onDestroyView لهدمها).";
        }
        if (s.endsWith("Service") || n.endsWith("Service")) {
            return "هذا كلاس خدمة (Service): يعمل في الخلفية بدون واجهة، "
                    + "مثل تشغيل صوت أو مزامنة بيانات، ويبدأ بـ onStartCommand أو يُربط بـ onBind.";
        }
        if (s.contains("BroadcastReceiver") || n.endsWith("Receiver")) {
            return "هذا مستقبِل بث (BroadcastReceiver): يستقبل أحداثًا من النظام "
                    + "أو التطبيقات في دالة onReceive، مثل انتهاء الإقلاع أو تغيّر الشبكة.";
        }
        if (s.contains("ContentProvider") || n.endsWith("Provider")) {
            return "هذا مزوّد محتوى (ContentProvider): يشارك بيانات التطبيق "
                    + "مع تطبيقات أخرى عبر روابط content:// ودوال query/insert/update/delete.";
        }
        if (s.contains("RecyclerView") || s.endsWith("Adapter") || n.endsWith("Adapter")) {
            return "هذا محول (Adapter): يربط البيانات بعناصر قائمة أو شبكة، "
                    + "ودواله مثل getCount وgetView أو onBindViewHolder تُستدعى "
                    + "لرسم كل عنصر.";
        }
        if (s.contains("ViewModel") || n.endsWith("ViewModel")) {
            return "هذا ViewModel: يحتفظ ببيانات الشاشة وحالتها حتى لو أُعيد "
                    + "بناء الواجهة (مثل تدوير الجوال)، ويفصل البيانات عن العرض.";
        }
        if (s.contains("Application") || n.endsWith("Application")) {
            return "هذا كلاس التطبيق (Application): أول ما يُنشأ عند تشغيل التطبيق، "
                    + "ودالة onCreate فيه مكان تهيئة عامة لكل التطبيق.";
        }
        if (n.endsWith("Builder")) {
            return "هذا باني (Builder): يجمع الإعدادات خطوة خطوة بدوال متسلسلة "
                    + "ثم دالة build() تنشئ الكائن النهائي.";
        }
        if (n.endsWith("Listener") || n.endsWith("Callback")
                || (ci.accessFlags & DexIndex.ACC_INTERFACE) != 0) {
            return "هذه واجهة/مستمع: تعرّف دوال رد نداء تُستدعى عند حدوث شيء "
                    + "(ضغطة، انتهاء تحميل، خطأ...)، وكلاس آخر ينفّذها.";
        }
        if (n.contains("$")) {
            if (base.matches("[0-9]+")) {
                return "هذا كلاس داخلي مجهول الاسم (Anonymous): أنشأه المترجم "
                        + "لتنفيذ مستمع أو مهمة قصيرة داخل كلاس آخر، وغالبًا "
                        + "يستجيب لحدث واحد مثل ضغطة زر.";
            }
            return "هذا كلاس داخلي (Inner Class) معرّف داخل كلاس آخر، "
                    + "وغالبًا مساعد صغير له أو مستمع لأحداثه.";
        }
        if (n.endsWith("Exception") || n.endsWith("Error")) {
            return "هذا كلاس خطأ/استثناء: يُرمى عند حدوث مشكلة معينة "
                    + "ويُمسك بـ try/catch لمعالجتها.";
        }
        if (n.endsWith("Task") || s.contains("AsyncTask") || ci.interfaces.contains("java.lang.Runnable")) {
            return "هذا كلاس مهمة: ينفّذ عملًا، غالبًا في خيط خلفي، "
                    + "ودالة run أو doInBackground هي قلب التنفيذ.";
        }
        if (n.endsWith("Helper") || n.endsWith("Utils") || n.endsWith("Util")
                || n.endsWith("Manager")) {
            return "هذا كلاس مساعد/مدير: يجمع دوال خدمية جاهزة يستدعيها باقي التطبيق، "
                    + "وغالبًا دواله static.";
        }
        if (n.endsWith("Model") || n.endsWith("Data") || n.endsWith("Info")
                || n.endsWith("Item") || n.endsWith("Entity")) {
            return "هذا غالبًا كلاس بيانات (Model): يحتفظ بقيم في حقوله "
                    + "مع دوال قراءة وكتابة get/set، بدون منطق معقد.";
        }
        return null;
    }

    private static String superclassRole(String superclass) {
        String s = DexIndex.simpleName(superclass);
        if (s.equals("Object")) return "الكلاس الأب هو Object — أصل كل الكلاسات في جافا.";
        if (s.endsWith("Activity")) return "يرث من Activity، أي أنه شاشة.";
        if (s.endsWith("Fragment")) return "يرث من Fragment، أي جزء شاشة.";
        if (s.endsWith("Service")) return "يرث من Service، أي خدمة خلفية.";
        if (s.equals("Thread")) return "يرث من Thread، أي خيط تنفيذ مستقل.";
        if (s.contains("Exception") || s.contains("Throwable")) {
            return "يرث من " + s + "، أي أنه نوع خطأ يُرمى ويُمسك.";
        }
        if (s.startsWith("android.") || superclass.startsWith("android.")
                || superclass.startsWith("androidx.")) {
            return "الكلاس الأب من مكتبات أندرويد (" + superclass + ").";
        }
        return null;
    }

    // ---------------- method explanation ----------------
    public static boolean isLifecycle(String name) {
        return name.equals("onCreate") || name.equals("onStart")
                || name.equals("onResume") || name.equals("onPause")
                || name.equals("onStop") || name.equals("onDestroy")
                || name.equals("onRestart") || name.equals("onCreateView")
                || name.equals("onViewCreated") || name.equals("onDestroyView")
                || name.equals("onAttach") || name.equals("onDetach")
                || name.equals("onActivityCreated") || name.equals("onSaveInstanceState")
                || name.equals("onRestoreInstanceState") || name.equals("onNewIntent")
                || name.equals("onActivityResult") || name.equals("onRequestPermissionsResult")
                || name.equals("onStartCommand") || name.equals("onBind")
                || name.equals("onUnbind") || name.equals("onReceive");
    }

    public static boolean isGetter(DexIndex.MethodInfo m) {
        if (!m.paramTypes.isEmpty() || "void".equals(m.returnType)) return false;
        String n = m.name;
        return (n.startsWith("get") && n.length() > 3)
                || (n.startsWith("is") && n.length() > 2
                        && "boolean".equals(m.returnType))
                || (n.startsWith("has") && n.length() > 3
                        && "boolean".equals(m.returnType))
                || (n.startsWith("can") && n.length() > 3
                        && "boolean".equals(m.returnType));
    }

    public static boolean isSetter(DexIndex.MethodInfo m) {
        return m.name.startsWith("set") && m.name.length() > 3
                && m.paramTypes.size() == 1;
    }

    public static Explanation explainMethod(DexIndex.ClassInfo owner,
                                            DexIndex.MethodInfo m) {
        Explanation ex = new Explanation();
        ex.title = m.signature();
        StringBuilder sb = new StringBuilder();
        String[] pattern = methodPattern(owner, m); // {badge, text}
        if (pattern != null) {
            ex.badge = "نمط متكرر: " + pattern[0];
            sb.append(pattern[1]).append("\n\n");
        } else if (isObfuscated(m.name)) {
            ex.badge = "اسم مشوّش (obfuscated)";
            sb.append("اسم الدالة «").append(m.name).append("» مشوّش بأدوات "
                    + "التصغير، فلا يدل على عملها. استنتج عملها من: نوع الإرجاع "
                    + "والمعاملات، والكلاس الذي يحتويها، والنصوص داخلها، ومن يستدعيها.\n\n");
        } else {
            sb.append("دالة «").append(m.name).append("» — اسمها يوحي بأنها "
                    + verbGuess(m.name) + ".\n\n");
        }
        sb.append("في الكلاس: ").append(owner != null ? owner.name : "?").append('\n');
        sb.append("نوعها: ").append(m.direct
                ? "مباشرة (direct) — static أو private أو بانية، تُستدعى على الكلاس نفسه"
                : "افتراضية (virtual) — تُستدعى على نسخة من الكلاس ويمكن تجاوزها في الأبناء")
                .append('\n');
        sb.append(m.hasCode ? "لها تنفيذ (كود) داخل هذا التطبيق.\n"
                : "لا تنفيذ لها هنا — مجردة أو أصلية (native) أو من واجهة.\n");
        sb.append("\nالمعاملات:\n");
        if (m.paramTypes.isEmpty()) {
            sb.append("• لا معاملات — لا تحتاج مدخلات.\n");
        } else {
            for (int i = 0; i < m.paramTypes.size(); i++) {
                sb.append("• ").append(m.paramTypes.get(i)).append(" — ")
                        .append(typeMeaning(m.paramTypes.get(i))).append('\n');
            }
        }
        sb.append("\nالإرجاع: ").append(m.returnType).append(" — ");
        if ("void".equals(m.returnType)) {
            sb.append("لا ترجع قيمة؛ تنفّذ عملًا فقط.\n");
        } else if ("boolean".equals(m.returnType)) {
            sb.append("ترجع صح/خطأ، غالبًا جواب سؤال أو نجاح/فشل.\n");
        } else {
            sb.append(typeMeaning(m.returnType)).append('\n');
        }
        sb.append("\nالمعدّلات:\n").append(flagsArabic(m.accessFlags, false));
        ex.body = sb.toString().trim();
        return ex;
    }

    private static String[] methodPattern(DexIndex.ClassInfo owner,
                                          DexIndex.MethodInfo m) {
        String n = m.name;
        if (m.isConstructor()) {
            return new String[]{"دالة بانية (Constructor)",
                    "هذه الدالة البانية <init>: تُستدعى تلقائيًا عند إنشاء نسخة "
                            + "جديدة من الكلاس بكلمة new، وتهيّئ حقوله وقيمه الأولى. "
                            + "معاملاتها هي ما يجب تمريره عند الإنشاء."};
        }
        if (m.isStaticInit()) {
            return new String[]{"تهيئة ثابتة (Static Initializer)",
                    "هذه <clinit>: تُنفّذ مرة واحدة فقط عند أول تحميل للكلاس، "
                            + "وتهيّئ الحقول والثوابت الـ static."};
        }
        String life = lifecycleText(n);
        if (life != null) return new String[]{"دالة دورة حياة", life};
        if (n.equals("onClick")) {
            return new String[]{"مستمع ضغطة",
                    "تُستدعى عند ضغط المستخدم على عنصر واجهة (زر غالبًا). "
                            + "المعامل View هو العنصر المضغوط، ومنه يُعرف أي زر ضُغط."};
        }
        if (n.equals("onLongClick")) {
            return new String[]{"مستمع ضغطة مطولة",
                    "تُستدعى عند الضغط المطوّل على عنصر. إرجاع true يعني "
                            + "أن الحدث استُهلك ولا يكمل لضغطة عادية."};
        }
        if (n.equals("onItemClick") || n.equals("onItemSelected")
                || n.equals("onItemLongClick")) {
            return new String[]{"مستمع اختيار عنصر",
                    "تُستدعى عند اختيار/ضغط عنصر من قائمة أو قائمة منسدلة، "
                            + "وتستلم موضعه (position) ومعرّفه."};
        }
        if (n.equals("onTextChanged") || n.equals("beforeTextChanged")
                || n.equals("afterTextChanged")) {
            return new String[]{"مستمع تغيّر نص",
                    "تُستدعى أثناء كتابة المستخدم في حقل نصي، وتستلم النص "
                            + "الجديد — تُستخدم للبحث الفوري والتحقق أثناء الكتابة."};
        }
        if (n.equals("onCheckedChanged")) {
            return new String[]{"مستمع مفتاح/خيار",
                    "تُستدعى عند تشغيل أو إطفاء مفتاح أو مربع اختيار، "
                            + "وتستلم الحالة الجديدة isChecked."};
        }
        if (n.startsWith("on") && n.length() > 2
                && Character.isUpperCase(n.charAt(2))) {
            return new String[]{"دالة حدث/رد نداء (Callback)",
                    "اسم يبدأ بـ on يعني غالبًا دالة حدث: النظام أو مكتبة "
                            + "يستدعيها عند وقوع شيء (انتهاء، تغيّر، خطأ) بدل أن "
                            + "تستدعيها أنت مباشرة. اقرأ بقية الاسم: «" + n.substring(2)
                            + "» هو الحدث نفسه."};
        }
        if (n.equals("toString")) {
            return new String[]{"تمثيل نصي",
                    "ترجع وصفًا نصيًا للكائن، تُستخدم عند طباعته أو تسجيله "
                            + "في السجل (Log) أو عرضه في قائمة."};
        }
        if (n.equals("equals")) {
            return new String[]{"مقارنة مساواة",
                    "تقارن هذا الكائن بكائن آخر وترجع true إذا كانا متساويين "
                            + "بالقيمة، وتُستخدم في القوائم والمجموعات والبحث."};
        }
        if (n.equals("hashCode")) {
            return new String[]{"بصمة رقمية",
                    "ترجع رقمًا يمثل الكائن، يُستخدم في الخرائط والمجموعات "
                            + "(HashMap/HashSet) لتسريع البحث، ويجب أن يتفق مع equals."};
        }
        if (n.equals("getInstance")) {
            return new String[]{"نسخة وحيدة (Singleton)",
                    "ترجع النسخة الوحيدة المشتركة من الكلاس، وتنشئها أول مرة "
                            + "فقط. نمط شائع للمديرين والإعدادات وقواعد البيانات."};
        }
        if (n.equals("builder") || n.equals("newBuilder") || n.equals("build")) {
            return new String[]{"باني (Builder)",
                    "جزء من نمط الباني: تجمع الإعدادات بدوال متسلسلة ثم "
                            + "build() تنشئ الكائن النهائي جاهزًا."};
        }
        if (n.equals("run")) {
            return new String[]{"تنفيذ خيط/مهمة",
                    "قلب مهمة تُنفّذ في خيط (Thread) أو مجدولة لاحقًا. "
                            + "ما داخلها يحدث بعيدًا عن واجهة المستخدم غالبًا."};
        }
        if (n.equals("call")) {
            return new String[]{"مهمة ترجع نتيجة",
                    "مثل run لكنها ترجع قيمة عند الانتهاء، وتُستخدم مع "
                            + "Executor وFuture للمهام الخلفية."};
        }
        if (n.equals("doInBackground")) {
            return new String[]{"عمل خلفي",
                    "تنفّذ عملًا ثقيلًا (شبكة/ملفات) في خيط خلفي، ونتيجتها "
                            + "تذهب إلى onPostExecute على واجهة المستخدم."};
        }
        if (n.equals("getView") || n.equals("onBindViewHolder")
                || n.equals("onCreateViewHolder") || n.equals("getCount")
                || n.equals("getItemCount") || n.equals("getItem")
                || n.equals("getItemId")) {
            return new String[]{"دالة محول قائمة (Adapter)",
                    "جزء من محول قائمة: النظام يستدعيها لمعرفة عدد العناصر "
                            + "أو لبناء/ملء صف عنصر عند موضع معين أثناء التمرير."};
        }
        if (n.equals("onMeasure") || n.equals("onLayout") || n.equals("onDraw")
                || n.equals("onTouchEvent") || n.equals("dispatchTouchEvent")) {
            return new String[]{"دالة عنصر واجهة مخصص (Custom View)",
                    "جزء من رسم/قياس/لمس عنصر واجهة مخصص: onMeasure لحساب "
                            + "الحجم، onLayout لترتيب الأبناء، onDraw للرسم على Canvas."};
        }
        if (isGetter(m)) {
            String prop = propertyOf(n);
            return new String[]{"دالة قراءة (Getter)",
                    "ترجع قيمة «" + prop + "» المحفوظة داخل الكائن، بدون تغيير شيء. "
                            + "نمط يتكرر في كلاسات البيانات والإعدادات."};
        }
        if (isSetter(m)) {
            String prop = propertyOf(n);
            return new String[]{"دالة كتابة (Setter)",
                    "تضبط قيمة «" + prop + "» داخل الكائن إلى القيمة الممررة، "
                            + "وغالبًا تحفظها في حقل بنفس الاسم."};
        }
        if (n.startsWith("init") || n.startsWith("setup") || n.startsWith("prepare")) {
            return new String[]{"تهيئة/إعداد",
                    "تهيّئ شيئًا قبل استعماله: إنشاء كائنات، ضبط قيم أولية، "
                            + "أو ربط مستمعين. غالبًا تُستدعى مرة واحدة في البداية."};
        }
        if (n.startsWith("load") || n.startsWith("fetch") || n.startsWith("download")) {
            return new String[]{"تحميل/جلب",
                    "تحمّل أو تجلب بيانات (من ملف أو شبكة أو قاعدة بيانات) "
                            + "وتجهّزها للاستعمال، وقد تكون بطيئة فتُستدعى في الخلفية."};
        }
        if (n.startsWith("save") || n.startsWith("store") || n.startsWith("persist")
                || n.startsWith("write")) {
            return new String[]{"حفظ/كتابة",
                    "تحفظ بيانات في ملف أو إعدادات أو قاعدة بيانات حتى تبقى "
                            + "بعد إغلاق التطبيق."};
        }
        if (n.startsWith("parse") || n.startsWith("decode") || n.startsWith("convert")) {
            return new String[]{"تحليل/تحويل",
                    "تحلّل نصًا أو بيانات خام وتحوّلها إلى كائنات/قيم مفهومة "
                            + "للبرنامج، مثل تحليل JSON أو رابط أو تاريخ."};
        }
        if (n.startsWith("format") || n.startsWith("encode")) {
            return new String[]{"تنسيق/ترميز",
                    "تنسّق قيمة للعرض أو الترميز: تحويل رقم/تاريخ/نص إلى صيغة "
                            + "جاهزة للعرض أو الإرسال."};
        }
        if (n.startsWith("check") || n.startsWith("validate") || n.startsWith("verify")) {
            return new String[]{"تحقق/فحص",
                    "تتحقق من شرط أو صحة بيانات (صلاحية، إدخال، توقيع...) "
                            + "وترجع غالبًا نتيجة صح/خطأ أو ترمي خطأ عند الفشل."};
        }
        if (n.startsWith("handle") || n.startsWith("process") || n.startsWith("onError")) {
            return new String[]{"معالجة",
                    "تعالج حدثًا أو بيانات أو خطأ وصل إليها وتتصرف بناءً عليه."};
        }
        if (n.startsWith("show") || n.startsWith("display") || n.startsWith("render")
                || n.startsWith("update") || n.startsWith("refresh")
                || n.startsWith("bind")) {
            return new String[]{"عرض/تحديث واجهة",
                    "تعرض شيئًا على الواجهة أو تحدّثه بقيم جديدة — من الدوال "
                            + "التي تربط البيانات بما يراه المستخدم."};
        }
        if (n.startsWith("start") || n.startsWith("stop") || n.startsWith("cancel")
                || n.startsWith("close") || n.startsWith("release")
                || n.startsWith("destroy") || n.startsWith("shutdown")) {
            return new String[]{"تشغيل/إيقاف",
                    "تبدأ أو توقف أو تغلق موردًا أو عملية (مشغّل، اتصال، "
                            + "خدمة...) وتحرّر ما يستخدمه."};
        }
        if (n.startsWith("create") || n.startsWith("make") || n.startsWith("new")) {
            return new String[]{"إنشاء",
                    "تنشئ وترجع كائنًا أو عنصرًا جديدًا جاهزًا، غالبًا بإعدادات "
                            + "ممررة كمعاملات."};
        }
        if (n.startsWith("find") || n.startsWith("search") || n.startsWith("query")
                || n.startsWith("lookup")) {
            return new String[]{"بحث",
                    "تبحث عن شيء (عنصر واجهة، سجل، قيمة) وترجعه أو ترجع "
                            + "null/قائمة فارغة عند عدم وجوده."};
        }
        if (n.startsWith("add") || n.startsWith("remove") || n.startsWith("insert")
                || n.startsWith("delete") || n.startsWith("clear")) {
            return new String[]{"إضافة/حذف من مجموعة",
                    "تضيف أو تحذف عنصرًا من قائمة/مجموعة/قاعدة بيانات يديرها الكلاس."};
        }
        if ((m.accessFlags & DexIndex.ACC_NATIVE) != 0) {
            return new String[]{"دالة أصلية (Native)",
                    "تنفيذها ليس في جافا بل في مكتبة .so بلغة C/C++ داخل مجلد lib، "
                            + "وتُستدعى عبر JNI. تُستخدم للسرعة أو الحماية أو مكتبات جاهزة."};
        }
        if ((m.accessFlags & DexIndex.ACC_ABSTRACT) != 0) {
            return new String[]{"دالة مجردة",
                    "معلنة بدون تنفيذ هنا؛ كل كلاس يرث هذا الكلاس ملزم بتنفيذها بطريقته."};
        }
        if ((m.accessFlags & DexIndex.ACC_SYNTHETIC) != 0 || n.contains("$")) {
            return new String[]{"مولّدة من المترجم",
                    "أنشأها مترجم جافا/كوتلن تلقائيًا (للامبدا أو الوصول لحقل خاص "
                            + "مثلًا)، ليست دالة كتبها المبرمج مباشرة."};
        }
        return null;
    }

    private static String lifecycleText(String n) {
        if (n.equals("onCreate")) {
            return "دالة دورة حياة تُستدعى مرة واحدة عند إنشاء الشاشة/الخدمة: "
                    + "هنا تُبنى الواجهة وتُهيّأ البيانات. معامل Bundle يحمل حالة "
                    + "محفوظة سابقة إن وجدت.";
        }
        if (n.equals("onStart")) return "تُستدعى عندما تصبح الشاشة مرئية للمستخدم.";
        if (n.equals("onResume")) {
            return "تُستدعى عندما تصبح الشاشة في المقدمة ويتفاعل معها المستخدم، "
                    + "وعند الرجوع لها من شاشة أخرى. مكان استئناف الكاميرا/الصوت/التحديثات.";
        }
        if (n.equals("onPause")) {
            return "تُستدعى عند مغادرة الشاشة للمقدمة جزئيًا (شاشة أخرى فوقها "
                    + "أو إطفاء الشاشة): مكان إيقاف الصوت وحفظ الحالة بسرعة.";
        }
        if (n.equals("onStop")) return "تُستدعى عندما لا تعود الشاشة مرئية إطلاقًا.";
        if (n.equals("onDestroy")) {
            return "آخر دالة دورة حياة: تُستدعى قبل تدمير الشاشة/الخدمة لتحرير الموارد.";
        }
        if (n.equals("onRestart")) return "تُستدعى عند رجوع شاشة متوقفة للظهور من جديد.";
        if (n.equals("onCreateView") || n.equals("onViewCreated")) {
            return "دالة Fragment لبناء واجهته وربط عناصرها بالمستمعين والبيانات.";
        }
        if (n.equals("onDestroyView")) return "تُستدعى عند هدم واجهة الـ Fragment.";
        if (n.equals("onAttach")) return "تُستدعى عند ارتباط الـ Fragment بالشاشة المضيفة.";
        if (n.equals("onDetach")) return "تُستدعى عند انفصال الـ Fragment عن مضيفه.";
        if (n.equals("onSaveInstanceState")) {
            return "تُستدعى لحفظ حالة الشاشة المؤقتة قبل احتمال تدميرها "
                    + "(تدوير الجوال مثلًا) لاستعادتها لاحقًا.";
        }
        if (n.equals("onActivityResult")) {
            return "تستلم نتيجة شاشة فُتحت لغرض (اختيار ملف/صورة مثلًا) "
                    + "مع رمز الطلب ورمز النتيجة والبيانات الراجعة.";
        }
        if (n.equals("onRequestPermissionsResult")) {
            return "تستلم جواب المستخدم على طلب صلاحية (كاميرا/موقع...): "
                    + "مقبولة أو مرفوضة.";
        }
        if (n.equals("onNewIntent")) {
            return "تُستدعى عندما تصل نية (Intent) جديدة لشاشة مفتوحة أصلًا.";
        }
        if (n.equals("onStartCommand")) {
            return "دالة خدمة تُستدعى عند كل أمر تشغيل لها، وقيمتها الراجعة "
                    + "تحدد هل يعيد النظام تشغيلها لو قُتلت.";
        }
        if (n.equals("onBind")) {
            return "دالة خدمة تُستدعى عندما يرتبط بها مكوّن آخر، وترجع قناة التواصل معها.";
        }
        if (n.equals("onReceive")) {
            return "دالة مستقبِل بث تُستدعى عند وصول حدث/رسالة بث، ومعامل "
                    + "Intent يحمل تفاصيل الحدث.";
        }
        return null;
    }

    private static String propertyOf(String name) {
        String rest = name;
        if (name.startsWith("get") || name.startsWith("set")
                || name.startsWith("has") || name.startsWith("can")) {
            rest = name.substring(3);
        } else if (name.startsWith("is")) {
            rest = name.substring(2);
        }
        if (rest.length() == 0) return name;
        return Character.toLowerCase(rest.charAt(0)) + rest.substring(1);
    }

    private static String verbGuess(String name) {
        String lower = name.toLowerCase(Locale.US);
        if (lower.startsWith("get")) return "تجلب قيمة وترجعها";
        if (lower.startsWith("set")) return "تضبط قيمة";
        if (lower.startsWith("is") || lower.startsWith("has")) return "تجيب بنعم/لا عن حالة";
        return "تنفّذ عملًا يدل عليه اسمها «" + name + "»";
    }

    public static String typeMeaning(String readable) {
        String base = readable.replace("[]", "");
        boolean array = readable.endsWith("[]");
        String meaning;
        if (base.equals("int") || base.equals("long") || base.equals("short")
                || base.equals("byte")) {
            meaning = "رقم صحيح";
        } else if (base.equals("float") || base.equals("double")) {
            meaning = "رقم عشري";
        } else if (base.equals("boolean")) {
            meaning = "قيمة صح/خطأ";
        } else if (base.equals("char")) {
            meaning = "حرف واحد";
        } else if (base.equals("void")) {
            meaning = "لا قيمة";
        } else if (base.equals("java.lang.String")) {
            meaning = "نص";
        } else if (base.equals("android.content.Context")) {
            meaning = "سياق التطبيق — بوابة الوصول لموارد النظام والخدمات";
        } else if (base.equals("android.content.Intent")) {
            meaning = "نية/رسالة لفتح شاشة أو خدمة أو بث حدث، تحمل بيانات إضافية";
        } else if (base.equals("android.os.Bundle")) {
            meaning = "حزمة قيم بمفاتيح، تُستخدم لتمرير البيانات وحفظ الحالة";
        } else if (base.equals("android.view.View")) {
            meaning = "عنصر واجهة (زر/نص/صورة...)";
        } else if (base.endsWith("Activity")) {
            meaning = "شاشة";
        } else if (base.contains("List") || base.contains("Collection")) {
            meaning = "قائمة عناصر";
        } else if (base.contains("Map")) {
            meaning = "خريطة مفاتيح وقيم";
        } else if (base.equals("java.io.File")) {
            meaning = "ملف على الجهاز";
        } else if (base.equals("android.net.Uri")) {
            meaning = "رابط/معرّف مورد (ملف أو محتوى)";
        } else if (base.equals("java.lang.Object")) {
            meaning = "أي كائن (النوع العام)";
        } else if (base.startsWith("android.") || base.startsWith("androidx.")) {
            meaning = "نوع من مكتبات أندرويد: " + DexIndex.simpleName(base);
        } else if (base.startsWith("java.") || base.startsWith("javax.")) {
            meaning = "نوع من مكتبة جافا: " + DexIndex.simpleName(base);
        } else {
            meaning = "كائن من كلاس " + DexIndex.simpleName(base);
        }
        return array ? "مصفوفة من " + meaning : meaning;
    }

    // ---------------- field explanation ----------------
    public static Explanation explainField(DexIndex.ClassInfo owner,
                                           DexIndex.FieldInfo f) {
        Explanation ex = new Explanation();
        ex.title = f.signature();
        StringBuilder sb = new StringBuilder();
        boolean constant = (f.accessFlags & DexIndex.ACC_STATIC) != 0
                && (f.accessFlags & DexIndex.ACC_FINAL) != 0;
        if (constant && f.name.matches("[A-Z][A-Z0-9_]*")) {
            ex.badge = "نمط متكرر: ثابت (Constant)";
            sb.append("حقل ثابت «").append(f.name).append("»: قيمة واحدة مشتركة "
                    + "لكل التطبيق لا تتغير، غالبًا مفتاح إعداد أو رمز أو حد أقصى.\n\n");
        } else if (isObfuscated(f.name)) {
            ex.badge = "اسم مشوّش (obfuscated)";
            sb.append("اسم الحقل مشوّش، فاعرف دوره من نوعه ومن الدوال التي تقرأه وتكتبه.\n\n");
        } else {
            sb.append("حقل «").append(f.name).append("» يحتفظ بقيمة داخل "
                    + (f.isStatic ? "الكلاس نفسه (مشتركة بين كل النسخ)"
                            : "كل نسخة من الكلاس على حدة") + ".\n\n");
        }
        String role = fieldRole(f);
        if (role != null) sb.append(role).append("\n\n");
        sb.append("في الكلاس: ").append(owner != null ? owner.name : "?").append('\n');
        sb.append("النوع: ").append(f.type).append(" — ")
                .append(typeMeaning(f.type)).append('\n');
        sb.append("\nالمعدّلات:\n").append(flagsArabic(f.accessFlags, false));
        ex.body = sb.toString().trim();
        return ex;
    }

    private static String fieldRole(DexIndex.FieldInfo f) {
        String n = f.name.toLowerCase(Locale.US);
        String t = f.type;
        if (n.equals("instance") || n.equals("singleton")) {
            return "غالبًا النسخة الوحيدة المشتركة من الكلاس (Singleton).";
        }
        if (n.contains("tag")) return "غالبًا وسم تسجيل (Log Tag) لرسائل التصحيح.";
        if (n.contains("context")) return "يحتفظ بسياق التطبيق للوصول لخدمات النظام.";
        if (n.contains("listener") || n.contains("callback")) {
            return "مستمع/رد نداء يُستدعى عند حدوث شيء.";
        }
        if (n.contains("handler")) return "معالج رسائل/مهام على خيط معين (غالبًا الواجهة).";
        if (n.contains("adapter")) return "محول يربط البيانات بقائمة على الواجهة.";
        if (n.contains("binding")) return "ربط عناصر الواجهة (ViewBinding) للوصول لها بالكود.";
        if (t.endsWith("View") || t.contains("TextView") || t.contains("Button")
                || t.contains("ImageView") || t.contains("RecyclerView")) {
            return "عنصر واجهة يحتفظ به الكلاس ليحدّثه أو يقرأ منه.";
        }
        if (n.startsWith("m") && f.name.length() > 1
                && Character.isUpperCase(f.name.charAt(1))) {
            return "بادئة m عادة أسلوب تسمية لحقول الكلاس في مشاريع أندرويد القديمة.";
        }
        return null;
    }

    /** One-line context block about a class for AI chat chips. */
    public static String classContext(DexIndex.ClassInfo ci, int maxMethods) {
        StringBuilder sb = new StringBuilder();
        sb.append("كلاس: ").append(ci.name).append('\n');
        if (ci.superclass != null) sb.append("يرث من: ").append(ci.superclass).append('\n');
        if (!ci.interfaces.isEmpty()) {
            sb.append("ينفّذ: ");
            for (int i = 0; i < ci.interfaces.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(ci.interfaces.get(i));
            }
            sb.append('\n');
        }
        sb.append("الحقول (").append(ci.fields.size()).append("):\n");
        for (int i = 0; i < Math.min(ci.fields.size(), 40); i++) {
            DexIndex.FieldInfo f = ci.fields.get(i);
            sb.append("  ").append(f.signature()).append('\n');
        }
        sb.append("الدوال (").append(ci.methods.size()).append("):\n");
        for (int i = 0; i < Math.min(ci.methods.size(), maxMethods); i++) {
            sb.append("  ").append(ci.methods.get(i).signature()).append('\n');
        }
        return sb.toString();
    }

    public static String methodContext(DexIndex.ClassInfo owner,
                                       DexIndex.MethodInfo m) {
        return "كلاس: " + (owner != null ? owner.name : "?")
                + (owner != null && owner.superclass != null
                        ? "\nيرث من: " + owner.superclass : "")
                + "\nدالة: " + m.signature()
                + "\nالمعدّلات: " + flagsArabic(m.accessFlags, false).replace("\n", "؛ ");
    }

    public static String fieldContext(DexIndex.ClassInfo owner,
                                      DexIndex.FieldInfo f) {
        return "كلاس: " + (owner != null ? owner.name : "?")
                + "\nحقل: " + f.signature();
    }
}
