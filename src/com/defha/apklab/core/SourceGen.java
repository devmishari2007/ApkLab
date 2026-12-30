package com.defha.apklab.core;

import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

/**
 * Generates a starter Android project that closely recreates the structure
 * and style of an inspected app. This is not recovered original source:
 * page structure, labels, strings, colors and approximated layouts are
 * carried over, while program logic is left as TODO stubs.
 *
 * <p>Pure Java 8, no Android APIs and no dependencies beyond the JDK.
 * The generated project uses plain {@code android.app.Activity} (no
 * AppCompat / AndroidX), so it builds without extra dependencies.</p>
 */
public final class SourceGen {

    private SourceGen() {
    }

    /** One screen/page of the recreated app. */
    public static final class PageInput {
        public String title = "";
        public String className = "";   // fqcn, may be ""
        public String layoutName = "";  // e.g. activity_main, may be ""
        public String layoutXml = "";   // approximated layout XML text, may be ""
        public boolean launcher = false;
    }

    /** Everything needed to generate the starter project. */
    public static final class Input {
        public String packageName = "com.example.app";
        public String appLabel = "تطبيقي";
        public int minSdk = 26;
        public int targetSdk = 34;
        public List<String> permissions = new ArrayList<String>();
        public List<PageInput> pages = new ArrayList<PageInput>();
        public Map<String, String> strings = new LinkedHashMap<String, String>(); // name -> value
        public Map<String, String> colors = new LinkedHashMap<String, String>();  // name -> #AARRGGBB
        public Map<String, byte[]> images = new LinkedHashMap<String, byte[]>();  // res/... entry -> bytes
        public String themeColor = ""; // #AARRGGBB or ""
    }

    // ------------------------------------------------------------------ API

    /**
     * Generates the project as an ordered map of path -> bytes.
     * Output is deterministic for the same input (map/list order preserved).
     */
    public static LinkedHashMap<String, byte[]> generate(Input in) throws Exception {
        if (in == null) {
            in = new Input();
        }
        String pkg = sanitizePackage(in.packageName);
        String label = singleLine(in.appLabel);
        if (label.length() == 0) {
            label = "تطبيقي";
        }
        int minSdk = in.minSdk > 0 ? in.minSdk : 26;
        int targetSdk = in.targetSdk > 0 ? in.targetSdk : 34;
        if (targetSdk < minSdk) {
            targetSdk = minSdk;
        }
        String themeColor = validColor(in.themeColor);
        List<String> permissions = cleanPermissions(in.permissions);
        List<ResolvedPage> pages = resolvePages(in.pages, label);
        LinkedHashMap<String, String> stringEntries = cleanStrings(in.strings, label);
        LinkedHashMap<String, String> colorEntries = cleanColors(in.colors, themeColor);

        LinkedHashMap<String, byte[]> out = new LinkedHashMap<String, byte[]>();
        putText(out, "settings.gradle", settingsGradle(label));
        putText(out, "build.gradle", rootBuildGradle());
        putText(out, "app/build.gradle", appBuildGradle(pkg, minSdk, targetSdk));
        putText(out, "gradle.properties", gradleProperties());
        putText(out, "app/src/main/AndroidManifest.xml",
                manifestXml(permissions, pages));

        String javaDir = "app/src/main/java/" + pkg.replace('.', '/') + "/";
        for (ResolvedPage p : pages) {
            putText(out, javaDir + p.className + ".java", activityJava(pkg, p));
        }
        Set<String> writtenLayouts = new HashSet<String>();
        for (ResolvedPage p : pages) {
            if (p.hasLayout && writtenLayouts.add(p.layoutName)) {
                putText(out, "app/src/main/res/layout/" + p.layoutName + ".xml",
                        p.layoutContent);
            }
        }
        putText(out, "app/src/main/res/values/strings.xml", stringsXml(stringEntries));
        putText(out, "app/src/main/res/values/colors.xml", colorsXml(colorEntries));
        putText(out, "app/src/main/res/values/themes.xml",
                themesXml(themeColor, colorEntries.containsKey("colorPrimary")));

        addImages(out, in.images);
        putText(out, "README.md", readme(label, pkg, minSdk, targetSdk,
                permissions, pages, out));
        return out;
    }

    /** Zips {@link #generate(Input)} with fixed entry timestamps. */
    public static byte[] zip(Input in) throws Exception {
        LinkedHashMap<String, byte[]> files = generate(in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);
        try {
            for (Map.Entry<String, byte[]> e : files.entrySet()) {
                ZipEntry entry = new ZipEntry(e.getKey());
                // Fixed timestamp (1980-01-01 UTC) for deterministic output.
                entry.setTime(315532800000L);
                entry.setMethod(ZipEntry.DEFLATED);
                zos.putNextEntry(entry);
                zos.write(e.getValue());
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }
        return bos.toByteArray();
    }

    /**
     * Returns a valid resource / Java identifier for {@code s}, preserving
     * case (values-resource names such as {@code colorPrimary} keep their
     * camelCase). Falls back to {@code "item"} when nothing usable remains.
     */
    public static String sanitizeId(String s) {
        if (s == null) {
            return "item";
        }
        String t = s.trim();
        StringBuilder sb = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '_') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        String r = trimUnderscores(sb.toString());
        if (r.length() == 0) {
            return "item";
        }
        if (r.charAt(0) >= '0' && r.charAt(0) <= '9') {
            r = "item_" + r;
        }
        if (JAVA_KEYWORDS.contains(r)) {
            r = r + "_";
        }
        return r;
    }

    /** Escapes text for XML content/attributes, dropping invalid XML chars. */
    public static String escapeXml(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&apos;");
                    break;
                default:
                    if (isValidXmlChar(s, i)) {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------- resolved

    private static final class ResolvedPage {
        String title = "";        // may be ""
        String className = "";
        String layoutName = "";   // sanitized, "" when no layout
        String layoutContent = "";
        boolean hasLayout = false;
        boolean launcher = false;
    }

    private static List<ResolvedPage> resolvePages(List<PageInput> inputs, String label) {
        List<PageInput> src = new ArrayList<PageInput>();
        if (inputs != null) {
            for (PageInput p : inputs) {
                if (p != null) {
                    src.add(p);
                }
            }
        }
        if (src.isEmpty()) {
            PageInput main = new PageInput();
            main.title = label;
            main.className = "MainActivity";
            main.layoutName = "activity_main";
            main.launcher = true;
            src.add(main);
        }

        int launcherIdx = -1;
        for (int i = 0; i < src.size(); i++) {
            if (src.get(i).launcher) {
                launcherIdx = i;
                break;
            }
        }
        if (launcherIdx < 0) {
            launcherIdx = 0;
        }

        List<ResolvedPage> pages = new ArrayList<ResolvedPage>();
        Set<String> usedClasses = new HashSet<String>();
        Map<String, String> layoutByName = new HashMap<String, String>();

        for (int i = 0; i < src.size(); i++) {
            PageInput p = src.get(i);
            ResolvedPage r = new ResolvedPage();
            r.title = singleLine(p.title);
            r.launcher = (i == launcherIdx);
            r.className = dedupe(deriveClassName(p, i), usedClasses);

            String providedLayout = prepareProvidedLayout(p.layoutXml);
            boolean wantsLayout = providedLayout != null
                    || (p.layoutName != null && p.layoutName.trim().length() > 0);
            if (wantsLayout) {
                String base = layoutBaseName(p, r.className);
                String content = providedLayout != null
                        ? providedLayout
                        : simpleLayout(r.title.length() > 0 ? r.title : r.className);
                String name = base;
                int n = 2;
                while (layoutByName.containsKey(name)
                        && !layoutByName.get(name).equals(content)) {
                    name = base + "_" + n;
                    n++;
                }
                layoutByName.put(name, content);
                r.hasLayout = true;
                r.layoutName = name;
                r.layoutContent = content;
            }
            pages.add(r);
        }
        return pages;
    }

    private static String deriveClassName(PageInput p, int index) {
        String cn = p.className == null ? "" : p.className.trim();
        if (cn.length() > 0) {
            int dot = cn.lastIndexOf('.');
            String simple = dot >= 0 ? cn.substring(dot + 1) : cn;
            int slash = simple.lastIndexOf('/');
            if (slash >= 0) {
                simple = simple.substring(slash + 1);
            }
            int dollar = simple.lastIndexOf('$');
            if (dollar >= 0 && dollar + 1 < simple.length()) {
                simple = simple.substring(dollar + 1);
            }
            String cleaned = sanitizeClassName(simple);
            if (cleaned.length() > 0) {
                return cleaned;
            }
        }
        String layout = p.layoutName == null ? "" : p.layoutName.trim();
        if (layout.length() > 0) {
            String fromLayout = classNameFromLayout(layout);
            if (fromLayout.length() > 0) {
                return fromLayout;
            }
        }
        String fromTitle = pascalCase(p.title);
        if (fromTitle.length() > 0) {
            return fromTitle.endsWith("Activity")
                    ? fromTitle : fromTitle + "Activity";
        }
        return "Page" + (index + 1) + "Activity";
    }

    /** Sanitizes a simple class name, preserving case, upper-casing first. */
    private static String sanitizeClassName(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '_') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        String r = trimUnderscores(sb.toString());
        if (r.length() == 0) {
            return "";
        }
        if (r.charAt(0) >= '0' && r.charAt(0) <= '9') {
            r = "Page" + r;
        }
        r = Character.toUpperCase(r.charAt(0)) + r.substring(1);
        if (JAVA_KEYWORDS.contains(r.toLowerCase(Locale.ROOT))) {
            r = r + "Activity";
        }
        return r;
    }

    private static String classNameFromLayout(String layoutName) {
        String base = layoutName.trim();
        if (base.toLowerCase(Locale.ROOT).endsWith(".xml")) {
            base = base.substring(0, base.length() - 4);
        }
        String[] prefixes = {"activity_", "fragment_", "layout_", "screen_", "page_"};
        String lower = base.toLowerCase(Locale.ROOT);
        for (String prefix : prefixes) {
            if (lower.startsWith(prefix) && base.length() > prefix.length()) {
                base = base.substring(prefix.length());
                break;
            }
        }
        String pascal = pascalCase(base);
        if (pascal.length() == 0) {
            return "";
        }
        return pascal.endsWith("Activity") ? pascal : pascal + "Activity";
    }

    /** "settings screen" / "settings_screen" -> "SettingsScreen". */
    private static String pascalCase(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean wordStart = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')) {
                if (sb.length() == 0 && c >= '0' && c <= '9') {
                    continue;
                }
                sb.append(wordStart ? Character.toUpperCase(c) : c);
                wordStart = false;
            } else {
                wordStart = true;
            }
        }
        return sb.toString();
    }

    private static String layoutBaseName(PageInput p, String className) {
        String raw = p.layoutName == null ? "" : p.layoutName.trim();
        if (raw.toLowerCase(Locale.ROOT).endsWith(".xml")) {
            raw = raw.substring(0, raw.length() - 4);
        }
        int slash = Math.max(raw.lastIndexOf('/'), raw.lastIndexOf('\\'));
        if (slash >= 0) {
            raw = raw.substring(slash + 1);
        }
        if (raw.length() > 0) {
            return sanitizeId(raw).toLowerCase(Locale.ROOT);
        }
        // Derive activity_<snake_case> from the class name.
        String base = className;
        if (base.endsWith("Activity") && base.length() > "Activity".length()) {
            base = base.substring(0, base.length() - "Activity".length());
        } else if (base.endsWith("Fragment") && base.length() > "Fragment".length()) {
            base = base.substring(0, base.length() - "Fragment".length());
        }
        StringBuilder sb = new StringBuilder("activity_");
        for (int i = 0; i < base.length(); i++) {
            char c = base.charAt(i);
            if (c >= 'A' && c <= 'Z') {
                if (i > 0) {
                    sb.append('_');
                }
                sb.append(Character.toLowerCase(c));
            } else if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        String r = trimUnderscores(sb.toString());
        return r.length() > 0 ? r : "activity_main";
    }

    // --------------------------------------------------------------- inputs

    private static String sanitizePackage(String pkg) {
        if (pkg == null || pkg.trim().length() == 0) {
            return "com.example.app";
        }
        String[] parts = pkg.trim().split("\\.", -1);
        List<String> segs = new ArrayList<String>();
        for (String part : parts) {
            String seg = sanitizeId(part);
            // sanitizeId falls back to "item" for empty segments; a package
            // segment that was truly empty (e.g. "com..app") is dropped.
            if (part.trim().length() == 0) {
                continue;
            }
            segs.add(seg);
        }
        if (segs.isEmpty()) {
            return "com.example.app";
        }
        if (segs.size() == 1) {
            return "com.example." + segs.get(0);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segs.size(); i++) {
            if (i > 0) {
                sb.append('.');
            }
            sb.append(segs.get(i));
        }
        return sb.toString();
    }

    private static List<String> cleanPermissions(List<String> permissions) {
        List<String> out = new ArrayList<String>();
        if (permissions == null) {
            return out;
        }
        Set<String> seen = new HashSet<String>();
        for (String p : permissions) {
            if (p == null) {
                continue;
            }
            String t = p.trim();
            if (t.matches("android\\.permission\\.[A-Z][A-Z0-9_]*") && seen.add(t)) {
                out.add(t);
            }
        }
        return out;
    }

    private static LinkedHashMap<String, String> cleanStrings(
            Map<String, String> strings, String label) {
        LinkedHashMap<String, String> out = new LinkedHashMap<String, String>();
        out.put("app_name", label);
        if (strings == null) {
            return out;
        }
        List<String[]> entries = new ArrayList<String[]>();
        for (Map.Entry<String, String> e : strings.entrySet()) {
            if (e.getKey() == null || e.getKey().trim().length() == 0) {
                continue;
            }
            if (e.getValue() == null || e.getValue().length() == 0) {
                continue;
            }
            entries.add(new String[]{sanitizeId(e.getKey()), e.getKey(), e.getValue()});
        }
        Set<String> used = new HashSet<String>(out.keySet());
        for (String[] e : entries) {
            out.put(dedupe(e[0], used), e[2]);
        }
        return out;
    }

    private static LinkedHashMap<String, String> cleanColors(
            Map<String, String> colors, String themeColor) {
        List<String[]> entries = new ArrayList<String[]>();
        if (colors != null) {
            for (Map.Entry<String, String> e : colors.entrySet()) {
                if (e.getKey() == null || e.getKey().trim().length() == 0) {
                    continue;
                }
                String value = validColor(e.getValue());
                if (value == null) {
                    continue;
                }
                entries.add(new String[]{sanitizeId(e.getKey()), e.getKey(), value});
            }
        }
        LinkedHashMap<String, String> mapEntries = new LinkedHashMap<String, String>();
        Set<String> used = new HashSet<String>();
        for (String[] e : entries) {
            mapEntries.put(dedupe(e[0], used), e[2]);
        }
        LinkedHashMap<String, String> out = new LinkedHashMap<String, String>();
        if (themeColor != null && !mapEntries.containsKey("colorPrimary")) {
            out.put("colorPrimary", themeColor);
        }
        out.putAll(mapEntries);
        return out;
    }

    /** Validates #RGB / #ARGB / #RRGGBB / #AARRGGBB; returns upper-case or null. */
    private static String validColor(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        if (!t.matches("#[0-9a-fA-F]{3}|#[0-9a-fA-F]{4}"
                + "|#[0-9a-fA-F]{6}|#[0-9a-fA-F]{8}")) {
            return null;
        }
        return t.toUpperCase(Locale.ROOT);
    }

    /** Perceived brightness 0..1 of a validated color, or -1 if invalid. */
    private static double luminance(String color) {
        String c = validColor(color);
        if (c == null) {
            return -1;
        }
        String hex = c.substring(1);
        int r;
        int g;
        int b;
        if (hex.length() == 3 || hex.length() == 4) {
            int off = hex.length() == 4 ? 1 : 0;
            r = Integer.parseInt("" + hex.charAt(off) + hex.charAt(off), 16);
            g = Integer.parseInt("" + hex.charAt(off + 1) + hex.charAt(off + 1), 16);
            b = Integer.parseInt("" + hex.charAt(off + 2) + hex.charAt(off + 2), 16);
        } else {
            int off = hex.length() == 8 ? 2 : 0;
            r = Integer.parseInt(hex.substring(off, off + 2), 16);
            g = Integer.parseInt(hex.substring(off + 2, off + 4), 16);
            b = Integer.parseInt(hex.substring(off + 4, off + 6), 16);
        }
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
    }

    private static void addImages(LinkedHashMap<String, byte[]> out,
                                  Map<String, byte[]> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        for (String key : images.keySet()) {
            if (key == null) {
                continue;
            }
            byte[] bytes = images.get(key);
            if (bytes == null) {
                continue;
            }
            String entry = key.trim().replace('\\', '/');
            if (!isSafeResEntry(entry)) {
                continue;
            }
            String dest = "app/src/main/" + entry;
            if (out.containsKey(dest)) {
                continue; // never overwrite a generated file
            }
            out.put(dest, Arrays.copyOf(bytes, bytes.length));
        }
    }

    private static boolean isSafeResEntry(String entry) {
        if (!entry.startsWith("res/")) {
            return false;
        }
        String[] segs = entry.split("/", -1);
        if (segs.length < 3) {
            return false;
        }
        for (String seg : segs) {
            if (seg.length() == 0 || seg.equals(".") || seg.equals("..")) {
                return false;
            }
            for (int i = 0; i < seg.length(); i++) {
                char c = seg.charAt(i);
                boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                        || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.';
                if (!ok) {
                    return false;
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------ gradle

    private static String settingsGradle(String label) {
        String project = pascalCase(label);
        if (project.length() == 0) {
            project = "RecreatedApp";
        }
        return "pluginManagement {\n"
                + "    repositories {\n"
                + "        google()\n"
                + "        mavenCentral()\n"
                + "        gradlePluginPortal()\n"
                + "    }\n"
                + "}\n"
                + "dependencyResolutionManagement {\n"
                + "    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)\n"
                + "    repositories {\n"
                + "        google()\n"
                + "        mavenCentral()\n"
                + "    }\n"
                + "}\n"
                + "rootProject.name = '" + escapeGroovy(project) + "'\n"
                + "include ':app'\n";
    }

    private static String rootBuildGradle() {
        return "// Top-level build file. The Android Gradle Plugin version can be\n"
                + "// raised if your Android Studio ships a newer one.\n"
                + "plugins {\n"
                + "    id 'com.android.application' version '8.5.2' apply false\n"
                + "}\n";
    }

    private static String appBuildGradle(String pkg, int minSdk, int targetSdk) {
        return "plugins {\n"
                + "    id 'com.android.application'\n"
                + "}\n"
                + "\n"
                + "android {\n"
                + "    namespace '" + pkg + "'\n"
                + "    compileSdk " + targetSdk + "\n"
                + "\n"
                + "    defaultConfig {\n"
                + "        applicationId '" + pkg + "'\n"
                + "        minSdk " + minSdk + "\n"
                + "        targetSdk " + targetSdk + "\n"
                + "        versionCode 1\n"
                + "        versionName '1.0'\n"
                + "    }\n"
                + "\n"
                + "    buildTypes {\n"
                + "        release {\n"
                + "            minifyEnabled false\n"
                + "        }\n"
                + "    }\n"
                + "\n"
                + "    compileOptions {\n"
                + "        sourceCompatibility JavaVersion.VERSION_1_8\n"
                + "        targetCompatibility JavaVersion.VERSION_1_8\n"
                + "    }\n"
                + "}\n"
                + "\n"
                + "// لا توجد تبعيات خارجية: الصفحات ترث android.app.Activity مباشرة\n"
                + "// (بدون AppCompat/AndroidX) حتى يبنى المشروع كما هو.\n"
                + "dependencies {\n"
                + "}\n";
    }

    private static String gradleProperties() {
        return "org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8\n"
                + "android.nonTransitiveRClass=true\n";
    }

    // --------------------------------------------------------------- xml

    private static String manifestXml(List<String> permissions,
                                      List<ResolvedPage> pages) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        sb.append("<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n");
        for (String p : permissions) {
            sb.append("    <uses-permission android:name=\"")
                    .append(escapeXml(p)).append("\" />\n");
        }
        if (!permissions.isEmpty()) {
            sb.append('\n');
        }
        sb.append("    <application\n")
                .append("        android:allowBackup=\"true\"\n")
                .append("        android:label=\"@string/app_name\"\n")
                .append("        android:supportsRtl=\"true\"\n")
                .append("        android:theme=\"@style/AppTheme\">\n");
        for (ResolvedPage p : pages) {
            sb.append("        <activity\n")
                    .append("            android:name=\".")
                    .append(escapeXml(p.className)).append("\"\n");
            if (p.title.length() > 0) {
                sb.append("            android:label=\"")
                        .append(escapeXml(p.title)).append("\"\n");
            }
            sb.append("            android:exported=\"")
                    .append(p.launcher ? "true" : "false").append("\"");
            if (p.launcher) {
                sb.append(">\n")
                        .append("            <intent-filter>\n")
                        .append("                <action android:name=\"android.intent.action.MAIN\" />\n")
                        .append("                <category android:name=\"android.intent.category.LAUNCHER\" />\n")
                        .append("            </intent-filter>\n")
                        .append("        </activity>\n");
            } else {
                sb.append(" />\n");
            }
        }
        sb.append("    </application>\n");
        sb.append("</manifest>\n");
        return sb.toString();
    }

    private static String stringsXml(LinkedHashMap<String, String> strings) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n");
        for (Map.Entry<String, String> e : strings.entrySet()) {
            sb.append("    <string name=\"").append(escapeXml(e.getKey()))
                    .append("\">").append(escapeXml(e.getValue()))
                    .append("</string>\n");
        }
        sb.append("</resources>\n");
        return sb.toString();
    }

    private static String colorsXml(LinkedHashMap<String, String> colors) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n");
        for (Map.Entry<String, String> e : colors.entrySet()) {
            sb.append("    <color name=\"").append(escapeXml(e.getKey()))
                    .append("\">").append(escapeXml(e.getValue()))
                    .append("</color>\n");
        }
        sb.append("</resources>\n");
        return sb.toString();
    }

    private static String themesXml(String themeColor, boolean hasColorPrimary) {
        double lum = luminance(themeColor);
        boolean darkTheme = lum >= 0 && lum < 0.35;
        String parent = darkTheme
                ? "android:Theme.Material.NoActionBar"
                : "android:Theme.Material.Light.NoActionBar";
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n");
        sb.append("    <style name=\"AppTheme\" parent=\"").append(parent).append("\">\n");
        if (hasColorPrimary) {
            sb.append("        <item name=\"android:colorPrimary\">@color/colorPrimary</item>\n");
            sb.append("        <item name=\"android:colorAccent\">@color/colorPrimary</item>\n");
            sb.append("        <item name=\"android:statusBarColor\">@color/colorPrimary</item>\n");
        }
        if (lum >= 0) {
            sb.append("        <item name=\"android:windowLightStatusBar\">")
                    .append(lum >= 0.6 ? "true" : "false").append("</item>\n");
        }
        sb.append("    </style>\n</resources>\n");
        return sb.toString();
    }

    private static String simpleLayout(String title) {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                + "<LinearLayout xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
                + "    android:layout_width=\"match_parent\"\n"
                + "    android:layout_height=\"match_parent\"\n"
                + "    android:gravity=\"center\"\n"
                + "    android:orientation=\"vertical\"\n"
                + "    android:padding=\"24dp\">\n"
                + "\n"
                + "    <TextView\n"
                + "        android:layout_width=\"wrap_content\"\n"
                + "        android:layout_height=\"wrap_content\"\n"
                + "        android:text=\"" + escapeXml(title) + "\"\n"
                + "        android:textSize=\"20sp\"\n"
                + "        android:textStyle=\"bold\" />\n"
                + "\n"
                + "    <TextView\n"
                + "        android:layout_width=\"wrap_content\"\n"
                + "        android:layout_height=\"wrap_content\"\n"
                + "        android:layout_marginTop=\"8dp\"\n"
                + "        android:text=\"إعادة إنشاء قريبة — أضف عناصر هذه الصفحة هنا\" />\n"
                + "</LinearLayout>\n";
    }

    /**
     * Returns the provided layout (with missing namespace declarations
     * injected) when it looks like XML and parses as a well-formed
     * document; otherwise {@code null} so the caller falls back to a
     * simple generated layout.
     */
    private static String prepareProvidedLayout(String layoutXml) {
        if (layoutXml == null) {
            return null;
        }
        String xml = layoutXml;
        if (xml.startsWith("\uFEFF")) {
            xml = xml.substring(1);
        }
        xml = xml.trim();
        if (!xml.startsWith("<")) {
            return null;
        }
        String withNs = injectNamespaces(xml);
        if (withNs == null || !isWellFormedXml(withNs)) {
            return null;
        }
        return withNs + "\n";
    }

    /** Injects xmlns:android (and app/tools when used) into the root tag. */
    private static String injectNamespaces(String xml) {
        int i = 0;
        int len = xml.length();
        while (i < len) {
            while (i < len && Character.isWhitespace(xml.charAt(i))) {
                i++;
            }
            if (xml.startsWith("<?", i)) {
                int end = xml.indexOf("?>", i + 2);
                if (end < 0) {
                    return null;
                }
                i = end + 2;
            } else if (xml.startsWith("<!--", i)) {
                int end = xml.indexOf("-->", i + 4);
                if (end < 0) {
                    return null;
                }
                i = end + 3;
            } else if (xml.startsWith("<!", i)) {
                int end = xml.indexOf('>', i + 2);
                if (end < 0) {
                    return null;
                }
                i = end + 1;
            } else {
                break;
            }
        }
        if (i + 1 >= len || xml.charAt(i) != '<'
                || !(Character.isLetter(xml.charAt(i + 1)) || xml.charAt(i + 1) == '_')) {
            return null;
        }
        int tagEnd = -1;
        char quote = 0;
        for (int j = i + 1; j < len; j++) {
            char c = xml.charAt(j);
            if (quote != 0) {
                if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '>') {
                tagEnd = j;
                break;
            }
        }
        if (tagEnd < 0) {
            return null;
        }
        String rootTag = xml.substring(i, tagEnd + 1);
        StringBuilder inject = new StringBuilder();
        if (!rootTag.contains("xmlns:android=")) {
            inject.append(" xmlns:android=\"http://schemas.android.com/apk/res/android\"");
        }
        if (xml.contains("app:") && !rootTag.contains("xmlns:app=")) {
            inject.append(" xmlns:app=\"http://schemas.android.com/apk/res-auto\"");
        }
        if (xml.contains("tools:") && !rootTag.contains("xmlns:tools=")) {
            inject.append(" xmlns:tools=\"http://schemas.android.com/tools\"");
        }
        if (inject.length() == 0) {
            return xml;
        }
        int insertAt = rootTag.endsWith("/>") ? tagEnd - 1 : tagEnd;
        return xml.substring(0, insertAt) + inject.toString()
                + xml.substring(insertAt);
    }

    private static boolean isWellFormedXml(String xml) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            f.setExpandEntityReferences(false);
            f.setXIncludeAware(false);
            try {
                f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            } catch (Exception ignored) {
                // Feature unsupported on this parser; parsing still validates.
            }
            DocumentBuilder b = f.newDocumentBuilder();
            b.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException e) {
                }

                @Override
                public void error(SAXParseException e) throws SAXException {
                    throw e;
                }

                @Override
                public void fatalError(SAXParseException e) throws SAXException {
                    throw e;
                }
            });
            b.parse(new InputSource(new StringReader(xml)));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- java

    private static String activityJava(String pkg, ResolvedPage p) {
        boolean clash = p.className.equals("Activity")
                || p.className.equals("Bundle")
                || p.className.equals("TextView")
                || p.className.equals("Gravity")
                || p.className.equals("ViewGroup");
        String activityType = clash ? "android.app.Activity" : "Activity";
        String bundleType = clash ? "android.os.Bundle" : "Bundle";
        String title = p.title.length() > 0 ? p.title : p.className;

        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(pkg).append(";\n\n");
        if (!clash) {
            sb.append("import android.app.Activity;\n");
            sb.append("import android.os.Bundle;\n");
            if (!p.hasLayout) {
                sb.append("import android.view.Gravity;\n");
                sb.append("import android.view.ViewGroup;\n");
                sb.append("import android.widget.TextView;\n");
            }
            sb.append('\n');
        }
        sb.append("/**\n");
        sb.append(" * إعادة إنشاء قريبة لصفحة «")
                .append(escapeComment(title)).append("» — ليست الشيفرة الأصلية.\n");
        sb.append(" * الهيكل والشكل مقاربان للأصل، أما المنطق (الأزرار، التنقّل،\n");
        sb.append(" * البيانات) فغير مسترجع ويُبنى من جديد هنا.\n");
        sb.append(" */\n");
        sb.append("public class ").append(p.className)
                .append(" extends ").append(activityType).append(" {\n\n");
        sb.append("    @Override\n");
        sb.append("    protected void onCreate(").append(bundleType)
                .append(" savedInstanceState) {\n");
        sb.append("        super.onCreate(savedInstanceState);\n");
        if (p.hasLayout) {
            String rRef = p.className.equals("R") ? pkg + ".R" : "R";
            sb.append("        setContentView(").append(rRef)
                    .append(".layout.").append(p.layoutName).append(");\n");
            sb.append("        // TODO: اربط عناصر الواجهة (findViewById) وأضف منطق الصفحة.\n");
        } else {
            String textViewType = clash ? "android.widget.TextView" : "TextView";
            String gravityType = clash ? "android.view.Gravity" : "Gravity";
            String paramsType = clash
                    ? "android.view.ViewGroup.LayoutParams"
                    : "ViewGroup.LayoutParams";
            sb.append("        // لا يوجد تخطيط (layout) معروف لهذه الصفحة،\n");
            sb.append("        // فتُبنى واجهة بسيطة برمجياً كنقطة بداية.\n");
            sb.append("        ").append(textViewType).append(" titleView = new ")
                    .append(textViewType).append("(this);\n");
            sb.append("        titleView.setText(\"")
                    .append(escapeJavaString(title)).append("\");\n");
            sb.append("        titleView.setTextSize(20);\n");
            sb.append("        titleView.setGravity(").append(gravityType)
                    .append(".CENTER);\n");
            sb.append("        titleView.setPadding(48, 48, 48, 48);\n");
            sb.append("        titleView.setLayoutParams(new ").append(paramsType)
                    .append("(").append(paramsType).append(".MATCH_PARENT, ")
                    .append(paramsType).append(".MATCH_PARENT));\n");
            sb.append("        setContentView(titleView);\n");
            sb.append("        // TODO: ابنِ عناصر هذه الصفحة وأضف منطقها.\n");
        }
        sb.append("    }\n");
        sb.append("}\n");
        return sb.toString();
    }

    // -------------------------------------------------------------- readme

    private static String readme(String label, String pkg, int minSdk, int targetSdk,
                                 List<String> permissions, List<ResolvedPage> pages,
                                 LinkedHashMap<String, byte[]> filesSoFar) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(label).append(" — مشروع إعادة إنشاء قريبة\n\n");
        sb.append("هذا المشروع **إعادة إنشاء قريبة** (close recreation) بُني من فحص تطبيق موجود: ");
        sb.append("نُقلت بنية الصفحات وأسماؤها والنصوص والألوان والتخطيطات المقرّبة، ");
        sb.append("حتى تبدأ من شكل وبنية قريبين من الأصل. **ليست هذه الشيفرة الأصلية** ");
        sb.append("للتطبيق، ولا تحتوي منطق عمله.\n\n");
        sb.append("> استخدم هذا المشروع فقط مع تطبيقاتك الخاصة أو تطبيقات لديك إذن صريح ");
        sb.append("بدراستها وإعادة بنائها.\n\n");

        sb.append("## كيف تفتحه\n\n");
        sb.append("1. افتح Android Studio واختر **Open** ثم مجلد هذا المشروع.\n");
        sb.append("2. انتظر مزامنة Gradle (Sync). إن طلب Android Studio إنشاء Gradle Wrapper ");
        sb.append("أو تحديث إصدار Android Gradle Plugin فوافق.\n");
        sb.append("3. شغّل التطبيق على هاتف أو محاكي (Run ▶).\n\n");
        sb.append("ملاحظات بناء: الحزمة `").append(pkg).append("`، ‏minSdk ")
                .append(minSdk).append("، ‏targetSdk/compileSdk ").append(targetSdk)
                .append("، وجافا 8. الصفحات ترث `android.app.Activity` مباشرة ");
        sb.append("(**بدون AppCompat/AndroidX**) حتى يبنى المشروع بدون أي تبعيات خارجية؛ ");
        sb.append("أضف AppCompat لاحقاً إن احتجته وغيّر الثيم والوراثة تبعاً لذلك.\n\n");

        sb.append("## البنية\n\n");
        sb.append("- الحزمة: `").append(pkg).append("`\n");
        sb.append("- الصفحات (").append(pages.size()).append("):\n");
        for (ResolvedPage p : pages) {
            sb.append("  - `").append(p.className).append("`");
            if (p.title.length() > 0) {
                sb.append(" — ").append(p.title);
            }
            if (p.launcher) {
                sb.append(" (صفحة البدء / launcher)");
            }
            if (p.hasLayout) {
                sb.append("، التخطيط `res/layout/").append(p.layoutName)
                        .append(".xml`");
            } else {
                sb.append("، بدون تخطيط معروف (واجهة برمجية بسيطة)");
            }
            sb.append('\n');
        }
        sb.append("- الأذونات (").append(permissions.size()).append("): ");
        if (permissions.isEmpty()) {
            sb.append("لا شيء");
        } else {
            for (int i = 0; i < permissions.size(); i++) {
                if (i > 0) {
                    sb.append("، ");
                }
                sb.append('`').append(permissions.get(i)).append('`');
            }
        }
        sb.append("\n- الملفات المولّدة:\n");
        for (String path : filesSoFar.keySet()) {
            sb.append("  - `").append(path).append("`\n");
        }
        sb.append("  - `README.md` (هذا الملف)\n\n");

        sb.append("## الحدود — ما لم يُسترجع\n\n");
        sb.append("- **المنطق غير مسترجع**: الأزرار والتنقّل والشبكة وقواعد البيانات ");
        sb.append("وكل سلوك التطبيق يجب أن يُبنى من جديد (ابحث عن `TODO` في كل صفحة).\n");
        sb.append("- الصفحات المبنية بـ Jetpack Compose قُرّبت كواجهات Views ");
        sb.append("(XML + Activity)؛ لن تطابق الأصل بكسلاً ببكسل.\n");
        sb.append("- التخطيطات المقرّبة قد تشير إلى موارد غير موجودة هنا ");
        sb.append("(`@string/...` أو `@color/...` أو `@drawable/...` أو ستايلات)؛ ");
        sb.append("أضفها أو عدّل الإشارات حتى يكتمل البناء.\n");
        sb.append("- الصور لا تُنسخ إلا إذا مرّرت صراحة؛ الأيقونة الافتراضية غير مضبوطة، ");
        sb.append("فأضف أيقونتك واربطها في `AndroidManifest.xml` عند الحاجة.\n");
        sb.append("- التوقيع ومفاتيح النشر ليست جزءاً من هذا المشروع؛ ");
        sb.append("أنشئ مفتاحك الخاص قبل أي نشر.\n");
        return sb.toString();
    }

    // -------------------------------------------------------------- helpers

    private static final Set<String> JAVA_KEYWORDS = new HashSet<String>(Arrays.asList(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch",
            "char", "class", "const", "continue", "default", "do", "double",
            "else", "enum", "extends", "final", "finally", "float", "for",
            "goto", "if", "implements", "import", "instanceof", "int",
            "interface", "long", "native", "new", "package", "private",
            "protected", "public", "return", "short", "static", "strictfp",
            "super", "switch", "synchronized", "this", "throw", "throws",
            "transient", "try", "void", "volatile", "while",
            "true", "false", "null"));

    private static void putText(LinkedHashMap<String, byte[]> out,
                                String path, String text) {
        out.put(path, text.getBytes(StandardCharsets.UTF_8));
    }

    /** Returns base, or base2/base3... when taken; records the result. */
    private static String dedupe(String base, Set<String> used) {
        String candidate = base;
        int n = 2;
        while (!used.add(candidate)) {
            candidate = base + n;
            n++;
        }
        return candidate;
    }

    private static String trimUnderscores(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && s.charAt(start) == '_') {
            start++;
        }
        while (end > start && s.charAt(end - 1) == '_') {
            end--;
        }
        return s.substring(start, end);
    }

    /** Collapses whitespace/control runs to single spaces and trims. */
    private static String singleLine(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        boolean lastSpace = true; // also trims leading space
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c <= ' ' || c == '\u007F') {
                if (!lastSpace) {
                    sb.append(' ');
                    lastSpace = true;
                }
            } else {
                sb.append(c);
                lastSpace = false;
            }
        }
        String r = sb.toString();
        return r.endsWith(" ") ? r.substring(0, r.length() - 1) : r;
    }

    private static boolean isValidXmlChar(String s, int i) {
        char c = s.charAt(i);
        if (c == '\t' || c == '\n' || c == '\r') {
            return true;
        }
        if (c < 0x20 || c == 0xFFFE || c == 0xFFFF) {
            return false;
        }
        if (Character.isHighSurrogate(c)) {
            return i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1));
        }
        if (Character.isLowSurrogate(c)) {
            return i > 0 && Character.isHighSurrogate(s.charAt(i - 1));
        }
        return true;
    }

    private static String escapeJavaString(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20 || c == 0x7F) {
                        sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    private static String escapeGroovy(String s) {
        return s.replace("\\", "\\\\").replace("'", "\\'")
                .replace("\n", " ").replace("\r", " ");
    }

    private static String escapeComment(String s) {
        return singleLine(s).replace("*/", "* /");
    }
}
