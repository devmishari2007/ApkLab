package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure navigation layout for v1.9 declutter: one home with four
 * actions, one side drawer for secondary destinations, settings as
 * categories with sub-pages, and a grouped/searchable tools catalog.
 * Provider/API configuration lives in exactly one place
 * (settings -> providers); everywhere else only status or a link.
 */
public final class NavLayout {
    private NavLayout() {}

    // Bottom-nav tabs. MORE opens the drawer, it is not a page.
    public static final int TAB_HOME = 0;
    public static final int TAB_PROJECTS = 1;
    public static final int TAB_DEVICE = 2;
    public static final int TAB_TOOLS = 3;
    public static final int TAB_MORE = 4;
    public static final String[] TAB_LABELS = {
            "الرئيسية", "المشاريع", "الجهاز", "الأدوات", "المزيد"};

    // Pages behind the tabs (signing/settings live under المزيد).
    public static final int PAGE_HOME = 0;
    public static final int PAGE_PROJECTS = 1;
    public static final int PAGE_DEVICE = 2;
    public static final int PAGE_TOOLS = 3;
    public static final int PAGE_SIGNING = 4;
    public static final int PAGE_SETTINGS = 5;
    public static final int PAGE_SOURCE = 6;
    public static final int PAGE_LIBS = 7;
    public static final int PAGE_COUNT = 8;

    /** Which bottom tab highlights for a page. */
    public static int tabForPage(int page) {
        if (page == PAGE_SIGNING || page == PAGE_SETTINGS
                || page == PAGE_SOURCE || page == PAGE_LIBS) return TAB_MORE;
        if (page < TAB_HOME || page > TAB_TOOLS) return TAB_HOME;
        return page;
    }

    /** The only four primary actions on home. {id, label} */
    public static final String[][] HOME_ACTIONS = {
            {"apk", "ملف APK"},
            {"device", "تطبيقات الجهاز"},
            {"projects", "مشاريعي"},
            {"ideas", "محادثة الأفكار"},
    };
    public static final int HOME_RECENT_LIMIT = 3;

    /** Drawer groups: {group, id, label, id, label, ...} */
    public static final String[][] DRAWER_GROUPS = {
            {"العمل", "projects", "مشاريعي", "device", "تطبيقات الجهاز",
                    "source", "مشاريع السورس وبناء APK",
                    "libs", "تحميلات المكتبات",
                    "signing", "التوقيع", "conversations", "المحادثات"},
            {"الأدوات", "tools", "كل الأدوات", "color", "محول الألوان",
                    "web", "متصفح ويب", "activity", "النشاط الحالي",
                    "recipes", "وصفات أوفلاين"},
            {"الذكاء", "providers", "المزودون والمفاتيح",
                    "offline", "النموذج الأوفلاين",
                    "knowledge", "حزمة المعرفة"},
            {"عام", "appearance", "المظهر", "settings", "الإعدادات",
                    "about", "حول"},
    };

    /** Settings categories (iOS-style list -> sub-pages). {id,label} */
    public static final String[][] SETTINGS_CATEGORIES = {
            {"appearance", "المظهر"},
            {"providers", "مزودو الذكاء والمفاتيح"},
            {"offline", "النموذج الأوفلاين"},
            {"editor", "المحرر"},
            {"storage", "التخزين والسلة"},
            {"about", "حول"},
    };

    /** The single place provider/API keys are configured. */
    public static final String PROVIDER_CONFIG_PLACE = "settings/providers";

    /** How many navigation entries configure providers (must be 1). */
    public static int providerConfigEntryCount() {
        int n = 0;
        for (String[] g : DRAWER_GROUPS) {
            for (int i = 1; i + 1 < g.length; i += 2) {
                if ("providers".equals(g[i])) n++;
            }
        }
        for (String[] c : SETTINGS_CATEGORIES) {
            if ("providers".equals(c[0])) n++;
        }
        // Drawer "providers" is a link to the same settings sub-page,
        // not a second configuration surface.
        return n - 1;
    }

    public static boolean isHomeAction(String id) {
        for (String[] a : HOME_ACTIONS) if (a[0].equals(id)) return true;
        return false;
    }

    public static boolean drawerHas(String id) {
        for (String[] g : DRAWER_GROUPS) {
            for (int i = 1; i + 1 < g.length; i += 2) {
                if (g[i].equals(id)) return true;
            }
        }
        return false;
    }

    public static boolean settingsHas(String id) {
        for (String[] c : SETTINGS_CATEGORIES) {
            if (c[0].equals(id)) return true;
        }
        return false;
    }

    // ---- tools catalog: {id, label, category, keywords} ----
    public static final String[] TOOL_CATEGORIES = {
            "الكل", "ترميز وتحويل", "تنسيق وفك", "هاش وتشفير",
            "ملفات وقواعد", "ألوان وويب", "مرجع أوفلاين"};
    public static final String[][] TOOLS = {
            {"b64enc", "Base64 تشفير", "ترميز وتحويل", "base64 encode"},
            {"b64dec", "Base64 فك", "ترميز وتحويل", "base64 decode"},
            {"hexenc", "Hex تشفير", "ترميز وتحويل", "hex encode"},
            {"hexdec", "Hex فك", "ترميز وتحويل", "hex decode"},
            {"urlenc", "URL تشفير", "ترميز وتحويل", "url encode"},
            {"urldec", "URL فك", "ترميز وتحويل", "url decode"},
            {"json", "JSON تنسيق", "تنسيق وفك", "json format"},
            {"xml", "XML تنسيق", "تنسيق وفك", "xml format"},
            {"jwt", "JWT فك", "تنسيق وفك", "jwt token"},
            {"sha256", "SHA-256", "هاش وتشفير", "hash sha"},
            {"md5", "MD5", "هاش وتشفير", "hash md5"},
            {"aescbcenc", "AES-CBC تشفير", "هاش وتشفير", "aes cbc encrypt"},
            {"aescbcdec", "AES-CBC فك", "هاش وتشفير", "aes cbc decrypt"},
            {"aesgcmenc", "AES-GCM تشفير", "هاش وتشفير", "aes gcm encrypt"},
            {"aesgcmdec", "AES-GCM فك", "هاش وتشفير", "aes gcm decrypt"},
            {"sqlite", "قاعدة بيانات SQLite", "ملفات وقواعد", "sqlite db قاعدة"},
            {"color", "محول الألوان", "ألوان وويب", "color hex argb لون"},
            {"activity", "النشاط الحالي", "ألوان وويب", "activity foreground نشاط"},
            {"web", "متصفح ويب", "ألوان وويب", "web browser تنزيل"},
            {"recipes", "مكتبة الوصفات", "مرجع أوفلاين", "recipes smali وصفات"},
    };

    public static boolean toolNeedsKeyIv(String id) {
        return id != null && id.startsWith("aes");
    }

    /** Filter tools by category chip and free-text query. */
    public static List<String[]> searchTools(String query, String category) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<String[]> out = new ArrayList<String[]>();
        for (String[] t : TOOLS) {
            if (category != null && !"الكل".equals(category)
                    && !category.equals(t[2])) continue;
            if (q.length() > 0) {
                String hay = (t[1] + " " + t[2] + " " + t[3])
                        .toLowerCase();
                if (!hay.contains(q)) continue;
            }
            out.add(t);
        }
        return out;
    }
}
