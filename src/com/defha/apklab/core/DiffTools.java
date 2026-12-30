package com.defha.apklab.core;

import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Line/byte/set diff helpers for comparing two versions of an entry.
 * Pure logic, no Android dependencies.
 */
public final class DiffTools {
    public static final int SAME = 0;
    public static final int ADDED = 1;
    public static final int REMOVED = 2;

    /**
     * Cap for the LCS table: the differing middle sections (after the
     * common prefix/suffix are trimmed) are diffed with a full LCS table
     * only while {@code midA * midB} stays within this many cells
     * (4M ints = 16 MB worst case). Beyond that — which in practice means
     * inputs well over ~4000 changed lines — a multiset ("set-based")
     * fallback is used instead; see {@link #diffLines}.
     */
    static final int MAX_LCS_CELLS = 4000000;

    /** Maximum entries returned by {@link #setDiff}. */
    static final int MAX_SET_DIFF = 500;

    public static final class Line {
        public int kind;   // SAME / ADDED / REMOVED
        public String text;
        public int oldNo;  // 1-based line number in the old text, 0 if added
        public int newNo;  // 1-based line number in the new text, 0 if removed

        public Line() {
        }

        public Line(int kind, String text, int oldNo, int newNo) {
            this.kind = kind;
            this.text = text;
            this.oldNo = oldNo;
            this.newNo = newNo;
        }
    }

    private DiffTools() {
    }

    // ------------------------------------------------------------------
    // Line diff
    // ------------------------------------------------------------------

    /**
     * Diff two texts line by line (LCS based).
     *
     * <p>Common prefix/suffix lines are trimmed first, then the differing
     * middle is diffed with an LCS table. If the middle is too large for
     * the table (see {@link #MAX_LCS_CELLS}, roughly when either side has
     * over 4000 changed lines) it falls back to a multiset comparison:
     * same/removed lines are emitted in old order, then added lines in
     * new order. Counts stay correct in the fallback, but the interleaving
     * of added lines among same lines is lost.
     *
     * <p>Null is treated as empty text. A trailing newline does not
     * produce an extra empty line; {@code \r\n} and {@code \n} both work.
     */
    public static List<Line> diffLines(String a, String b) {
        List<String> oldLines = splitLines(a);
        List<String> newLines = splitLines(b);
        List<Line> out = new ArrayList<Line>();

        int prefix = 0;
        int maxPrefix = Math.min(oldLines.size(), newLines.size());
        while (prefix < maxPrefix
                && oldLines.get(prefix).equals(newLines.get(prefix))) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < oldLines.size() - prefix
                && suffix < newLines.size() - prefix
                && oldLines.get(oldLines.size() - 1 - suffix)
                        .equals(newLines.get(newLines.size() - 1 - suffix))) {
            suffix++;
        }

        for (int i = 0; i < prefix; i++) {
            out.add(new Line(SAME, oldLines.get(i), i + 1, i + 1));
        }

        List<String> midOld = oldLines.subList(prefix,
                oldLines.size() - suffix);
        List<String> midNew = newLines.subList(prefix,
                newLines.size() - suffix);
        if ((long) midOld.size() * (long) midNew.size() <= MAX_LCS_CELLS) {
            diffMiddleLcs(midOld, midNew, prefix, out);
        } else {
            diffMiddleSetBased(midOld, midNew, prefix, out);
        }

        for (int i = 0; i < suffix; i++) {
            int oldIdx = oldLines.size() - suffix + i;
            int newIdx = newLines.size() - suffix + i;
            out.add(new Line(SAME, oldLines.get(oldIdx),
                    oldIdx + 1, newIdx + 1));
        }
        return out;
    }

    private static List<String> splitLines(String s) {
        List<String> lines = new ArrayList<String>();
        if (s == null || s.length() == 0) return lines;
        int start = 0;
        int n = s.length();
        for (int i = 0; i < n; i++) {
            if (s.charAt(i) == '\n') {
                int end = i;
                if (end > start && s.charAt(end - 1) == '\r') end--;
                lines.add(s.substring(start, end));
                start = i + 1;
            }
        }
        if (start < n) {
            int end = n;
            if (end > start && s.charAt(end - 1) == '\r') end--;
            lines.add(s.substring(start, end));
        }
        return lines;
    }

    private static void diffMiddleLcs(List<String> a, List<String> b,
                                      int offset, List<Line> out) {
        int n = a.size();
        int m = b.size();
        if (n == 0 && m == 0) return;
        // dp[i][j] = LCS length of a[0..i) and b[0..j)
        int[][] dp = new int[n + 1][m + 1];
        for (int i = 1; i <= n; i++) {
            String ai = a.get(i - 1);
            int[] row = dp[i];
            int[] prev = dp[i - 1];
            for (int j = 1; j <= m; j++) {
                row[j] = ai.equals(b.get(j - 1))
                        ? prev[j - 1] + 1
                        : Math.max(prev[j], row[j - 1]);
            }
        }
        // Backtrack. Preferring ADDED while walking backwards makes
        // REMOVED lines come before ADDED lines after the reverse,
        // which is the order readers expect in a diff.
        List<Line> reversed = new ArrayList<Line>();
        int i = n;
        int j = m;
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && a.get(i - 1).equals(b.get(j - 1))) {
                reversed.add(new Line(SAME, a.get(i - 1),
                        offset + i, offset + j));
                i--;
                j--;
            } else if (j > 0 && (i == 0 || dp[i][j - 1] >= dp[i - 1][j])) {
                reversed.add(new Line(ADDED, b.get(j - 1), 0, offset + j));
                j--;
            } else {
                reversed.add(new Line(REMOVED, a.get(i - 1), offset + i, 0));
                i--;
            }
        }
        for (int k = reversed.size() - 1; k >= 0; k--) {
            out.add(reversed.get(k));
        }
    }

    private static void diffMiddleSetBased(List<String> a, List<String> b,
                                           int offset, List<Line> out) {
        // Queue of new-side indices per distinct line text.
        Map<String, ArrayDeque<Integer>> inNew =
                new HashMap<String, ArrayDeque<Integer>>();
        for (int j = 0; j < b.size(); j++) {
            ArrayDeque<Integer> q = inNew.get(b.get(j));
            if (q == null) {
                q = new ArrayDeque<Integer>();
                inNew.put(b.get(j), q);
            }
            q.addLast(Integer.valueOf(j));
        }
        boolean[] newUsed = new boolean[b.size()];
        for (int i = 0; i < a.size(); i++) {
            ArrayDeque<Integer> q = inNew.get(a.get(i));
            if (q != null && !q.isEmpty()) {
                int j = q.pollFirst().intValue();
                newUsed[j] = true;
                out.add(new Line(SAME, a.get(i), offset + i + 1,
                        offset + j + 1));
            } else {
                out.add(new Line(REMOVED, a.get(i), offset + i + 1, 0));
            }
        }
        for (int j = 0; j < b.size(); j++) {
            if (!newUsed[j]) {
                out.add(new Line(ADDED, b.get(j), 0, offset + j + 1));
            }
        }
    }

    /** Returns {added, removed, same} counts for a diff result. */
    public static int[] counts(List<Line> lines) {
        int[] c = new int[3];
        if (lines == null) return c;
        for (Line line : lines) {
            if (line == null) continue;
            if (line.kind == ADDED) c[0]++;
            else if (line.kind == REMOVED) c[1]++;
            else if (line.kind == SAME) c[2]++;
        }
        return c;
    }

    // ------------------------------------------------------------------
    // Byte summary (نص عربي جاهز للعرض)
    // ------------------------------------------------------------------

    /**
     * Arabic human-readable summary of how two byte arrays differ:
     * sizes, SHA-256 prefixes, first differing offset and the number of
     * differing bytes (positional comparison; the length difference is
     * counted as differing, so treat the count as approximate for shifted
     * content). Null is treated as an empty array.
     */
    public static String summarizeBytes(byte[] a, byte[] b) {
        byte[] x = a == null ? new byte[0] : a;
        byte[] y = b == null ? new byte[0] : b;
        StringBuilder sb = new StringBuilder();
        sb.append("الحجم: ").append(x.length).append(" ← ")
                .append(y.length).append(" بايت");
        if (x.length != y.length) {
            long delta = (long) y.length - (long) x.length;
            sb.append(" (").append(delta > 0 ? "+" : "")
                    .append(delta).append(")");
        }
        sb.append("\nSHA-256: ").append(sha256Prefix(x))
                .append(" ← ").append(sha256Prefix(y));

        int overlap = Math.min(x.length, y.length);
        int firstDiff = -1;
        long differing = Math.abs((long) x.length - (long) y.length);
        for (int i = 0; i < overlap; i++) {
            if (x[i] != y[i]) {
                if (firstDiff < 0) firstDiff = i;
                differing++;
            }
        }
        if (firstDiff < 0 && x.length == y.length) {
            sb.append("\nالملفان متطابقان تماماً.");
        } else {
            if (firstDiff < 0) firstDiff = overlap; // one is a prefix
            sb.append("\nأول اختلاف عند الإزاحة ").append(firstDiff)
                    .append(" (بدءاً من 0)");
            sb.append("\nعدد البايتات المختلفة تقريباً: ")
                    .append(differing);
            long total = Math.max(x.length, y.length);
            if (total > 0) {
                long samePct = (total - differing) * 100L / total;
                sb.append(" (تشابه موضعي ").append(samePct).append("٪)");
            }
        }
        return sb.toString();
    }

    private static String sha256Prefix(byte[] data) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder sb = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                sb.append(Character.forDigit((hash[i] >> 4) & 0xF, 16));
                sb.append(Character.forDigit(hash[i] & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            return "؟؟؟؟؟؟؟؟؟؟؟؟؟؟؟؟";
        }
    }

    // ------------------------------------------------------------------
    // Set diff (e.g. entry names / class names)
    // ------------------------------------------------------------------

    /**
     * Sorted set difference: entries only in {@code b} prefixed with
     * {@code "+ "} (added, sorted), then entries only in {@code a}
     * prefixed with {@code "- "} (removed, sorted). Duplicates and nulls
     * are ignored; the result is capped at {@link #MAX_SET_DIFF} entries.
     * Null collections are treated as empty.
     */
    public static List<String> setDiff(Collection<String> a,
                                       Collection<String> b) {
        Set<String> oldSet = toSet(a);
        Set<String> newSet = toSet(b);
        List<String> added = new ArrayList<String>();
        for (String s : newSet) {
            if (!oldSet.contains(s)) added.add(s);
        }
        List<String> removed = new ArrayList<String>();
        for (String s : oldSet) {
            if (!newSet.contains(s)) removed.add(s);
        }
        Collections.sort(added);
        Collections.sort(removed);
        List<String> out = new ArrayList<String>();
        for (String s : added) {
            if (out.size() >= MAX_SET_DIFF) return out;
            out.add("+ " + s);
        }
        for (String s : removed) {
            if (out.size() >= MAX_SET_DIFF) return out;
            out.add("- " + s);
        }
        return out;
    }

    private static Set<String> toSet(Collection<String> c) {
        Set<String> set = new LinkedHashSet<String>();
        if (c != null) {
            for (String s : c) {
                if (s != null) set.add(s);
            }
        }
        return set;
    }
}
