package com.defha.apklab.core;

/**
 * Pure theme logic (v1.8): accent palette, background shades and
 * font scale, persisted as simple indices/values in SharedPreferences.
 * The Activity applies them; this holder keeps choices testable.
 */
public final class AppTheme {
    private AppTheme() {}

    public static final String[] ACCENT_NAMES = {
            "أزرق", "أخضر", "بنفسجي", "وردي", "برتقالي",
            "أحمر", "فيروزي", "ذهبي", "سماوي", "ليموني"};
    public static final int[] ACCENTS = {
            0xFF0A84FF, 0xFF30D158, 0xFFBF5AF2, 0xFFFF375F, 0xFFFF9F0A,
            0xFFFF453A, 0xFF64D2FF, 0xFFFFD60A, 0xFF5E5CE6, 0xFFA6E22E};

    public static final String[] BG_NAMES = {
            "ليلي", "أسود نقي", "كحلي", "رمادي دافئ", "فاتح"};
    /** {bg, surface, surface2, ink, gray} per shade. */
    public static final int[][] BG_SHADES = {
            {0xFF0F1115, 0xFF1A1E26, 0xFF232936, 0xFFF2F4F8, 0xFF9AA3B2},
            {0xFF000000, 0xFF101014, 0xFF1B1B22, 0xFFF2F4F8, 0xFF9AA3B2},
            {0xFF0A1220, 0xFF12203A, 0xFF1B2F52, 0xFFF2F4F8, 0xFF9AB2D2},
            {0xFF171512, 0xFF24211C, 0xFF322E27, 0xFFF5F0E8, 0xFFB2A99A},
            {0xFFF2F2F7, 0xFFFFFFFF, 0xFFE5E5EA, 0xFF111318, 0xFF5A6270},
    };

    public static final String[] FONT_NAMES = {
            "صغير", "عادي", "كبير", "كبير جدًا"};
    public static final float[] FONT_SCALES = {0.9f, 1.0f, 1.12f, 1.25f};

    public static int clampAccent(int i) {
        return Math.max(0, Math.min(ACCENTS.length - 1, i));
    }

    public static int clampBg(int i) {
        return Math.max(0, Math.min(BG_SHADES.length - 1, i));
    }

    public static int clampFont(int i) {
        return Math.max(0, Math.min(FONT_SCALES.length - 1, i));
    }

    public static boolean isLight(int bgIndex) {
        return clampBg(bgIndex) == BG_SHADES.length - 1;
    }

    /** Dashboard routing: card id -> bottom-nav tab index (-1 = action). */
    public static int dashboardTab(String cardId) {
        if ("installed".equals(cardId) || "device".equals(cardId)) return 2;
        if ("projects".equals(cardId)) return 1;
        if ("tools".equals(cardId)) return 3;
        if ("signing".equals(cardId)) return 4;
        if ("settings".equals(cardId)) return 5;
        return -1; // apk pick / activity / web / color: actions
    }

    /**
     * Usage-access state for «النشاط الحالي»: granted only when the
     * system AppOps check says allowed; anything else needs the
     * settings trip. Kept pure for tests.
     */
    public static boolean usageAccessGranted(int appOpMode) {
        return appOpMode == 0; // AppOpsManager.MODE_ALLOWED
    }

    public static String usageAccessNote(boolean granted) {
        return granted
                ? "صلاحية الوصول للاستخدام مفعّلة — يظهر التطبيق الحالي."
                : "يحتاج إذن «الوصول إلى بيانات الاستخدام» من إعدادات"
                        + " النظام لمعرفة التطبيق الحالي. اختياري تمامًا،"
                        + " ولا نستخدم خدمة إمكانية وصول ولا طبقة عائمة.";
    }
}
