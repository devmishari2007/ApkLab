package com.defha.apklab.core;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Library & build-tool downloads: official sources only, size and
 * SHA-256 shown before the tap, resumable download, persistent
 * storage. Nothing downloads automatically.
 */
public final class LibCatalog {
    private LibCatalog() {}

    public static final class Entry {
        public String id;
        public String name;
        public String version;
        public String fileName;
        public String url;
        public long size;          // bytes, 0 = unknown
        public String sha256;      // null = verify by computing only
        public String source;      // human-readable official source
        public String kind;        // مكتبة / أداة بناء
        /** Entry inside a downloaded zip to extract (android.jar). */
        public String zipEntry;
        public String extractedName;

        Entry(String id, String name, String version, String fileName,
              String url, long size, String sha256, String source,
              String kind) {
            this.id = id; this.name = name; this.version = version;
            this.fileName = fileName; this.url = url; this.size = size;
            this.sha256 = sha256; this.source = source; this.kind = kind;
        }
    }

    private static final String MC = "https://repo1.maven.org/maven2";
    private static final String GM = "https://dl.google.com/dl/android/maven2";

    public static List<Entry> catalog() {
        List<Entry> out = new ArrayList<Entry>();
        // ---- build tools (on-device APK building) ----
        Entry ecj = new Entry("ecj", "مترجم Java (ECJ)", "3.38.0",
                "ecj-3.38.0.jar",
                MC + "/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar",
                3285717L,
                "97c566b120009c203a2fc8b291f4a9adbc171cf1ccb70f06f6b4e1828c00ce8e",
                "Maven Central الرسمي", "أداة بناء");
        out.add(ecj);
        Entry platform = new Entry("android-jar", "android.jar (منصة 34)",
                "34", "platform-34.zip",
                "https://dl.google.com/android/repository/platform-34-ext7_r03.zip",
                63180081L,
                "16fdb74c55e59ae3ef52def135aec713508467bd56d7dabcd8c9be31fa8b20f3",
                "Google الرسمي (dl.google.com)", "أداة بناء");
        platform.zipEntry = "android-34/android.jar";
        platform.extractedName = "android.jar";
        out.add(platform);
        // ---- libraries ApkLab itself uses ----
        out.add(new Entry("apksig", "apksig (توقيع APK)", "8.7.3",
                "apksig-8.7.3.jar",
                GM + "/com/android/tools/build/apksig/8.7.3/apksig-8.7.3.jar",
                506969L,
                "c070ed1394629d74641aa0906f60b2ffa1ee77e6366a1f93437f59717b1aeb89",
                "Google Maven الرسمي", "مكتبة"));
        out.add(new Entry("smali", "smali", "2.5.2", "smali-2.5.2.jar",
                MC + "/org/smali/smali/2.5.2/smali-2.5.2.jar", 300080L,
                "136c5c4653d6531bd7b6f10f35f8691cb96432e727d30b4d5579826ee01e9419",
                "Maven Central الرسمي", "مكتبة"));
        out.add(new Entry("baksmali", "baksmali", "2.5.2",
                "baksmali-2.5.2.jar",
                MC + "/org/smali/baksmali/2.5.2/baksmali-2.5.2.jar", 123309L,
                "1ed236266d7dc4907aade0b19a34f77efac25342b63c8ace52e579039941b389",
                "Maven Central الرسمي", "مكتبة"));
        out.add(new Entry("dexlib2", "dexlib2", "2.5.2", "dexlib2-2.5.2.jar",
                MC + "/org/smali/dexlib2/2.5.2/dexlib2-2.5.2.jar", 1103473L,
                "5a5c8982d8bd7d6e3bb1a0713049e3c78b719ec32b20f6b619885cec30a0dd61",
                "Maven Central الرسمي", "مكتبة"));
        out.add(new Entry("guava", "Guava (Android)", "27.0.1",
                "guava-27.0.1-android.jar",
                MC + "/com/google/guava/guava/27.0.1-android/guava-27.0.1-android.jar",
                2603999L,
                "caf0955aed29a1e6d149f85cfb625a89161b5cf88e0e246552b7ffa358204e28",
                "Maven Central الرسمي", "مكتبة"));
        out.add(new Entry("protobuf", "protobuf-javalite", "4.26.1",
                "protobuf-javalite-4.26.1.jar",
                MC + "/com/google/protobuf/protobuf-javalite/4.26.1/protobuf-javalite-4.26.1.jar",
                713994L,
                "ae83d2b063988c4565462845269472ddc817117506b6e467a2c3222c96636829",
                "Maven Central الرسمي", "مكتبة"));
        // ---- common Android libraries ----
        out.add(new Entry("gson", "Gson", "2.11.0", "gson-2.11.0.jar",
                MC + "/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar",
                298435L,
                "57928d6e5a6edeb2abd3770a8f95ba44dce45f3b23b7a9dc2b309c581552a78b",
                "Maven Central الرسمي", "مكتبة"));
        out.add(new Entry("okhttp", "OkHttp", "4.12.0", "okhttp-4.12.0.jar",
                MC + "/com/squareup/okhttp3/okhttp/4.12.0/okhttp-4.12.0.jar",
                789531L,
                "b1050081b14bb7a3a7e55a4d3ef01b5dcfabc453b4573a4fc019767191d5f4e0",
                "Maven Central الرسمي", "مكتبة"));
        out.add(new Entry("okio", "Okio (JVM)", "3.6.0", "okio-jvm-3.6.0.jar",
                MC + "/com/squareup/okio/okio-jvm/3.6.0/okio-jvm-3.6.0.jar",
                359580L,
                "67543f0736fc422ae927ed0e504b98bc5e269fda0d3500579337cb713da28412",
                "Maven Central الرسمي", "مكتبة"));
        out.add(new Entry("appcompat", "AndroidX AppCompat", "1.7.0",
                "appcompat-1.7.0.aar",
                GM + "/androidx/appcompat/appcompat/1.7.0/appcompat-1.7.0.aar",
                1148962L,
                "67189713b30a3fab6971713cc5fab1cb7f022bcf648a257563715c91d719d584",
                "Google Maven الرسمي", "مكتبة"));
        out.add(new Entry("material", "Material Components", "1.12.0",
                "material-1.12.0.aar",
                GM + "/com/google/android/material/material/1.12.0/material-1.12.0.aar",
                2323473L,
                "4a672941b626b9ab91ae893ed22598ea53ad69125c858c0a59fa9b90daa5cb08",
                "Google Maven الرسمي", "مكتبة"));
        out.add(new Entry("recyclerview", "AndroidX RecyclerView", "1.3.2",
                "recyclerview-1.3.2.aar",
                GM + "/androidx/recyclerview/recyclerview/1.3.2/recyclerview-1.3.2.aar",
                409423L,
                "005cf51510493a24fa48baae1a455a5258515391351a71717dd33cba95211966",
                "Google Maven الرسمي", "مكتبة"));
        return out;
    }

    public static Entry byId(String id) {
        for (Entry e : catalog()) if (e.id.equals(id)) return e;
        return null;
    }

    /** Validate a user-pasted direct link. Returns Entry or throws. */
    public static Entry customEntry(String url) throws IOException {
        if (url == null) throw new IOException("الصق رابطًا مباشرًا أولًا");
        String u = url.trim();
        if (!u.startsWith("https://") && !u.startsWith("http://")) {
            throw new IOException("الرابط يجب أن يبدأ بـ https://");
        }
        String path = u;
        int q = path.indexOf('?');
        if (q > 0) path = path.substring(0, q);
        String file = path.substring(path.lastIndexOf('/') + 1);
        if (file.length() == 0 || file.indexOf('.') < 0) {
            throw new IOException("الرابط لا ينتهي باسم ملف واضح");
        }
        String lower = file.toLowerCase();
        if (!(lower.endsWith(".jar") || lower.endsWith(".aar")
                || lower.endsWith(".zip"))) {
            throw new IOException("المسموح: مكتبات JAR أو AAR أو ZIP فقط");
        }
        file = file.replaceAll("[^A-Za-z0-9._-]", "_");
        Entry e = new Entry("custom-" + file, file, "رابطك", file, u, 0,
                null, "رابط مباشر ألصقته أنت", "مكتبة");
        return e;
    }

    public interface Progress {
        void onProgress(long done, long total);
    }

    public static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        InputStream in = new BufferedInputStream(new FileInputStream(f));
        try {
            byte[] buf = new byte[65536];
            int r;
            while ((r = in.read(buf)) > 0) md.update(buf, 0, r);
        } finally {
            in.close();
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    /**
     * Resumable download into dir. Keeps a .part file on failure so the
     * next tap resumes. Verifies SHA-256 when the catalog knows it.
     * Returns the final usable file (extracted entry when zipEntry set).
     */
    public static File download(Entry e, File dir, Progress progress)
            throws Exception {
        if (!dir.exists()) dir.mkdirs();
        File target = new File(dir, e.fileName);
        File usable = e.extractedName != null
                ? new File(dir, e.extractedName) : target;
        if (usable.exists() && usable.length() > 0
                && e.zipEntry == null
                && (e.sha256 == null || e.sha256.equals(sha256(usable)))) {
            return usable;
        }
        if (e.zipEntry != null && usable.exists() && usable.length() > 0) {
            return usable;
        }
        File part = new File(dir, e.fileName + ".part");
        long have = part.exists() ? part.length() : 0;
        HttpURLConnection conn = (HttpURLConnection)
                new URL(e.url).openConnection();
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
        conn.setInstanceFollowRedirects(true);
        if (have > 0) conn.setRequestProperty("Range", "bytes=" + have + "-");
        int code = conn.getResponseCode();
        boolean append = have > 0 && code == 206;
        if (code != 200 && code != 206) {
            throw new IOException("رفض الخادم التنزيل (HTTP " + code + ") من "
                    + e.source);
        }
        long total = e.size > 0 ? e.size
                : (conn.getContentLengthLong() > 0
                        ? have + conn.getContentLengthLong() : 0);
        InputStream in = new BufferedInputStream(conn.getInputStream());
        OutputStream os = new BufferedOutputStream(
                new FileOutputStream(part, append));
        long done = append ? have : 0;
        try {
            byte[] buf = new byte[65536];
            int r;
            while ((r = in.read(buf)) > 0) {
                os.write(buf, 0, r);
                done += r;
                if (progress != null) progress.onProgress(done, total);
            }
        } finally {
            os.close();
            in.close();
            conn.disconnect();
        }
        if (e.sha256 != null && !e.sha256.equals(sha256(part))) {
            part.delete();
            throw new IOException("بصمة SHA-256 غير مطابقة لـ«" + e.name
                    + "» — حُذف الملف الفاسد، أعد التنزيل");
        }
        if (target.exists()) target.delete();
        if (!part.renameTo(target)) {
            SourceProjects.copyFile(part, target);
            part.delete();
        }
        if (e.zipEntry != null) {
            extractEntry(target, e.zipEntry, usable);
            target.delete();
            return usable;
        }
        return target;
    }

    private static void extractEntry(File zip, String entry, File out)
            throws IOException {
        ZipInputStream zin = new ZipInputStream(new BufferedInputStream(
                new FileInputStream(zip)));
        try {
            ZipEntry ze;
            while ((ze = zin.getNextEntry()) != null) {
                if (entry.equals(ze.getName())) {
                    OutputStream os = new BufferedOutputStream(
                            new FileOutputStream(out));
                    try {
                        byte[] buf = new byte[65536];
                        int r;
                        while ((r = zin.read(buf)) > 0) os.write(buf, 0, r);
                    } finally {
                        os.close();
                    }
                    return;
                }
            }
        } finally {
            zin.close();
        }
        throw new IOException("لم نجد " + entry + " داخل الحزمة المنزّلة");
    }

    /** Downloaded usable file for an entry, or null. */
    public static File downloadedFile(Entry e, File dir) {
        File f = new File(dir,
                e.extractedName != null ? e.extractedName : e.fileName);
        return f.exists() && f.length() > 0 ? f : null;
    }
}
