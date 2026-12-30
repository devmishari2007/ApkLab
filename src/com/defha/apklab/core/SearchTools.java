package com.defha.apklab.core;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Full-text search inside APK entries + DEX strings, and hex formatting. */
public final class SearchTools {
    private SearchTools() {}

    public static final class Match {
        public String entryName;   // file inside APK, or "classes.dex (نصوص)"
        public String snippet;
        public int occurrences;
    }

    public interface CancelFlag {
        boolean cancelled();
    }

    /**
     * Searches text-like entries (decoded UTF-8, lossy) and DEX strings.
     * Caps results; checks the cancel flag between entries.
     */
    public static List<Match> searchContent(File apk, String query,
                                            List<String> dexStrings,
                                            int cap, CancelFlag cancel)
            throws Exception {
        List<Match> out = new ArrayList<Match>();
        if (query == null || query.trim().length() == 0) return out;
        String q = query.trim();
        String qLow = q.toLowerCase(Locale.US);
        ZipFile zf = new ZipFile(apk);
        try {
            java.util.Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements() && out.size() < cap) {
                if (cancel != null && cancel.cancelled()) break;
                ZipEntry e = en.nextElement();
                String name = e.getName();
                if (e.isDirectory()) continue;
                if (!FileKnowledge.isTextLike(name)
                        && !name.equals("AndroidManifest.xml")) continue;
                if (e.getSize() > 8L * 1024 * 1024) continue;
                byte[] data = DexParser.readAll(zf.getInputStream(e));
                String text;
                if (AxmlParser.looksLikeAxml(data)) {
                    try {
                        text = AxmlParser.decode(data);
                    } catch (Exception ex) {
                        continue;
                    }
                } else {
                    text = new String(data, "UTF-8");
                }
                String low = text.toLowerCase(Locale.US);
                int first = low.indexOf(qLow);
                if (first < 0) continue;
                int count = 0;
                int pos = 0;
                while ((pos = low.indexOf(qLow, pos)) >= 0) {
                    count++;
                    pos += Math.max(1, qLow.length());
                    if (count > 999) break;
                }
                Match m = new Match();
                m.entryName = name;
                m.occurrences = count;
                m.snippet = snippet(text, first, q.length());
                out.add(m);
            }
        } finally {
            zf.close();
        }
        // DEX strings
        if (dexStrings != null && out.size() < cap
                && (cancel == null || !cancel.cancelled())) {
            int count = 0;
            String firstHit = null;
            for (String s : dexStrings) {
                if (s != null && s.toLowerCase(Locale.US).contains(qLow)) {
                    count++;
                    if (firstHit == null) firstHit = s;
                }
            }
            if (count > 0) {
                Match m = new Match();
                m.entryName = "نصوص DEX";
                m.occurrences = count;
                m.snippet = firstHit.length() > 160
                        ? firstHit.substring(0, 160) + "…" : firstHit;
                out.add(m);
            }
        }
        return out;
    }

    public static String snippet(String text, int index, int matchLen) {
        int start = Math.max(0, index - 60);
        int end = Math.min(text.length(), index + matchLen + 60);
        String s = text.substring(start, end).replaceAll("\\s+", " ").trim();
        return (start > 0 ? "…" : "") + s + (end < text.length() ? "…" : "");
    }

    /** Classic hex dump: offset, hex bytes, ascii. Capped lines. */
    public static String hexDump(byte[] data, int maxBytes) {
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(data.length, maxBytes);
        for (int off = 0; off < limit; off += 16) {
            sb.append(String.format(Locale.US, "%08x  ", off));
            StringBuilder ascii = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                if (off + i < limit) {
                    int b = data[off + i] & 0xff;
                    sb.append(String.format(Locale.US, "%02x ", b));
                    ascii.append(b >= 32 && b < 127 ? (char) b : '.');
                } else {
                    sb.append("   ");
                    ascii.append(' ');
                }
                if (i == 7) sb.append(' ');
            }
            sb.append(" |").append(ascii).append("|\n");
        }
        if (data.length > limit) {
            sb.append("… (يعرض أول ").append(limit).append(" من ")
                    .append(data.length).append(" بايت)\n");
        }
        return sb.toString();
    }

    /** Finds a text or hex pattern ("de ad be ef" / "deadbeef") in bytes. */
    public static int findInBytes(byte[] data, String query) {
        if (data == null || query == null || query.trim().length() == 0) return -1;
        String q = query.trim();
        String hex = q.replaceAll("[\\s:,-]", "");
        if (hex.length() >= 4 && hex.length() % 2 == 0
                && hex.matches("[0-9a-fA-F]+")) {
            byte[] needle = new byte[hex.length() / 2];
            for (int i = 0; i < needle.length; i++) {
                needle[i] = (byte) Integer.parseInt(
                        hex.substring(i * 2, i * 2 + 2), 16);
            }
            return indexOf(data, needle);
        }
        try {
            return indexOf(data, q.getBytes("UTF-8"));
        } catch (Exception e) {
            return -1;
        }
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        if (needle.length == 0) return -1;
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
