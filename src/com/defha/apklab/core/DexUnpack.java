package com.defha.apklab.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * MT-style professional dex unpack (v1.7): disassemble a classes*.dex
 * into a browsable folder tree (package folders → .smali per class) in
 * project private storage, search it, export/import as zip, and
 * reassemble edited smali back into a dex. Plus dex info/validation.
 * Plain Java 8, no Android APIs.
 */
public final class DexUnpack {
    private DexUnpack() {}

    public interface Progress {
        /** return false to cancel */
        boolean onProgress(int done, int total, String current);
    }

    public static final class Result {
        public int classes;
        public long bytes;
        public boolean cancelled;
        public File root;
    }

    public static final class Info {
        public int version;
        public long size;
        public int strings;
        public int types;
        public int protos;
        public int fields;
        public int methods;
        public int classes;
        public boolean headerOk;
        public String describe(String entryName) {
            StringBuilder sb = new StringBuilder();
            sb.append(entryName).append("\n");
            sb.append("إصدار dex: ").append(version)
                    .append(" • الحجم: ").append(size).append(" بايت\n");
            sb.append("كلاسات: ").append(classes)
                    .append(" • دوال: ").append(methods)
                    .append(" • حقول: ").append(fields).append("\n");
            sb.append("نصوص: ").append(strings)
                    .append(" • أنواع: ").append(types)
                    .append(" • نماذج دوال (proto): ").append(protos)
                    .append("\n");
            sb.append("الترويسة: ").append(headerOk ? "سليمة ✓" : "مشكوك فيها ✗");
            return sb.toString();
        }
    }

    /** Header-level dex info (counts from the dex header). */
    public static Info info(byte[] dex) {
        Info i = new Info();
        i.size = dex != null ? dex.length : 0;
        if (dex == null || dex.length < 112) return i;
        i.headerOk = dex[0] == 'd' && dex[1] == 'e' && dex[2] == 'x'
                && dex[3] == '\n';
        if (i.headerOk && dex.length >= 8) {
            i.version = (dex[4] - '0') * 100 + (dex[5] - '0') * 10
                    + (dex[6] - '0');
        }
        i.strings = u32(dex, 56);
        i.types = u32(dex, 64);
        i.protos = u32(dex, 72);
        i.fields = u32(dex, 80);
        i.methods = u32(dex, 88);
        i.classes = u32(dex, 96);
        return i;
    }

    private static int u32(byte[] d, int off) {
        if (off + 4 > d.length) return 0;
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8)
                | ((d[off + 2] & 0xff) << 16) | ((d[off + 3] & 0xff) << 24);
    }

    /** Descriptor Lcom/example/Foo$Bar; -> com/example/Foo$Bar.smali */
    public static String pathForDescriptor(String descriptor) {
        String d = descriptor;
        if (d.startsWith("L")) d = d.substring(1);
        if (d.endsWith(";")) d = d.substring(0, d.length() - 1);
        return sanitizePath(d) + ".smali";
    }

    private static String sanitizePath(String p) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '/' || c == '_'
                    || c == '$' || c == '-' || c == '.') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        String out = sb.toString().replace("..", "_");
        while (out.startsWith("/")) out = out.substring(1);
        return out.length() == 0 ? "Unknown" : out;
    }

    /**
     * Unpack dex into outDir (created/cleaned by caller decision: this
     * method writes into it, creating folders). Progress + cancel.
     */
    public static Result unpack(final byte[] dex, final File outDir,
            final Progress progress) throws Exception {
        final Result r = new Result();
        r.root = outDir;
        if (!outDir.exists()) outDir.mkdirs();
        final int total = SmaliTools.classCount(dex);
        final int[] done = {0};
        final boolean[] cancelled = {false};
        SmaliTools.disassembleEach(dex, new SmaliTools.ClassSink() {
            public boolean onClass(String descriptor, String smaliText)
                    throws Exception {
                String rel = pathForDescriptor(descriptor);
                File f = new File(outDir, rel);
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                byte[] bytes = smaliText.getBytes("UTF-8");
                FileOutputStream out = new FileOutputStream(f);
                out.write(bytes);
                out.close();
                done[0]++;
                r.classes = done[0];
                r.bytes += bytes.length;
                if (progress != null
                        && (done[0] % 25 == 0 || done[0] == total)) {
                    if (!progress.onProgress(done[0], total, rel)) {
                        cancelled[0] = true;
                        return false;
                    }
                }
                return true;
            }
        });
        r.cancelled = cancelled[0];
        return r;
    }

    /** Immediate children of a folder: dirs first, then .smali files. */
    public static List<File> listFolder(File dir) {
        List<File> dirs = new ArrayList<File>();
        List<File> files = new ArrayList<File>();
        File[] kids = dir != null ? dir.listFiles() : null;
        if (kids != null) {
            for (File k : kids) {
                if (k.isDirectory()) dirs.add(k);
                else files.add(k);
            }
        }
        Collections.sort(dirs);
        Collections.sort(files);
        dirs.addAll(files);
        return dirs;
    }

    public static int countSmali(File root) {
        int[] n = {0};
        countSmali(root, n);
        return n[0];
    }

    private static void countSmali(File f, int[] n) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) countSmali(k, n);
        } else if (f.getName().endsWith(".smali")) {
            n[0]++;
        }
    }

    public static long treeBytes(File root) {
        if (root == null || !root.exists()) return 0;
        if (!root.isDirectory()) return root.length();
        long sum = 0;
        File[] kids = root.listFiles();
        if (kids != null) for (File k : kids) sum += treeBytes(k);
        return sum;
    }

    public static final class Match {
        public String relPath;
        public String snippet;
    }

    /** Name + content search across the unpacked smali tree. */
    public static List<Match> search(File root, String query, int limit,
            boolean[] cancel) {
        List<Match> out = new ArrayList<Match>();
        if (root == null || query == null || query.trim().length() == 0) {
            return out;
        }
        searchRec(root, root, query.trim().toLowerCase(Locale.US),
                limit, cancel, out);
        return out;
    }

    private static void searchRec(File root, File f, String q, int limit,
            boolean[] cancel, List<Match> out) {
        if (out.size() >= limit || (cancel != null && cancel[0])) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) {
                java.util.Arrays.sort(kids);
                for (File k : kids) {
                    searchRec(root, k, q, limit, cancel, out);
                    if (out.size() >= limit) return;
                }
            }
            return;
        }
        if (!f.getName().endsWith(".smali")) return;
        String rel = relPath(root, f);
        if (rel.toLowerCase(Locale.US).contains(q)) {
            Match m = new Match();
            m.relPath = rel;
            m.snippet = "مطابقة في الاسم";
            out.add(m);
            return;
        }
        if (f.length() > 2 * 1024 * 1024) return;
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    new FileInputStream(f), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                if (line.toLowerCase(Locale.US).contains(q)) {
                    Match m = new Match();
                    m.relPath = rel;
                    String s = line.trim();
                    m.snippet = s.length() > 120
                            ? s.substring(0, 120) + "…" : s;
                    out.add(m);
                    break;
                }
            }
            br.close();
        } catch (Exception ignored) {}
    }

    public static String relPath(File root, File f) {
        String rp = root.getAbsolutePath();
        String fp = f.getAbsolutePath();
        if (fp.startsWith(rp)) {
            String rel = fp.substring(rp.length());
            while (rel.startsWith("/") || rel.startsWith("\\")) {
                rel = rel.substring(1);
            }
            return rel.replace('\\', '/');
        }
        return f.getName();
    }

    public static String readText(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        try {
            return new String(DexParser.readAll(in), "UTF-8");
        } finally {
            in.close();
        }
    }

    public static void writeText(File f, String text) throws IOException {
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        out.write(text.getBytes("UTF-8"));
        out.close();
    }

    /** Export unpacked tree as zip bytes. */
    public static byte[] exportZip(File root) throws IOException {
        java.io.ByteArrayOutputStream bos =
                new java.io.ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);
        exportRec(root, root, zos);
        zos.close();
        return bos.toByteArray();
    }

    private static void exportRec(File root, File f, ZipOutputStream zos)
            throws IOException {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) {
                java.util.Arrays.sort(kids);
                for (File k : kids) exportRec(root, k, zos);
            }
            return;
        }
        ZipEntry ze = new ZipEntry(relPath(root, f));
        ze.setTime(0);
        zos.putNextEntry(ze);
        InputStream in = new FileInputStream(f);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) zos.write(buf, 0, n);
        in.close();
        zos.closeEntry();
    }

    /** Import an edited smali zip into outDir; returns file count. */
    public static int importZip(InputStream zipIn, File outDir)
            throws IOException {
        if (!outDir.exists()) outDir.mkdirs();
        String base = outDir.getCanonicalPath();
        int count = 0;
        ZipInputStream zis = new ZipInputStream(zipIn);
        ZipEntry ze;
        while ((ze = zis.getNextEntry()) != null) {
            String name = ze.getName().replace('\\', '/');
            if (ze.isDirectory() || !name.endsWith(".smali")) continue;
            // strip a leading wrapper folder like classes/ if present
            File dest = new File(outDir, sanitizePath(name));
            if (!dest.getCanonicalPath().startsWith(base)) continue;
            File parent = dest.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            FileOutputStream out = new FileOutputStream(dest);
            byte[] buf = new byte[65536];
            int n;
            while ((n = zis.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            count++;
        }
        zis.close();
        return count;
    }

    /**
     * Reassemble the whole unpacked tree into a fresh dex.
     * Progress per file; cancel via progress returning false.
     */
    public static byte[] reassemble(File root, int api, Progress progress)
            throws Exception {
        List<File> files = new ArrayList<File>();
        collectSmali(root, files);
        Collections.sort(files);
        if (files.isEmpty()) {
            throw new IOException("لا ملفات .smali في المجلد المفكوك");
        }
        List<String> texts = new ArrayList<String>();
        int done = 0;
        for (File f : files) {
            texts.add(readText(f));
            done++;
            if (progress != null && done % 50 == 0) {
                if (!progress.onProgress(done, files.size(),
                        relPath(root, f))) {
                    throw new IOException("أُلغي التجميع");
                }
            }
        }
        return SmaliTools.assembleMany(texts, api);
    }

    private static void collectSmali(File f, List<File> out) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) collectSmali(k, out);
        } else if (f.getName().endsWith(".smali")) {
            out.add(f);
        }
    }

    /** Arabic validation report; never throws. */
    public static String validateReport(String entryName, byte[] dex) {
        StringBuilder sb = new StringBuilder();
        Info i = info(dex);
        sb.append(i.describe(entryName)).append("\n\n");
        if (!i.headerOk) {
            sb.append("✗ الترويسة غير صالحة — الملف ليس dex سليمًا.");
            return sb.toString();
        }
        try {
            int classes = SmaliTools.classCount(dex);
            sb.append("✓ dexlib2 قرأ الملف: ").append(classes)
                    .append(" كلاسًا معرّفًا.\n");
            if (classes != i.classes) {
                sb.append("⚠ عدد كلاسات الترويسة (").append(i.classes)
                        .append(") يختلف عن المقروء (").append(classes)
                        .append(").\n");
            }
            // round-trip a sample class through smali
            final String[] sample = {null};
            SmaliTools.disassembleEach(dex, new SmaliTools.ClassSink() {
                public boolean onClass(String d, String t) {
                    sample[0] = t;
                    return false;
                }
            });
            if (sample[0] != null) {
                byte[] one = SmaliTools.assembleMany(
                        Collections.singletonList(sample[0]),
                        SmaliTools.apiLevel(dex));
                sb.append("✓ فكّ وتجميع كلاس عيّنة نجح (")
                        .append(one.length).append(" بايت).\n");
            }
            sb.append("الخلاصة: dex قابل للقراءة والتحرير بأدواتنا.");
        } catch (Exception e) {
            sb.append("✗ فشل التحقق: ").append(e.getMessage());
        }
        return sb.toString();
    }

    /** String table of a dex (from DexParser), capped. */
    public static List<String> stringTable(byte[] dex, int limit) {
        List<String> out = new ArrayList<String>();
        try {
            DexParser.Result r = DexParser.parseDexBytes(dex);
            for (String s : r.strings) {
                out.add(s);
                if (out.size() >= limit) break;
            }
        } catch (Exception ignored) {}
        return out;
    }
}
