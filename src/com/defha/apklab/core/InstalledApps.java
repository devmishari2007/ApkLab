package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Pure logic for the installed-apps section (v1.8): filtering,
 * sorting, split-bundle naming and the package-visibility note.
 * Android PackageManager access lives in the Activity; this holder
 * keeps the decisions unit-testable on the JVM.
 */
public final class InstalledApps {
    public static final int FILTER_ALL = 0;
    public static final int FILTER_USER = 1;
    public static final int FILTER_SYSTEM = 2;
    public static final int FILTER_RECENT = 3;

    public static final int SORT_NAME = 0;
    public static final int SORT_SIZE = 1;
    public static final int SORT_DATE = 2;

    public static final String[] FILTER_NAMES = {
            "الكل", "مستخدم", "نظام", "محدثة مؤخرًا"};
    public static final String[] SORT_NAMES = {
            "الاسم", "الحجم", "التاريخ"};

    /** "Recently updated" window: 30 days. */
    public static final long RECENT_WINDOW_MS = 30L * 24 * 3600 * 1000;

    public static final class AppInfo {
        public String label = "";
        public String pkg = "";
        public String versionName = "";
        public long versionCode;
        public long sizeBytes;
        public long firstInstall;
        public long lastUpdate;
        public boolean system;
        public String sourceDir = "";
        public List<String> splitDirs = new ArrayList<String>();

        public int splitCount() {
            return splitDirs == null ? 0 : splitDirs.size();
        }

        public boolean isSplit() {
            return splitCount() > 0;
        }
    }

    private InstalledApps() {}

    public static List<AppInfo> filterSort(List<AppInfo> apps, String query,
                                           int filter, int sort, long now) {
        List<AppInfo> out = new ArrayList<AppInfo>();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        for (AppInfo a : apps) {
            if (filter == FILTER_USER && a.system) continue;
            if (filter == FILTER_SYSTEM && !a.system) continue;
            if (filter == FILTER_RECENT
                    && now - a.lastUpdate > RECENT_WINDOW_MS) continue;
            if (q.length() > 0
                    && !a.label.toLowerCase(Locale.US).contains(q)
                    && !a.pkg.toLowerCase(Locale.US).contains(q)) continue;
            out.add(a);
        }
        Collections.sort(out, new Comparator<AppInfo>() {
            public int compare(AppInfo x, AppInfo y) {
                if (sort == SORT_SIZE) {
                    int c = Long.compare(y.sizeBytes, x.sizeBytes);
                    if (c != 0) return c;
                } else if (sort == SORT_DATE) {
                    int c = Long.compare(y.lastUpdate, x.lastUpdate);
                    if (c != 0) return c;
                }
                int c = x.label.compareToIgnoreCase(y.label);
                if (c != 0) return c;
                return x.pkg.compareToIgnoreCase(y.pkg);
            }
        });
        return out;
    }

    public static long totalSize(List<AppInfo> apps) {
        long total = 0;
        for (AppInfo a : apps) total += Math.max(0, a.sizeBytes);
        return total;
    }

    /** Safe file name for an extracted APK / split bundle. */
    public static String bundleName(AppInfo a) {
        String base = sanitize(a.pkg) + "-" + sanitize(
                a.versionName.length() > 0 ? a.versionName
                        : String.valueOf(a.versionCode));
        return base + (a.isSplit() ? ".apks.zip" : ".apk");
    }

    /** Entry name inside a split bundle zip. */
    public static String splitEntryName(String splitPath, int index) {
        String name = splitPath == null ? "" : splitPath;
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        if (name.length() == 0) name = "split" + index + ".apk";
        if (!name.toLowerCase(Locale.US).endsWith(".apk")) name += ".apk";
        return sanitize(name);
    }

    public static String sanitize(String s) {
        if (s == null) return "app";
        String out = s.replaceAll("[^A-Za-z0-9._-]", "_");
        while (out.startsWith(".")) out = out.substring(1);
        return out.length() == 0 ? "app" : out;
    }

    /**
     * Honest visibility note: with only a MAIN/LAUNCHER <queries>
     * declaration (no QUERY_ALL_PACKAGES), Android 11+ shows
     * launcher-visible apps; older Android shows everything.
     */
    public static String visibilityNote(int sdkInt, int shownCount) {
        if (sdkInt >= 30) {
            return "يعرض التطبيقات الظاهرة في المشغّل (" + shownCount
                    + ") — أندرويد 11+ يقيّد رؤية الحزم، ولا نطلب صلاحية"
                    + " رؤية كل الحزم. لتطبيق لا يظهر هنا استخدم"
                    + " «اختر APK يدويًا».";
        }
        return "كل التطبيقات المثبتة (" + shownCount + ").";
    }

    public static String badge(AppInfo a) {
        StringBuilder sb = new StringBuilder();
        sb.append(a.system ? "نظام" : "مستخدم");
        if (a.isSplit()) {
            sb.append(" • مقسّم ").append(a.splitCount() + 1).append(" ملفات");
        }
        return sb.toString();
    }
}
