package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java checks for the universal «استبدال بملف» flow (v1.6):
 * extension/type mismatch and size-change warnings shown before the
 * replacement is saved as a pending change. Unit-testable.
 */
public final class ReplaceCheck {
    private ReplaceCheck() {}

    public static String extensionOf(String name) {
        if (name == null) return "";
        String base = name;
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        int dot = base.lastIndexOf('.');
        if (dot <= 0 || dot == base.length() - 1) return "";
        return base.substring(dot + 1).toLowerCase(Locale.US);
    }

    public static String baseName(String name) {
        if (name == null) return "";
        int slash = name.lastIndexOf('/');
        return slash >= 0 ? name.substring(slash + 1) : name;
    }

    /** Arabic warnings; empty list = clean replacement. */
    public static List<String> warnings(String entry, String pickedName,
                                        long oldSize, long newSize) {
        List<String> out = new ArrayList<String>();
        String oldExt = extensionOf(entry);
        String newExt = extensionOf(pickedName);
        if (oldExt.length() > 0 && newExt.length() > 0
                && !oldExt.equals(newExt)) {
            out.add("اختلاف الامتداد: الأصلي ." + oldExt
                    + " والجديد ." + newExt
                    + " — سيبقى اسم الملف داخل APK كما هو،"
                    + " فقد لا يقرأه التطبيق إن اختلفت الصيغة فعليًا.");
        }
        int oldCat = FileKnowledge.categoryOf(entry);
        int newCat = FileKnowledge.categoryOf(pickedName == null ? "" : pickedName);
        if (oldCat != newCat && newCat != FileKnowledge.CAT_OTHER
                && oldCat != FileKnowledge.CAT_OTHER) {
            out.add("اختلاف النوع: الأصلي "
                    + FileKnowledge.CATEGORY_NAMES[oldCat]
                    + " والجديد " + FileKnowledge.CATEGORY_NAMES[newCat] + ".");
        }
        if (newSize == 0) {
            out.add("الملف الجديد فارغ (0 بايت) — غالبًا سيكسر التطبيق.");
        } else if (oldSize > 0) {
            double ratio = (double) newSize / (double) oldSize;
            if (ratio >= 4.0) {
                out.add("الحجم الجديد أكبر بكثير من الأصلي (×"
                        + String.format(Locale.US, "%.1f", ratio) + ").");
            } else if (ratio <= 0.25) {
                out.add("الحجم الجديد أصغر بكثير من الأصلي (×"
                        + String.format(Locale.US, "%.2f", ratio) + ").");
            }
        }
        if (entry != null && (entry.equals("AndroidManifest.xml")
                || entry.equals("resources.arsc")
                || entry.matches("classes[0-9]*\\.dex"))) {
            out.add("هذا ملف متقدم (" + entry
                    + ") واستبداله بملف من تطبيق آخر قد يكسر التطبيق"
                    + " أو يمنع تثبيته.");
        }
        return out;
    }

    public static String sizeDeltaArabic(long oldSize, long newSize) {
        long diff = newSize - oldSize;
        if (diff == 0) return "نفس الحجم تمامًا";
        return (diff > 0 ? "أكبر بـ " : "أصغر بـ ")
                + Math.abs(diff) + " بايت";
    }
}
