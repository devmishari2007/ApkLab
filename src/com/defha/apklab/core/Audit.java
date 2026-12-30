package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * «فحص شامل أوفلاين» (v1.6): one-tap local audit of a project APK.
 * Pure Java, no network, no key. Findings are Arabic with severity.
 */
public final class Audit {
    private Audit() {}

    public static final int SEV_HIGH = 0;
    public static final int SEV_MED = 1;
    public static final int SEV_LOW = 2;
    public static final int SEV_INFO = 3;
    public static final String[] SEV_NAMES = {
            "عالية", "متوسطة", "منخفضة", "معلومة"};

    public static final class Finding {
        public int severity;
        public String title;
        public String detail;

        Finding(int severity, String title, String detail) {
            this.severity = severity;
            this.title = title;
            this.detail = detail;
        }
    }

    public static final class EntrySize {
        public String name;
        public long size;

        public EntrySize(String name, long size) {
            this.name = name;
            this.size = size;
        }
    }

    private static final String[] RISKY_PERMISSIONS = {
            "READ_SMS", "RECEIVE_SMS", "SEND_SMS", "READ_CALL_LOG",
            "RECORD_AUDIO", "CAMERA", "ACCESS_FINE_LOCATION",
            "READ_CONTACTS", "WRITE_CONTACTS", "READ_EXTERNAL_STORAGE",
            "WRITE_EXTERNAL_STORAGE", "MANAGE_EXTERNAL_STORAGE",
            "SYSTEM_ALERT_WINDOW", "REQUEST_INSTALL_PACKAGES",
            "QUERY_ALL_PACKAGES", "BIND_ACCESSIBILITY_SERVICE",
            "READ_PHONE_STATE", "CALL_PHONE", "BODY_SENSORS",
            "ACTIVITY_RECOGNITION", "BLUETOOTH_CONNECT",
    };

    /**
     * @param manifest    AndroidManifest.xml bytes (binary XML), may be null
     * @param entries     all zip entries with sizes
     * @param classCount  defined dex classes, -1 if unknown
     * @param certSummary signature summary text, may be empty
     * @param currentYear for targetSdk freshness judgement
     */
    public static List<Finding> audit(byte[] manifest,
                                      List<EntrySize> entries,
                                      int classCount,
                                      String certSummary,
                                      int currentYear) {
        List<Finding> out = new ArrayList<Finding>();
        AxmlEditor.ManifestInfo info = null;
        List<AxmlEditor.Attr> attrs = new ArrayList<AxmlEditor.Attr>();
        if (manifest != null) {
            try {
                info = AxmlEditor.manifestInfo(manifest);
                attrs = AxmlEditor.listAttrs(manifest);
            } catch (Exception e) {
                out.add(new Finding(SEV_MED, "تعذّرت قراءة المانيفست",
                        "فشل فك AndroidManifest.xml: " + e.getMessage()));
            }
        }
        if (info != null) {
            // permissions
            List<String> risky = new ArrayList<String>();
            for (String p : info.permissions) {
                for (String r : RISKY_PERMISSIONS) {
                    if (p.endsWith("." + r) || p.equals(r)) risky.add(p);
                }
            }
            if (!risky.isEmpty()) {
                out.add(new Finding(SEV_MED,
                        "صلاحيات حساسة (" + risky.size() + ")",
                        join(risky) + " — تأكد أنها لازمة فعلًا لوظيفة"
                                + " التطبيق، واشرحها للمستخدم عند الطلب."));
            } else {
                out.add(new Finding(SEV_INFO, "الصلاحيات",
                        info.permissions.isEmpty()
                                ? "لا صلاحيات معلنة — ممتاز للخصوصية."
                                : info.permissions.size()
                                        + " صلاحية، لا حساسة منها ظاهرة."));
            }
            if (info.hasDebuggable && info.debuggable) {
                out.add(new Finding(SEV_HIGH, "debuggable مفعّل",
                        "android:debuggable=true يسمح بفحص التطبيق"
                                + " وبياناته عبر ADB — عطّله في نسخة النشر"
                                + " (محرر المانيفست الموجّه)."));
            }
            if (info.hasAllowBackup && info.allowBackup) {
                out.add(new Finding(SEV_LOW, "النسخ الاحتياطي مسموح",
                        "allowBackup=true قد يعرّض بيانات التطبيق للنسخ"
                                + " عبر ADB/السحابة — راجعه إن كانت"
                                + " البيانات حساسة."));
            }
            if (info.targetSdk > 0 && info.targetSdk < 33) {
                out.add(new Finding(SEV_MED, "targetSdk قديم ("
                        + info.targetSdk + ")",
                        "متاجر التطبيقات تطلب targetSdk حديثًا،"
                                + " والسلوكيات الأمنية الجديدة لا تنطبق"
                                + " على القديم. حدّثه واختبر التوافق."));
            } else if (info.targetSdk >= 33) {
                out.add(new Finding(SEV_INFO, "targetSdk حديث ("
                        + info.targetSdk + ")", "جيد من ناحية التوافق"
                                + " وسياسات المتاجر الحالية."));
            }
            if (info.minSdk > 0 && info.minSdk < 24) {
                out.add(new Finding(SEV_LOW, "minSdk منخفض ("
                        + info.minSdk + ")",
                        "يدعم أجهزة قديمة جدًا — قد يفرض حلولًا"
                                + " توافقية أضعف أمنيًا."));
            }
            // exported components + cleartext
            int exported = 0;
            List<String> exportedNames = new ArrayList<String>();
            String currentComponent = "";
            boolean cleartext = false;
            boolean networkConfig = false;
            for (AxmlEditor.Attr a : attrs) {
                if (isComponent(a.element) && "name".equals(a.name)) {
                    currentComponent = a.value;
                }
                if (isComponent(a.element) && "exported".equals(a.name)
                        && "true".equals(a.value)) {
                    exported++;
                    if (currentComponent.length() > 0) {
                        exportedNames.add(a.element + " " + currentComponent);
                    }
                }
                if ("usesCleartextTraffic".equals(a.name)
                        && "true".equals(a.value)) {
                    cleartext = true;
                }
                if ("networkSecurityConfig".equals(a.name)) {
                    networkConfig = true;
                }
            }
            if (exported > 0) {
                out.add(new Finding(SEV_MED,
                        "مكونات مُصدّرة للخارج (" + exported + ")",
                        join(exportedNames) + " — أي تطبيق آخر يقدر"
                                + " يستدعيها؛ تأكد من التحقق من المدخلات"
                                + " والصلاحيات داخلها."));
            } else {
                out.add(new Finding(SEV_INFO, "المكونات المُصدّرة",
                        "لا مكونات exported=true صراحة في المانيفست."));
            }
            if (cleartext) {
                out.add(new Finding(SEV_HIGH, "حركة شبكة غير مشفرة",
                        "usesCleartextTraffic=true يسمح بـ HTTP الصريح"
                                + " — فعّل HTTPS وعطّل النص الصريح."));
            } else if (networkConfig) {
                out.add(new Finding(SEV_INFO, "إعداد أمان شبكة",
                        "يوجد networkSecurityConfig — راجع قواعده"
                                + " في res/xml."));
            }
        }
        // entries: native libs, dex, largest, resources estimate
        if (entries != null && !entries.isEmpty()) {
            Set<String> abis = new LinkedHashSet<String>();
            int soCount = 0;
            long dexSize = 0;
            int dexCount = 0;
            long total = 0;
            int resCount = 0;
            List<EntrySize> sorted = new ArrayList<EntrySize>(entries);
            for (EntrySize e : entries) {
                total += e.size;
                if (e.name.startsWith("lib/") && e.name.endsWith(".so")) {
                    soCount++;
                    String[] parts = e.name.split("/");
                    if (parts.length > 1) abis.add(parts[1]);
                }
                if (e.name.matches("classes[0-9]*\\.dex")) {
                    dexCount++;
                    dexSize += e.size;
                }
                if (e.name.startsWith("res/")) resCount++;
            }
            Collections.sort(sorted, new Comparator<EntrySize>() {
                public int compare(EntrySize a, EntrySize b) {
                    return a.size < b.size ? 1 : a.size > b.size ? -1 : 0;
                }
            });
            StringBuilder largest = new StringBuilder();
            for (int i = 0; i < Math.min(5, sorted.size()); i++) {
                if (i > 0) largest.append("\n");
                largest.append(sorted.get(i).name).append(" — ")
                        .append(human(sorted.get(i).size));
            }
            out.add(new Finding(SEV_INFO, "أكبر الملفات داخل APK",
                    largest.toString() + "\nالمجموع غير المضغوط: "
                            + human(total) + " في " + entries.size()
                            + " ملفًا."));
            out.add(new Finding(SEV_INFO, "الكود (DEX)",
                    dexCount + " ملف DEX بحجم " + human(dexSize)
                            + (classCount >= 0
                                    ? " و" + classCount + " كلاسًا معرّفًا"
                                    : "")
                            + (dexCount > 1
                                    ? " — Multidex مفعّل." : ".")));
            if (soCount > 0) {
                out.add(new Finding(
                        abis.contains("arm64-v8a") ? SEV_INFO : SEV_MED,
                        "مكتبات أصلية (" + soCount + ")",
                        "المعماريات: " + join(new ArrayList<String>(abis))
                                + (abis.contains("arm64-v8a")
                                        ? " — تدعم 64-بت."
                                        : " — لا arm64-v8a! أجهزة ومتاجر"
                                                + " حديثة تطلبها.")));
            } else {
                out.add(new Finding(SEV_INFO, "مكتبات أصلية",
                        "لا ملفات .so — تطبيق Java/Kotlin خالص."));
            }
            out.add(new Finding(SEV_INFO, "الموارد",
                    resCount + " ملفًا تحت res/. تقدير الموارد غير"
                            + " المستخدمة يحتاج تحليل مراجع كاملًا"
                            + " (غير محسوب هنا بدقة) — راجع الصور"
                            + " الكبيرة في «الملفات» ← صور."));
        }
        if (certSummary != null && certSummary.trim().length() > 0) {
            out.add(new Finding(SEV_INFO, "التوقيع", certSummary.trim()));
        }
        Collections.sort(out, new Comparator<Finding>() {
            public int compare(Finding a, Finding b) {
                return a.severity - b.severity;
            }
        });
        return out;
    }

    public static String reportArabic(String appName, List<Finding> findings) {
        StringBuilder sb = new StringBuilder();
        sb.append("فحص شامل أوفلاين — ").append(appName).append("\n");
        int[] counts = new int[4];
        for (Finding f : findings) counts[f.severity]++;
        sb.append("عالية: ").append(counts[0])
                .append(" • متوسطة: ").append(counts[1])
                .append(" • منخفضة: ").append(counts[2])
                .append(" • معلومة: ").append(counts[3]).append("\n");
        for (Finding f : findings) {
            sb.append("\n[").append(SEV_NAMES[f.severity]).append("] ")
                    .append(f.title).append("\n").append(f.detail)
                    .append("\n");
        }
        sb.append("\nأُنتج محليًا بدون شبكة — فحص إرشادي لا يغني عن"
                + " اختبار الجهاز ومراجعة الكود.");
        return sb.toString();
    }

    private static boolean isComponent(String element) {
        return "activity".equals(element) || "activity-alias".equals(element)
                || "service".equals(element) || "receiver".equals(element)
                || "provider".equals(element);
    }

    private static String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("، ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    static String human(long bytes) {
        if (bytes < 1024) return bytes + " بايت";
        if (bytes < 1024 * 1024) return (bytes / 1024) + "KB";
        return String.format(java.util.Locale.US, "%.1fMB",
                bytes / 1048576.0);
    }
}
