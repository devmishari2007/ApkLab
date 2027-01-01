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
        // ---- AndroidX transitive deps (AppCompat/Material builds) ----
        // Without these, linking AppCompat+Material resources fails on
        // attrs owned by DrawerLayout/CardView/ConstraintLayout etc.
        addGm(out, "core", "AndroidX Core", "1.13.1", "core-1.13.1.aar",
                "/androidx/core/core/1.13.1/core-1.13.1.aar", 1270406L,
                "2c27de199535675005553066597a4b20fa1eea7c228ab4ef6b32b5fe39ca1f59");
        addGm(out, "drawerlayout", "AndroidX DrawerLayout", "1.2.0",
                "drawerlayout-1.2.0.aar",
                "/androidx/drawerlayout/drawerlayout/1.2.0/drawerlayout-1.2.0.aar",
                34912L, "f4ba16c51d5182497fe128e298af930f0ec6bd5497c7440a4c67042d15dd7702");
        addGm(out, "cardview", "AndroidX CardView", "1.0.0",
                "cardview-1.0.0.aar",
                "/androidx/cardview/cardview/1.0.0/cardview-1.0.0.aar",
                22527L, "1193c04c22a3d6b5946dae9f4e8c59d6adde6a71b6bd5d87fb99d82dda1afec7");
        addGm(out, "coordinatorlayout", "AndroidX CoordinatorLayout", "1.2.0",
                "coordinatorlayout-1.2.0.aar",
                "/androidx/coordinatorlayout/coordinatorlayout/1.2.0/coordinatorlayout-1.2.0.aar",
                43965L, "779408b1aa330cd4a7adf1b2e85fd289c30e7edd2e8e42847b7d06589af715fa");
        addGm(out, "constraintlayout", "AndroidX ConstraintLayout", "2.1.4",
                "constraintlayout-2.1.4.aar",
                "/androidx/constraintlayout/constraintlayout/2.1.4/constraintlayout-2.1.4.aar",
                476596L, "0df714c0b51e54710ebf746eb469d333176bbb3cb29f80775dc3ca4eb3162512");
        addGm(out, "customview", "AndroidX CustomView", "1.1.0",
                "customview-1.1.0.aar",
                "/androidx/customview/customview/1.1.0/customview-1.1.0.aar",
                33346L, "01f76ab043770a97b054046f9815717b82ce0355c02967d16c61981359dc189a");
        addGm(out, "viewpager2", "AndroidX ViewPager2", "1.0.0",
                "viewpager2-1.0.0.aar",
                "/androidx/viewpager2/viewpager2/1.0.0/viewpager2-1.0.0.aar",
                61552L, "e95c0031d4cc247cd48196c6287e58d2cee54d9c79b85afea7c90920330275af");
        addGm(out, "viewpager", "AndroidX ViewPager", "1.0.0",
                "viewpager-1.0.0.aar",
                "/androidx/viewpager/viewpager/1.0.0/viewpager-1.0.0.aar",
                53513L, "147af4e14a1984010d8f155e5e19d781f03c1d70dfed02a8e0d18428b8fc8682");
        addGm(out, "fragment", "AndroidX Fragment", "1.6.2",
                "fragment-1.6.2.aar",
                "/androidx/fragment/fragment/1.6.2/fragment-1.6.2.aar",
                354022L, "df7ba73f377dbd7ccd28b112afd08d28b60ec2c6bc91ec658609c845442ace08");
        addGm(out, "activity", "AndroidX Activity", "1.9.0",
                "activity-1.9.0.aar",
                "/androidx/activity/activity/1.9.0/activity-1.9.0.aar",
                214105L, "46fc8e842d9a4e030dfd9e108c3bc08310f922bd7421f29f67dcaaa4adac3764");
        addGm(out, "savedstate", "AndroidX SavedState", "1.2.1",
                "savedstate-1.2.1.aar",
                "/androidx/savedstate/savedstate/1.2.1/savedstate-1.2.1.aar",
                20217L, "21a7d4bcf6bdb94ad7b9283801529300b4fbb8808ca4f191e0cdce6fd8e4705a");
        addGm(out, "emoji2", "AndroidX Emoji2", "1.3.0",
                "emoji2-1.3.0.aar",
                "/androidx/emoji2/emoji2/1.3.0/emoji2-1.3.0.aar",
                143474L, "2bf23818b23a996ddaa1b5fd5bb32129daff6bbb2dce15166e2fccdd2010b1a5");
        addGm(out, "transition", "AndroidX Transition", "1.5.0",
                "transition-1.5.0.aar",
                "/androidx/transition/transition/1.5.0/transition-1.5.0.aar",
                181561L, "0aa66a0ea406d25a1091f96a3b753b4b12e44fdc43b91ec52c17831e9c31f54b");
        addGm(out, "vectordrawable", "AndroidX VectorDrawable", "1.1.0",
                "vectordrawable-1.1.0.aar",
                "/androidx/vectordrawable/vectordrawable/1.1.0/vectordrawable-1.1.0.aar",
                33236L, "46fd633ac01b49b7fcabc263bf098c5a8b9e9a69774d234edcca04fb02df8e26");
        addGm(out, "vectordrawable-animated",
                "AndroidX VectorDrawable Animated", "1.1.0",
                "vectordrawable-animated-1.1.0.aar",
                "/androidx/vectordrawable/vectordrawable-animated/1.1.0/vectordrawable-animated-1.1.0.aar",
                34496L, "76da2c502371d9c38054df5e2b248d00da87809ed058f3363eae87ce5e2403f8");
        addGm(out, "interpolator", "AndroidX Interpolator", "1.0.0",
                "interpolator-1.0.0.aar",
                "/androidx/interpolator/interpolator/1.0.0/interpolator-1.0.0.aar",
                7669L, "33193135a64fe21fa2c35eec6688f1a76e512606c0fc83dc1b689e37add7732a");
        addGm(out, "cursoradapter", "AndroidX CursorAdapter", "1.0.0",
                "cursoradapter-1.0.0.aar",
                "/androidx/cursoradapter/cursoradapter/1.0.0/cursoradapter-1.0.0.aar",
                10591L, "a81c8fe78815fa47df5b749deb52727ad11f9397da58b16017f4eb2c11e28564");
        addGm(out, "versionedparcelable", "AndroidX VersionedParcelable",
                "1.1.1", "versionedparcelable-1.1.1.aar",
                "/androidx/versionedparcelable/versionedparcelable/1.1.1/versionedparcelable-1.1.1.aar",
                31061L, "57e8d93260d18d5b9007c9eed3c64ad159de90c8609ebfc74a347cbd514535a4");
        addGm(out, "loader", "AndroidX Loader", "1.1.0",
                "loader-1.1.0.aar",
                "/androidx/loader/loader/1.1.0/loader-1.1.0.aar",
                30268L, "a83b597cd2409dc177f7f932f7c4082ef7b5508b69b6c4ba71607e75dbd99971");
        addGm(out, "lifecycle-runtime", "AndroidX Lifecycle Runtime", "2.8.0",
                "lifecycle-runtime-android-2.8.0.aar",
                "/androidx/lifecycle/lifecycle-runtime-android/2.8.0/lifecycle-runtime-android-2.8.0.aar",
                82071L, "6135c58fe129a784454115804df851f619bd8afaf15024f0099afe2de6be9332");
        addGm(out, "lifecycle-common", "AndroidX Lifecycle Common", "2.8.0",
                "lifecycle-common-2.8.0.jar",
                "/androidx/lifecycle/lifecycle-common/2.8.0/lifecycle-common-2.8.0.jar",
                8235L, "e26c6d7d04a490c6fdaa1415ac95797a7dcc7444be3f3ab3d9acad87dae4921c");
        addGm(out, "annotation", "AndroidX Annotation", "1.8.0",
                "annotation-1.8.0.jar",
                "/androidx/annotation/annotation/1.8.0/annotation-1.8.0.jar",
                8249L, "fe70ace6f942a5fc29045bb2fe25b4e77bdc742dc69f76ed65b39c3ae185888e");
        addGm(out, "collection", "AndroidX Collection", "1.4.2",
                "collection-1.4.2.jar",
                "/androidx/collection/collection/1.4.2/collection-1.4.2.jar",
                37629L, "28ccf80e14a1144710ab3af69fb7ca8037d938a07ee4dcdbc325b6c6c09c549c");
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

    private static void addGm(List<Entry> out, String id, String name,
            String version, String fileName, String path, long size,
            String sha256) {
        out.add(new Entry(id, name, version, fileName, GM + path, size,
                sha256, "Google Maven الرسمي", "مكتبة"));
    }

    /** Package state in the shared store. */
    public enum State { DOWNLOADED, MISSING, UPDATE }

    /**
     * DOWNLOADED: usable file present and (when known) hash matches.
     * UPDATE: a file is present but its hash differs from the catalog
     * (older/corrupt copy — re-download replaces it). MISSING: absent
     * (a .part file counts as missing but resumes).
     */
    public static State state(Entry e, File dir) {
        File f = downloadedFile(e, dir);
        if (f == null) return State.MISSING;
        if (e.zipEntry != null || e.sha256 == null) {
            return State.DOWNLOADED;
        }
        try {
            return e.sha256.equals(sha256(f))
                    ? State.DOWNLOADED : State.UPDATE;
        } catch (Exception ex) {
            return State.UPDATE;
        }
    }

    /** Total catalog download size in bytes (data cost, shown first). */
    public static long totalCatalogSize() {
        long total = 0;
        for (Entry e : catalog()) total += e.size;
        return total;
    }

    /** Bytes still to download for missing/update packages. */
    public static long missingSize(File dir) {
        long total = 0;
        for (Entry e : catalog()) {
            if (state(e, dir) != State.DOWNLOADED) {
                File part = new File(dir, e.fileName + ".part");
                long have = part.exists() ? part.length() : 0;
                total += Math.max(0, e.size - have);
            }
        }
        return total;
    }

    /** Bytes used by the shared store directory. */
    public static long storeUsedBytes(File dir) {
        long total = 0;
        File[] kids = dir.listFiles();
        if (kids != null) {
            for (File k : kids) if (k.isFile()) total += k.length();
        }
        return total;
    }
}
