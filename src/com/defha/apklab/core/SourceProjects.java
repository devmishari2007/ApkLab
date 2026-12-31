package com.defha.apklab.core;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Imported source projects (ZIP): safe extraction, tree, type
 * detection, export. Pure Java so it is JVM-testable. Limits guard
 * against zip-slip, absolute paths and decompression bombs.
 */
public final class SourceProjects {
    private SourceProjects() {}

    public static final int MAX_ENTRIES = 20000;
    public static final long MAX_TOTAL_BYTES = 512L * 1024 * 1024;
    public static final long MAX_ENTRY_BYTES = 128L * 1024 * 1024;

    public static final class Project {
        public String id;
        public String name;
        public File dir;
        public String type;
        public int fileCount;
        public long totalBytes;
        public List<String> buildFiles = new ArrayList<String>();
    }

    /** Reject zip-slip / absolute / drive paths. Returns clean rel path or null. */
    public static String safeRelPath(String name) {
        if (name == null) return null;
        String n = name.replace('\\', '/').trim();
        if (n.length() == 0 || n.startsWith("/")) return null;
        if (n.length() > 1 && n.charAt(1) == ':') return null;
        StringBuilder out = new StringBuilder();
        for (String part : n.split("/")) {
            if (part.length() == 0 || ".".equals(part)) continue;
            if ("..".equals(part)) return null;
            if (out.length() > 0) out.append('/');
            out.append(part);
        }
        return out.length() == 0 ? null : out.toString();
    }

    /** Extract a ZIP stream into destDir with hard limits. */
    public static int extractSafely(InputStream in, File destDir)
            throws IOException {
        if (!destDir.exists() && !destDir.mkdirs()) {
            throw new IOException("تعذّر إنشاء مجلد المشروع");
        }
        String root = destDir.getCanonicalPath();
        ZipInputStream zin = new ZipInputStream(new BufferedInputStream(in));
        byte[] buf = new byte[65536];
        int entries = 0;
        long total = 0;
        ZipEntry e;
        while ((e = zin.getNextEntry()) != null) {
            entries++;
            if (entries > MAX_ENTRIES) {
                throw new IOException("الملف فيه أكثر من " + MAX_ENTRIES
                        + " عنصرًا — أوقفنا الفك حمايةً للجهاز");
            }
            String rel = safeRelPath(e.getName());
            if (rel == null) {
                throw new IOException("مسار غير آمن داخل ZIP: " + e.getName());
            }
            File target = new File(destDir, rel);
            if (!target.getCanonicalPath().startsWith(root + File.separator)
                    && !target.getCanonicalPath().equals(root)) {
                throw new IOException("مسار يخرج من مجلد المشروع: " + e.getName());
            }
            if (e.isDirectory()) {
                target.mkdirs();
                continue;
            }
            File parent = target.getParentFile();
            if (parent != null) parent.mkdirs();
            long entryBytes = 0;
            OutputStream os = new BufferedOutputStream(
                    new FileOutputStream(target));
            try {
                int r;
                while ((r = zin.read(buf)) > 0) {
                    entryBytes += r;
                    total += r;
                    if (entryBytes > MAX_ENTRY_BYTES) {
                        throw new IOException("ملف واحد أكبر من الحد: " + rel);
                    }
                    if (total > MAX_TOTAL_BYTES) {
                        throw new IOException("حجم الفك الكلي أكبر من الحد الآمن");
                    }
                    os.write(buf, 0, r);
                }
            } finally {
                os.close();
            }
        }
        zin.close();
        if (entries == 0) throw new IOException("ملف ZIP فارغ أو غير صالح");
        return entries;
    }

    /** If the zip had one top folder, that folder is the project root. */
    public static File projectRoot(File dir) {
        File[] kids = dir.listFiles();
        if (kids != null && kids.length == 1 && kids[0].isDirectory()) {
            return kids[0];
        }
        return dir;
    }

    public static Project describe(File dir, String name) {
        Project p = new Project();
        p.dir = dir;
        p.id = dir.getName();
        p.name = name;
        List<File> files = new ArrayList<File>();
        collect(dir, files, 0);
        p.fileCount = files.size();
        long total = 0;
        boolean manifest = false, gradle = false, java = false, kotlin = false;
        for (File f : files) {
            total += f.length();
            String rel = relPath(dir, f);
            String base = f.getName();
            if ("AndroidManifest.xml".equals(base)) manifest = true;
            if (base.endsWith(".gradle") || base.endsWith(".gradle.kts")
                    || "settings.gradle".equals(base)
                    || "gradlew".equals(base)) {
                gradle = true;
                p.buildFiles.add(rel);
            }
            if ("AndroidManifest.xml".equals(base) || "build.sh".equals(base)
                    || "pom.xml".equals(base)) {
                if (!p.buildFiles.contains(rel)) p.buildFiles.add(rel);
            }
            if (base.endsWith(".java")) java = true;
            if (base.endsWith(".kt")) kotlin = true;
        }
        p.totalBytes = total;
        if (manifest && gradle) p.type = "Android (Gradle)";
        else if (manifest) p.type = "Android";
        else if (gradle) p.type = "Gradle";
        else if (kotlin) p.type = "Kotlin";
        else if (java) p.type = "Java";
        else p.type = "مشروع عام";
        Collections.sort(p.buildFiles);
        return p;
    }

    public static String relPath(File root, File f) {
        String r = root.getAbsolutePath();
        String p = f.getAbsolutePath();
        if (p.startsWith(r + File.separator)) {
            return p.substring(r.length() + 1).replace(File.separatorChar, '/');
        }
        return f.getName();
    }

    private static void collect(File dir, List<File> out, int depth) {
        if (depth > 24 || out.size() > MAX_ENTRIES) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) collect(k, out, depth + 1);
            else out.add(k);
        }
    }

    /** Sorted relative paths of every file (tree view / search). */
    public static List<String> tree(File root) {
        List<File> files = new ArrayList<File>();
        collect(root, files, 0);
        List<String> rels = new ArrayList<String>();
        for (File f : files) rels.add(relPath(root, f));
        Collections.sort(rels);
        return rels;
    }

    public static List<String> search(File root, String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<String> out = new ArrayList<String>();
        for (String rel : tree(root)) {
            if (q.length() == 0 || rel.toLowerCase().contains(q)) out.add(rel);
        }
        return out;
    }

    public static boolean isTextFile(String name) {
        String n = name.toLowerCase();
        String[] ext = {".java", ".kt", ".kts", ".xml", ".gradle", ".properties",
                ".json", ".md", ".txt", ".sh", ".pro", ".cfg", ".yml", ".yaml",
                ".toml", ".html", ".css", ".js", ".smali", ".gitignore"};
        for (String e : ext) if (n.endsWith(e)) return true;
        return n.endsWith("gradlew") || n.indexOf('.') < 0;
    }

    /** Export the (possibly edited) project back to a ZIP stream. */
    public static void exportZip(File root, OutputStream out)
            throws IOException {
        ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(out));
        byte[] buf = new byte[65536];
        for (String rel : tree(root)) {
            File f = new File(root, rel);
            z.putNextEntry(new ZipEntry(rel));
            InputStream in = new BufferedInputStream(new FileInputStream(f));
            try {
                int r;
                while ((r = in.read(buf)) > 0) z.write(buf, 0, r);
            } finally {
                in.close();
            }
            z.closeEntry();
        }
        z.finish();
        z.flush();
    }

    public static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursively(k);
        }
        f.delete();
    }

    public static void copyFile(File src, File dst) throws IOException {
        File parent = dst.getParentFile();
        if (parent != null) parent.mkdirs();
        InputStream in = new BufferedInputStream(new FileInputStream(src));
        OutputStream os = new BufferedOutputStream(new FileOutputStream(dst));
        try {
            byte[] buf = new byte[65536];
            int r;
            while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
        } finally {
            in.close();
            os.close();
        }
    }

    /** Find AndroidManifest.xml (shallowest) or null. */
    public static File findManifest(File root) {
        File best = null;
        int bestDepth = Integer.MAX_VALUE;
        for (String rel : tree(root)) {
            if (rel.endsWith("AndroidManifest.xml")) {
                int depth = rel.split("/").length;
                if (depth < bestDepth) {
                    bestDepth = depth;
                    best = new File(root, rel);
                }
            }
        }
        return best;
    }

    public static List<File> findDirs(File root, String name) {
        List<File> out = new ArrayList<File>();
        findDirs(root, name, out, 0);
        Collections.sort(out, new Comparator<File>() {
            public int compare(File a, File b) {
                return a.getAbsolutePath().length()
                        - b.getAbsolutePath().length();
            }
        });
        return out;
    }

    private static void findDirs(File dir, String name, List<File> out,
                                 int depth) {
        if (depth > 12) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (!k.isDirectory()) continue;
            if (name.equals(k.getName())) out.add(k);
            findDirs(k, name, out, depth + 1);
        }
    }
}
