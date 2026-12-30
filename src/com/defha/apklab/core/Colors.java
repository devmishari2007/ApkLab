package com.defha.apklab.core;

import java.util.Locale;

/** Pure color logic (v1.8): HEX <-> ARGB int, names, channels. */
public final class Colors {
    private Colors() {}

    public static int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16)
                | (clamp(g) << 8) | clamp(b);
    }

    public static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    public static int alpha(int c) { return (c >>> 24) & 0xFF; }
    public static int red(int c) { return (c >>> 16) & 0xFF; }
    public static int green(int c) { return (c >>> 8) & 0xFF; }
    public static int blue(int c) { return c & 0xFF; }

    /** "#AARRGGBB" */
    public static String toHex(int c) {
        return String.format(Locale.US, "#%08X", c);
    }

    /** "#RRGGBB" (alpha dropped) */
    public static String toHexRgb(int c) {
        return String.format(Locale.US, "#%06X", c & 0xFFFFFF);
    }

    /**
     * Parses #RGB, #RRGGBB, #AARRGGBB, with or without '#',
     * and plain signed/unsigned integer strings.
     * Throws IllegalArgumentException on bad input.
     */
    public static int parse(String s) {
        if (s == null) throw new IllegalArgumentException("empty");
        String t = s.trim();
        if (t.length() == 0) throw new IllegalArgumentException("empty");
        if (t.startsWith("#") || t.startsWith("0x") || t.startsWith("0X")) {
            String hex = t.startsWith("#") ? t.substring(1)
                    : t.substring(2);
            if (hex.length() == 3) {
                int r = Integer.parseInt(hex.substring(0, 1), 16);
                int g = Integer.parseInt(hex.substring(1, 2), 16);
                int b = Integer.parseInt(hex.substring(2, 3), 16);
                return argb(255, r * 17, g * 17, b * 17);
            }
            if (hex.length() == 6) {
                return 0xFF000000 | Integer.parseInt(hex, 16);
            }
            if (hex.length() == 8) {
                return (int) Long.parseLong(hex, 16);
            }
            throw new IllegalArgumentException("bad hex length");
        }
        // integer ARGB (signed as Android stores it, or unsigned)
        try {
            long v = Long.parseLong(t);
            return (int) v;
        } catch (NumberFormatException e) {
            // bare hex without #
            if (t.matches("[0-9a-fA-F]{6}")) {
                return 0xFF000000 | Integer.parseInt(t, 16);
            }
            if (t.matches("[0-9a-fA-F]{8}")) {
                return (int) Long.parseLong(t, 16);
            }
            throw new IllegalArgumentException("bad color: " + s);
        }
    }

    private static final Object[][] NAMES = {
            {0xFF000000, "أسود", "Black"},
            {0xFFFFFFFF, "أبيض", "White"},
            {0xFFFF0000, "أحمر", "Red"},
            {0xFF00FF00, "أخضر ليموني", "Lime"},
            {0xFF008000, "أخضر", "Green"},
            {0xFF0000FF, "أزرق", "Blue"},
            {0xFFFFFF00, "أصفر", "Yellow"},
            {0xFFFFA500, "برتقالي", "Orange"},
            {0xFFFFC0CB, "وردي", "Pink"},
            {0xFF800080, "بنفسجي", "Purple"},
            {0xFF00FFFF, "سماوي", "Cyan"},
            {0xFFFF00FF, "أرجواني", "Magenta"},
            {0xFF808080, "رمادي", "Gray"},
            {0xFFA52A2A, "بني", "Brown"},
            {0xFFFFD700, "ذهبي", "Gold"},
            {0xFFC0C0C0, "فضي", "Silver"},
            {0xFF000080, "كحلي", "Navy"},
            {0xFF008080, "فيروزي", "Teal"},
            {0xFF800000, "عنابي", "Maroon"},
            {0xFF808000, "زيتوني", "Olive"},
            {0xFFF5F5DC, "بيج", "Beige"},
            {0xFFFF7F50, "مرجاني", "Coral"},
            {0xFF40E0D0, "تركوازي", "Turquoise"},
            {0xFFEE82EE, "بنفسجي فاتح", "Violet"},
            {0xFF4B0082, "نيلي", "Indigo"},
            {0xFFFF1493, "وردي غامق", "Deep Pink"},
            {0xFF0A84FF, "أزرق آيفون", "iOS Blue"},
            {0xFF30D158, "أخضر آيفون", "iOS Green"},
            {0xFFFF453A, "أحمر آيفون", "iOS Red"},
            {0xFFFF9F0A, "برتقالي آيفون", "iOS Orange"},
    };

    /** Nearest named color: "أزرق (Blue)" */
    public static String nearestName(int c) {
        int best = 0;
        long bestDist = Long.MAX_VALUE;
        for (int i = 0; i < NAMES.length; i++) {
            int n = (Integer) NAMES[i][0];
            long dr = red(c) - red(n);
            long dg = green(c) - green(n);
            long db = blue(c) - blue(n);
            long d = dr * dr * 3 + dg * dg * 4 + db * db * 2;
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return NAMES[best][1] + " (" + NAMES[best][2] + ")";
    }

    public static String describeArabic(int c) {
        return nearestName(c) + "\nHEX: " + toHex(c)
                + "  •  RGB: " + toHexRgb(c)
                + "\nInteger ARGB: " + c
                + "\nA=" + alpha(c) + " R=" + red(c)
                + " G=" + green(c) + " B=" + blue(c);
    }
}
