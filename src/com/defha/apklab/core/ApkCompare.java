package com.defha.apklab.core;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compares two APK files and returns an Arabic text summary: sizes,
 * zip entry counts, added/removed/changed entries, DEX/class counts
 * with added/removed class samples, and manifest permissions diff
 * (best effort via {@link AxmlParser}). Entry lists are capped at 100,
 * class samples at 50. Plain Java, no Android APIs.
 *
 * <p>An entry counts as changed when its uncompressed size differs, or
 * (same size) its CRC differs. DEX or manifest parsing failures degrade
 * to a note in the summary instead of failing the whole comparison;
 * unreadable zip structure still throws.
 */
public final class ApkCompare {
    private ApkCompare() {}

    private static final int MAX_ENTRIES_LISTED = 100;
    private static final int MAX_CLASSES_LISTED = 50;

    public static String compare(File a, File b) throws Exception {
        if (a == null || !a.isFile()) {
            throw new IOException("الملف الأول غير موجود: "
                    + (a == null ? "null" : a.getPath()));
        }
        if (b == null || !b.isFile()) {
            throw new IOException("الملف الثاني غير موجود: "
                    + (b == null ? "null" : b.getPath()));
        }
        Map<String, ZipTools.EntryInfo> entriesA = entryMap(ZipTools.list(a));
        Map<String, ZipTools.EntryInfo> entriesB = entryMap(ZipTools.list(b));

        StringBuilder sb = new StringBuilder();
        sb.append("مقارنة APK\n");
        sb.append("الأول:  ").append(a.getName())
                .append(" — ").append(formatSize(a.length())).append('\n');
        sb.append("الثاني: ").append(b.getName())
                .append(" — ").append(formatSize(b.length())).append('\n');
        long diff = b.length() - a.length();
        sb.append("فرق الحجم: ").append(diff >= 0 ? "+" : "-")
                .append(formatSize(Math.abs(diff)));
        if (a.length() > 0) {
            sb.append(String.format(Locale.US, " (%+.1f%%)",
                    diff * 100.0 / a.length()));
        }
        sb.append('\n');

        ManifestInfo manA = readManifest(a);
        ManifestInfo manB = readManifest(b);
        if (manA.packageName != null || manB.packageName != null) {
            sb.append("الحزمة: ").append(orDash(manA.packageName))
                    .append(" ← ").append(orDash(manB.packageName)).append('\n');
        }
        if (manA.version != null || manB.version != null) {
            sb.append("الإصدار: ").append(orDash(manA.version))
                    .append(" ← ").append(orDash(manB.version)).append('\n');
        }

        sb.append("\nعدد الملفات داخل APK: ")
                .append(entriesA.size()).append(" ← ").append(entriesB.size())
                .append('\n');

        List<String> added = new ArrayList<String>();
        List<String> removed = new ArrayList<String>();
        List<String> changed = new ArrayList<String>();
        int unchanged = 0;
        for (Map.Entry<String, ZipTools.EntryInfo> e : entriesB.entrySet()) {
            ZipTools.EntryInfo old = entriesA.get(e.getKey());
            if (old == null) {
                added.add(e.getKey());
            } else if (old.size != e.getValue().size
                    || (old.crc != -1 && e.getValue().crc != -1
                            && old.crc != e.getValue().crc)) {
                changed.add(e.getKey());
            } else {
                unchanged++;
            }
        }
        for (String name : entriesA.keySet()) {
            if (!entriesB.containsKey(name)) removed.add(name);
        }
        Collections.sort(added);
        Collections.sort(removed);
        Collections.sort(changed);

        appendEntrySection(sb, "ملفات مضافة", added, entriesB, null);
        appendEntrySection(sb, "ملفات محذوفة", removed, entriesA, null);
        appendEntrySection(sb, "ملفات متغيّرة", changed, entriesB, entriesA);
        sb.append("ملفات بدون تغيير: ").append(unchanged).append('\n');

        appendDexSection(sb, a, b);
        appendPermissionSection(sb, manA, manB);
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // sections
    // ------------------------------------------------------------------

    private static void appendEntrySection(StringBuilder sb, String title,
                                           List<String> names,
                                           Map<String, ZipTools.EntryInfo> primary,
                                           Map<String, ZipTools.EntryInfo> other) {
        sb.append('\n').append(title).append(" (").append(names.size()).append("):\n");
        if (names.isEmpty()) {
            sb.append("  لا شيء\n");
            return;
        }
        int shown = Math.min(names.size(), MAX_ENTRIES_LISTED);
        for (int i = 0; i < shown; i++) {
            String name = names.get(i);
            ZipTools.EntryInfo info = primary.get(name);
            sb.append("  ").append(name).append(" (")
                    .append(formatSize(Math.max(0, info.size)));
            if (other != null) {
                ZipTools.EntryInfo old = other.get(name);
                if (old != null && old.size != info.size) {
                    sb.append("، كان ").append(formatSize(Math.max(0, old.size)));
                } else if (old != null) {
                    sb.append("، نفس الحجم لكن المحتوى مختلف");
                }
            }
            sb.append(")\n");
        }
        if (names.size() > shown) {
            sb.append("  … و").append(names.size() - shown).append(" ملف آخر\n");
        }
    }

    private static void appendDexSection(StringBuilder sb, File a, File b) {
        sb.append("\nالكود (DEX):\n");
        DexParser.Result dexA = null;
        DexParser.Result dexB = null;
        try {
            dexA = DexParser.parseApk(a);
        } catch (Exception ex) {
            sb.append("  تعذّرت قراءة DEX في الملف الأول\n");
        }
        try {
            dexB = DexParser.parseApk(b);
        } catch (Exception ex) {
            sb.append("  تعذّرت قراءة DEX في الملف الثاني\n");
        }
        if (dexA == null || dexB == null) return;
        sb.append("  عدد ملفات DEX: ").append(dexA.dexCount)
                .append(" ← ").append(dexB.dexCount).append('\n');
        sb.append("  عدد الكلاسات: ").append(dexA.classes.size())
                .append(" ← ").append(dexB.classes.size()).append('\n');
        Set<String> setA = new LinkedHashSet<String>(dexA.classes);
        Set<String> setB = new LinkedHashSet<String>(dexB.classes);
        List<String> added = new ArrayList<String>();
        List<String> removed = new ArrayList<String>();
        for (String c : setB) if (!setA.contains(c)) added.add(c);
        for (String c : setA) if (!setB.contains(c)) removed.add(c);
        Collections.sort(added);
        Collections.sort(removed);
        appendClassSample(sb, "كلاسات مضافة", added);
        appendClassSample(sb, "كلاسات محذوفة", removed);
    }

    private static void appendClassSample(StringBuilder sb, String title,
                                          List<String> classes) {
        sb.append("  ").append(title).append(" (").append(classes.size()).append(")");
        if (classes.isEmpty()) {
            sb.append(": لا شيء\n");
            return;
        }
        sb.append(":\n");
        int shown = Math.min(classes.size(), MAX_CLASSES_LISTED);
        for (int i = 0; i < shown; i++) {
            sb.append("    ").append(classes.get(i)).append('\n');
        }
        if (classes.size() > shown) {
            sb.append("    … و").append(classes.size() - shown).append(" كلاس آخر\n");
        }
    }

    private static void appendPermissionSection(StringBuilder sb,
                                                ManifestInfo manA,
                                                ManifestInfo manB) {
        sb.append("\nالأذونات (uses-permission):\n");
        if (!manA.readable || !manB.readable) {
            sb.append("  تعذّرت قراءة AndroidManifest.xml في ")
                    .append(!manA.readable && !manB.readable ? "الملفين"
                            : !manA.readable ? "الملف الأول" : "الملف الثاني")
                    .append("، فلا مقارنة أذونات\n");
            return;
        }
        sb.append("  العدد: ").append(manA.permissions.size())
                .append(" ← ").append(manB.permissions.size()).append('\n');
        List<String> added = new ArrayList<String>();
        List<String> removed = new ArrayList<String>();
        for (String perm : manB.permissions) {
            if (!manA.permissions.contains(perm)) added.add(perm);
        }
        for (String perm : manA.permissions) {
            if (!manB.permissions.contains(perm)) removed.add(perm);
        }
        Collections.sort(added);
        Collections.sort(removed);
        appendPermissionList(sb, "أذونات مضافة", added);
        appendPermissionList(sb, "أذونات محذوفة", removed);
    }

    private static void appendPermissionList(StringBuilder sb, String title,
                                             List<String> perms) {
        sb.append("  ").append(title).append(" (").append(perms.size()).append(")");
        if (perms.isEmpty()) {
            sb.append(": لا شيء\n");
            return;
        }
        sb.append(":\n");
        int shown = Math.min(perms.size(), MAX_ENTRIES_LISTED);
        for (int i = 0; i < shown; i++) {
            sb.append("    ").append(perms.get(i)).append('\n');
        }
        if (perms.size() > shown) {
            sb.append("    … و").append(perms.size() - shown).append(" إذن آخر\n");
        }
    }

    // ------------------------------------------------------------------
    // manifest (best effort)
    // ------------------------------------------------------------------

    private static final class ManifestInfo {
        boolean readable;
        String packageName;
        String version;
        final Set<String> permissions = new LinkedHashSet<String>();
    }

    private static final Pattern PERMISSION_PATTERN = Pattern.compile(
            "<uses-permission(?:-sdk-\\d+)?\\b[^>]*?android:name=\"([^\"]+)\"");
    private static final Pattern PACKAGE_PATTERN = Pattern.compile(
            "\\bpackage=\"([^\"]+)\"");
    private static final Pattern VERSION_NAME_PATTERN = Pattern.compile(
            "android:versionName=\"([^\"]+)\"");
    private static final Pattern VERSION_CODE_PATTERN = Pattern.compile(
            "android:versionCode=\"([^\"]+)\"");

    private static ManifestInfo readManifest(File apk) {
        ManifestInfo info = new ManifestInfo();
        try {
            byte[] manifest = ZipTools.readEntry(apk, "AndroidManifest.xml");
            String xml = AxmlParser.decode(manifest);
            info.readable = true;
            Matcher m = PERMISSION_PATTERN.matcher(xml);
            while (m.find()) info.permissions.add(m.group(1));
            m = PACKAGE_PATTERN.matcher(xml);
            if (m.find()) info.packageName = m.group(1);
            String versionName = null;
            String versionCode = null;
            m = VERSION_NAME_PATTERN.matcher(xml);
            if (m.find()) versionName = m.group(1);
            m = VERSION_CODE_PATTERN.matcher(xml);
            if (m.find()) versionCode = m.group(1);
            if (versionName != null && versionCode != null) {
                info.version = versionName + " (" + versionCode + ")";
            } else if (versionName != null) {
                info.version = versionName;
            } else if (versionCode != null) {
                info.version = "(" + versionCode + ")";
            }
        } catch (Exception ex) {
            info.readable = false;
        }
        return info;
    }

    // ------------------------------------------------------------------

    private static Map<String, ZipTools.EntryInfo> entryMap(
            List<ZipTools.EntryInfo> entries) {
        Map<String, ZipTools.EntryInfo> map =
                new LinkedHashMap<String, ZipTools.EntryInfo>();
        for (ZipTools.EntryInfo e : entries) {
            if (e.name == null || e.name.endsWith("/")) continue;
            map.put(e.name, e); // duplicate names: last one wins
        }
        return map;
    }

    private static String orDash(String s) {
        return s == null ? "؟" : s;
    }

    static String formatSize(long bytes) {
        String exact = String.format(Locale.US, "%,d بايت", bytes);
        if (bytes < 1024) return exact;
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return exact + String.format(Locale.US, " (%.1f KB)", kb);
        }
        return exact + String.format(Locale.US, " (%.2f MB)", kb / 1024.0);
    }
}
