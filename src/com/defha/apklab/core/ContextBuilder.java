package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;

/** Pure helpers: project ids, condensed context, related DEX strings. */
public final class ContextBuilder {
    private ContextBuilder() {}

    /** Stable project id from package + versionCode + apk hash prefix. */
    public static String projectId(String packageName, long versionCode, String sha256) {
        String pkg = packageName == null ? "unknown" : packageName.replaceAll("[^A-Za-z0-9._-]", "_");
        String hash = sha256 == null ? "" : sha256.toLowerCase();
        if (hash.length() > 12) hash = hash.substring(0, 12);
        return pkg + "_v" + versionCode + "_" + hash;
    }

    /**
     * Condensed report for AI context: keeps identity lines, counts and the
     * first permissions/components, capped at maxChars.
     */
    public static String condensedReport(String report, int maxChars) {
        if (report == null) return "";
        String[] lines = report.split("\n");
        StringBuilder sb = new StringBuilder();
        int componentLines = 0;
        for (String line : lines) {
            String t = line.trim();
            boolean keep = t.startsWith("الملف:") || t.startsWith("الحجم:")
                    || t.startsWith("اسم التطبيق:") || t.startsWith("الحزمة:")
                    || t.startsWith("الإصدار:") || t.startsWith("minSdk")
                    || t.startsWith("الصلاحيات") || t.startsWith("الأنشطة")
                    || t.startsWith("الخدمات") || t.startsWith("المستقبِلات")
                    || t.startsWith("المزوّدون") || t.startsWith("التوقيع:")
                    || t.startsWith("الملفات داخل") || t.startsWith("ملفات DEX")
                    || t.startsWith("مكتبات") || t.startsWith("assets:");
            if (!keep && t.startsWith("android.permission.") && componentLines < 25) {
                keep = true;
                componentLines++;
            }
            if (keep) {
                if (sb.length() + line.length() + 1 > maxChars) break;
                sb.append(line).append('\n');
            }
        }
        if (sb.length() == 0) {
            return report.length() > maxChars ? report.substring(0, maxChars) : report;
        }
        return sb.toString().trim();
    }

    /** System prompt for a project chat (or general ideas chat when project null). */
    public static String buildSystemPrompt(String projectName, String packageName,
                                           String condensed, List<String> chipContents) {
        StringBuilder sb = new StringBuilder();
        sb.append("أنت مساعد هندسة وبرمجة أندرويد داخل تطبيق «مختبر APK». ");
        sb.append("أجب بالعربية الواضحة، وكن عمليًا ومختصرًا، واستخدم كتل كود عند الحاجة. ");
        sb.append("المستخدم يعمل على تطبيقاته أو ما هو مصرح له به.\n");
        if (projectName != null && projectName.length() > 0) {
            sb.append("\nالمشروع الحالي: ").append(projectName);
            if (packageName != null && packageName.length() > 0) {
                sb.append(" (").append(packageName).append(')');
            }
            sb.append('\n');
        }
        if (condensed != null && condensed.trim().length() > 0) {
            sb.append("\nملخص تقرير فحص التطبيق:\n").append(condensed.trim()).append('\n');
        }
        if (chipContents != null) {
            for (String chip : chipContents) {
                if (chip != null && chip.trim().length() > 0) {
                    sb.append("\nمرفق اختاره المستخدم:\n").append(chip.trim()).append('\n');
                }
            }
        }
        return sb.toString();
    }

    /** DEX strings related to a class: contain its simple name or package tail. */
    public static List<String> relatedStrings(String className, List<String> strings, int cap) {
        List<String> out = new ArrayList<String>();
        if (className == null || strings == null) return out;
        String simple = className;
        int dot = className.lastIndexOf('.');
        if (dot >= 0 && dot + 1 < className.length()) simple = className.substring(dot + 1);
        String dollar = simple;
        int d = simple.indexOf('$');
        if (d > 0) dollar = simple.substring(0, d);
        for (String s : strings) {
            if (s == null || s.length() < 2) continue;
            if (s.contains(className) || (dollar.length() >= 3 && s.contains(dollar))) {
                if (!out.contains(s)) out.add(s);
                if (out.size() >= cap) break;
            }
        }
        return out;
    }

    /** Auto title for a conversation from its first user message. */
    public static String conversationTitle(String firstMessage) {
        if (firstMessage == null) return "محادثة جديدة";
        String t = firstMessage.trim().replaceAll("\\s+", " ");
        if (t.length() == 0) return "محادثة جديدة";
        return t.length() > 40 ? t.substring(0, 40) + "…" : t;
    }

    /** Last N messages for history, oldest first. */
    public static List<GeminiClient.Msg> lastHistory(List<GeminiClient.Msg> all, int n) {
        if (all == null || all.size() <= n) {
            return all == null ? new ArrayList<GeminiClient.Msg>()
                    : new ArrayList<GeminiClient.Msg>(all);
        }
        return new ArrayList<GeminiClient.Msg>(all.subList(all.size() - n, all.size()));
    }
}
