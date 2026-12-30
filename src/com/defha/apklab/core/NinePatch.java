package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Android nine-patch (.9.png) guide logic over a raw ARGB pixel array
 * (row-major, {@code px[y * w + x]}), with no Android APIs so it can be
 * unit-tested on the JVM and reused by any editor UI.
 *
 * <p>Conventions: the image includes its 1px border. Guide arrays cover
 * only the inner span, corners excluded: index {@code i} of the top or
 * bottom guides is image column {@code i + 1}, index {@code i} of the
 * left or right guides is image row {@code i + 1}. A guide pixel counts
 * as "on" only when it is opaque black ({@code 0xFF000000}), which is
 * what Android requires; anything else is off.
 */
public final class NinePatch {

    /** Opaque black: the only valid "guide on" pixel. */
    public static final int GUIDE_ON = 0xFF000000;
    /** Fully transparent: the "guide off" pixel written by {@link #setGuide}. */
    public static final int GUIDE_OFF = 0x00000000;

    private NinePatch() {
    }

    /** True for names ending in ".9.png" (case-insensitive). */
    public static boolean isNinePatchName(String name) {
        return name != null
                && name.toLowerCase(Locale.US).endsWith(".9.png");
    }

    /** Stretch guides from the top border row; length {@code w - 2}. */
    public static boolean[] topGuides(int[] px, int w, int h) {
        validate(px, w, h);
        boolean[] out = new boolean[w - 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = px[i + 1] == GUIDE_ON;
        }
        return out;
    }

    /** Stretch guides from the left border column; length {@code h - 2}. */
    public static boolean[] leftGuides(int[] px, int w, int h) {
        validate(px, w, h);
        boolean[] out = new boolean[h - 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = px[(i + 1) * w] == GUIDE_ON;
        }
        return out;
    }

    /** Content (padding) guides from the right border column; length {@code h - 2}. */
    public static boolean[] rightGuides(int[] px, int w, int h) {
        validate(px, w, h);
        boolean[] out = new boolean[h - 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = px[(i + 1) * w + (w - 1)] == GUIDE_ON;
        }
        return out;
    }

    /** Content (padding) guides from the bottom border row; length {@code w - 2}. */
    public static boolean[] bottomGuides(int[] px, int w, int h) {
        validate(px, w, h);
        boolean[] out = new boolean[w - 2];
        int base = (h - 1) * w;
        for (int i = 0; i < out.length; i++) {
            out[i] = px[base + i + 1] == GUIDE_ON;
        }
        return out;
    }

    /**
     * Sets one guide pixel in place: opaque black when {@code on},
     * fully transparent when off. {@code edge} is "top", "left",
     * "right" or "bottom" (case-insensitive) and {@code index} is the
     * guide index (0-based, corner excluded), matching the guide arrays.
     *
     * @throws IllegalArgumentException on bad dimensions, edge or index
     */
    public static void setGuide(int[] px, int w, int h,
                                String edge, int index, boolean on) {
        validate(px, w, h);
        if (edge == null) throw new IllegalArgumentException("edge is null");
        String e = edge.trim().toLowerCase(Locale.US);
        int x;
        int y;
        if (e.equals("top") || e.equals("bottom")) {
            checkIndex(index, w - 2, edge);
            x = index + 1;
            y = e.equals("top") ? 0 : h - 1;
        } else if (e.equals("left") || e.equals("right")) {
            checkIndex(index, h - 2, edge);
            x = e.equals("left") ? 0 : w - 1;
            y = index + 1;
        } else {
            throw new IllegalArgumentException("unknown edge: " + edge);
        }
        px[y * w + x] = on ? GUIDE_ON : GUIDE_OFF;
    }

    /**
     * Maximal runs of {@code true} in a guide array, as
     * {@code [start, end)} pairs in guide-index coordinates. Null or
     * all-false input yields an empty list.
     */
    public static List<int[]> stretchRanges(boolean[] guides) {
        List<int[]> out = new ArrayList<int[]>();
        if (guides == null) return out;
        int i = 0;
        while (i < guides.length) {
            if (!guides[i]) {
                i++;
                continue;
            }
            int start = i;
            while (i < guides.length && guides[i]) i++;
            out.add(new int[]{start, i});
        }
        return out;
    }

    /**
     * Content box from the right/bottom padding guides as
     * {@code {left, top, right, bottom}} (right/bottom exclusive) in
     * inner-image coordinates: (0,0) is the first pixel inside the
     * border, so the values are directly usable as content padding
     * offsets. Returns null when either edge has no guide pixels
     * (Android then defaults the content area to the stretch area).
     */
    public static int[] contentBox(int[] px, int w, int h) {
        return contentBox(rightGuides(px, w, h), bottomGuides(px, w, h));
    }

    /** As {@link #contentBox(int[], int, int)} from pre-read guide arrays. */
    public static int[] contentBox(boolean[] right, boolean[] bottom) {
        int[] v = span(right);
        int[] hz = span(bottom);
        if (v == null || hz == null) return null;
        return new int[]{hz[0], v[0], hz[1], v[1]};
    }

    /** [firstTrue, lastTrue + 1) or null when nothing is set. */
    private static int[] span(boolean[] guides) {
        if (guides == null) return null;
        int first = -1;
        int last = -1;
        for (int i = 0; i < guides.length; i++) {
            if (guides[i]) {
                if (first < 0) first = i;
                last = i;
            }
        }
        if (first < 0) return null;
        return new int[]{first, last + 1};
    }

    private static void checkIndex(int index, int length, String edge) {
        if (index < 0 || index >= length) {
            throw new IllegalArgumentException(
                    "guide index " + index + " out of range 0.." + (length - 1)
                            + " for edge " + edge);
        }
    }

    private static void validate(int[] px, int w, int h) {
        if (px == null) throw new IllegalArgumentException("pixels are null");
        if (w < 3 || h < 3) {
            throw new IllegalArgumentException(
                    "nine-patch needs at least 3x3 (border + 1px), got " + w + "x" + h);
        }
        if ((long) w * h > px.length) {
            throw new IllegalArgumentException(
                    "pixel array too small: " + px.length + " < " + w + "x" + h);
        }
    }
}
