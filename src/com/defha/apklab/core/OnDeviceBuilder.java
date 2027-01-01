package com.defha.apklab.core;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import dalvik.system.DexClassLoader;

/**
 * On-device APK build pipeline for imported Java source projects:
 * aapt2 (bundled arm64 binary) resources -> ECJ compile -> D8 dex ->
 * package -> sign with the user's in-app key. Library JAR/AAR files
 * from the downloads section join the classpath; AAR resources are
 * compiled and linked too. Kotlin/Gradle full builds are NOT claimed.
 */
public final class OnDeviceBuilder {
    private OnDeviceBuilder() {}

    public interface Log {
        void line(String s);
    }

    public static final class BuildException extends Exception {
        public final String stage;
        public BuildException(String stage, String detail) {
            super(detail);
            this.stage = stage;
        }
    }

    public static final class Tools {
        public File aapt2;       // bundled native binary (nativeLibraryDir)
        public File d8Dex;       // bundled dexed D8 (assets, extracted)
        public File ecjJar;      // downloaded
        public File androidJar;  // downloaded
        public File workDir;     // cache for dexed ECJ etc.
    }

    private static String readText(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        try {
            byte[] data = new byte[(int) Math.min(f.length(), 1024 * 1024)];
            int n = 0, r;
            while (n < data.length
                    && (r = in.read(data, n, data.length - n)) > 0) n += r;
            return new String(data, 0, n, Charset.forName("UTF-8"));
        } finally {
            in.close();
        }
    }

    private static String attr(String xml, String name) {
        Matcher m = Pattern.compile(name + "\\s*=\\s*\"([^\"]+)\"").matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    private static int intAttr(String xml, String name, int def) {
        String v = attr(xml, name);
        if (v == null) return def;
        try {
            return Integer.parseInt(v.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return def;
        }
    }

    private static void runProcess(Log log, String stage, List<String> cmd)
            throws BuildException {
        log.line("▶ " + stage);
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    p.getInputStream(), Charset.forName("UTF-8")));
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                out.append(line).append('\n');
                if (out.length() > 60000) break;
            }
            int code = p.waitFor();
            if (code != 0) {
                throw new BuildException(stage,
                        "فشلت مرحلة «" + stage + "» (رمز " + code + "):\n"
                                + out.toString().trim());
            }
            if (out.length() > 0) log.line(out.toString().trim());
        } catch (BuildException e) {
            throw e;
        } catch (Exception e) {
            throw new BuildException(stage,
                    "تعذّر تشغيل «" + stage + "»: " + e.getMessage());
        }
    }

    /** Run a dexed tool's main() in-process via DexClassLoader. */
    private static void runDexTool(Context ctx, File dexFile, String mainClass,
                                   String[] args, String stage, Log log)
            throws BuildException {
        log.line("▶ " + stage);
        File opt = new File(ctx.getCacheDir(), "dexopt");
        opt.mkdirs();
        try {
            DexClassLoader cl = new DexClassLoader(
                    dexFile.getAbsolutePath(), opt.getAbsolutePath(), null,
                    OnDeviceBuilder.class.getClassLoader());
            Class<?> cls = Class.forName(mainClass, true, cl);
            Method main = cls.getMethod("main", String[].class);
            main.invoke(null, (Object) args);
        } catch (Exception e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            StringWriter sw = new StringWriter();
            cause.printStackTrace(new PrintWriter(sw));
            throw new BuildException(stage, "فشلت مرحلة «" + stage + "»:\n"
                    + cause + "\n" + sw.toString());
        }
    }

    /** Dex ECJ once (with bundled D8) and cache it. */
    private static File ecjDex(Context ctx, Tools t, Log log)
            throws BuildException {
        File out = new File(t.workDir, "ecj-dex.zip");
        if (out.exists() && out.length() > 0) return out;
        t.workDir.mkdirs();
        runDexTool(ctx, t.d8Dex, "com.android.tools.r8.D8",
                new String[]{"--min-api", "26", "--output",
                        out.getAbsolutePath(), t.ecjJar.getAbsolutePath()},
                "تجهيز مترجم Java (مرة واحدة)", log);
        if (!out.exists()) {
            throw new BuildException("تجهيز مترجم Java",
                    "لم يُنتج ملف المترجم");
        }
        return out;
    }

    public static File build(Context ctx, File projectRoot, Tools t,
                             List<File> libraryFiles,
                             PrivateKey key, X509Certificate cert,
                             Log log) throws BuildException {
        File manifest = SourceProjects.findManifest(projectRoot);
        if (manifest == null) {
            throw new BuildException("فحص المشروع",
                    "لا يوجد AndroidManifest.xml — ذا مو مشروع أندرويد قابل للبناء هنا");
        }
        File moduleDir = manifest.getParentFile();
        // app/src/main/AndroidManifest.xml -> module is two levels up
        if ("main".equals(moduleDir.getName())
                && moduleDir.getParentFile() != null
                && "src".equals(moduleDir.getParentFile().getName())) {
            moduleDir = moduleDir.getParentFile().getParentFile();
        }
        String manifestXml;
        try {
            manifestXml = readText(manifest);
        } catch (IOException e) {
            throw new BuildException("فحص المشروع", "تعذّرت قراءة المانيفست");
        }
        String pkg = attr(manifestXml, "package");
        if (pkg == null) {
            // Gradle projects may declare namespace in build.gradle
            pkg = findNamespace(projectRoot);
        }
        if (pkg == null) {
            throw new BuildException("فحص المشروع",
                    "لا توجد حزمة (package/namespace) في المشروع");
        }
        int minSdk = intAttr(manifestXml, "android:minSdkVersion", 26);
        int targetSdk = intAttr(manifestXml, "android:targetSdkVersion", 34);
        log.line("المشروع: " + pkg + " • minSdk " + minSdk
                + " • targetSdk " + targetSdk);

        File buildDir = new File(projectRoot, "build-output");
        File work = new File(buildDir, "work");
        SourceProjects.deleteRecursively(work);
        work.mkdirs();

        // ---- collect sources / resources / assets ----
        List<File> javaDirs = new ArrayList<File>();
        for (String cand : new String[]{"src/main/java", "src", "java"}) {
            File d = new File(moduleDir, cand);
            if (d.isDirectory()) { javaDirs.add(d); break; }
        }
        if (javaDirs.isEmpty()) {
            for (File d : SourceProjects.findDirs(projectRoot, "java")) {
                javaDirs.add(d);
                break;
            }
        }
        List<String> javaFiles = new ArrayList<String>();
        for (File d : javaDirs) collectJava(d, javaFiles);
        boolean hasKotlin = false;
        for (String rel : SourceProjects.tree(projectRoot)) {
            if (rel.endsWith(".kt")) { hasKotlin = true; break; }
        }
        if (javaFiles.isEmpty()) {
            throw new BuildException("فحص المشروع", hasKotlin
                    ? "المشروع Kotlin فقط — بناء Kotlin على الهاتف مؤجل، خط Java هو المدعوم الآن"
                    : "لا توجد ملفات Java في المشروع");
        }
        if (hasKotlin) {
            log.line("تنبيه: فيه ملفات Kotlin ستُتجاهل — البناء Java فقط الآن");
        }
        File resDir = null;
        for (String cand : new String[]{"src/main/res", "res"}) {
            File d = new File(moduleDir, cand);
            if (d.isDirectory()) { resDir = d; break; }
        }
        File assetsDir = null;
        for (String cand : new String[]{"src/main/assets", "assets"}) {
            File d = new File(moduleDir, cand);
            if (d.isDirectory()) { assetsDir = d; break; }
        }

        // ---- libraries: project libs/ + downloaded chosen ----
        List<File> jars = new ArrayList<File>();
        List<File> aars = new ArrayList<File>();
        List<File> allLibs = new ArrayList<File>();
        File projLibs = new File(projectRoot, "libs");
        if (projLibs.isDirectory()) {
            File[] kids = projLibs.listFiles();
            if (kids != null) for (File k : kids) allLibs.add(k);
        }
        if (libraryFiles != null) allLibs.addAll(libraryFiles);
        for (File f : allLibs) {
            String n = f.getName().toLowerCase();
            if (n.endsWith(".jar")) jars.add(f);
            else if (n.endsWith(".aar")) aars.add(f);
        }
        if (!allLibs.isEmpty()) {
            log.line("مكتبات: " + jars.size() + " JAR و" + aars.size() + " AAR");
        }

        // ---- AAR extraction ----
        // Deterministic library order (by file name) so resource
        // priority never depends on filesystem listing order.
        java.util.Collections.sort(aars, new java.util.Comparator<File>() {
            public int compare(File a, File b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        List<String> extraPackages = new ArrayList<String>();
        List<File> flatZips = new ArrayList<File>();
        List<File> aarResDirs = new ArrayList<File>();
        try {
            int ai = 0;
            for (File aar : aars) {
                File dir = new File(work, "aar" + (ai++));
                dir.mkdirs();
                SourceProjects.extractSafely(new FileInputStream(aar), dir);
                File classes = new File(dir, "classes.jar");
                if (classes.exists()) jars.add(classes);
                File nestedLibs = new File(dir, "libs");
                if (nestedLibs.isDirectory()) {
                    File[] kids = nestedLibs.listFiles();
                    if (kids != null) for (File k : kids) {
                        if (k.getName().toLowerCase().endsWith(".jar")) {
                            jars.add(k);
                        }
                    }
                }
                File aarManifest = new File(dir, "AndroidManifest.xml");
                if (aarManifest.exists()) {
                    String ap = attr(readText(aarManifest), "package");
                    if (ap != null && !ap.equals(pkg)
                            && !extraPackages.contains(ap)) {
                        extraPackages.add(ap);
                    }
                }
                File aarRes = new File(dir, "res");
                if (aarRes.isDirectory()) aarResDirs.add(aarRes);
            }
        } catch (Exception e) {
            throw new BuildException("فك مكتبة AAR", String.valueOf(e));
        }

        // ---- resources: merge app + AAR res with priority ----
        // Compiling each AAR separately makes aapt2 link fail on
        // duplicate values (e.g. styleable/SearchView defined by two
        // libraries). Merge first: app wins, then libraries in order,
        // one deterministic definition per resource.
        File genDir = new File(work, "gen");
        genDir.mkdirs();
        File unsigned = new File(work, "unsigned.apk");
        if (resDir != null || !aarResDirs.isEmpty()) {
            List<File> priority = new ArrayList<File>();
            if (resDir != null) priority.add(resDir);
            priority.addAll(aarResDirs);
            File mergedRes = new File(work, "merged-res");
            try {
                ResMerger.Result mr = ResMerger.merge(priority, mergedRes);
                log.line("دمج الموارد: " + mr.valuesKept + " قيمة و"
                        + mr.filesCopied + " ملفًا، وأُسقط "
                        + mr.duplicatesDropped + " تعريف مكرر");
            } catch (Exception e) {
                throw new BuildException("دمج موارد المكتبات",
                        String.valueOf(e));
            }
            File flat = new File(work, "res.zip");
            List<String> cmd = new ArrayList<String>();
            cmd.add(t.aapt2.getAbsolutePath());
            cmd.add("compile");
            cmd.add("--dir");
            cmd.add(mergedRes.getAbsolutePath());
            cmd.add("-o");
            cmd.add(flat.getAbsolutePath());
            runProcess(log, "تجميع الموارد (aapt2)", cmd);
            flatZips.add(flat);
        }
        {
            List<String> cmd = new ArrayList<String>();
            cmd.add(t.aapt2.getAbsolutePath());
            cmd.add("link");
            cmd.add("-o");
            cmd.add(unsigned.getAbsolutePath());
            cmd.add("-I");
            cmd.add(t.androidJar.getAbsolutePath());
            cmd.add("--manifest");
            cmd.add(manifest.getAbsolutePath());
            cmd.add("--java");
            cmd.add(genDir.getAbsolutePath());
            cmd.add("--min-sdk-version");
            cmd.add(String.valueOf(minSdk));
            cmd.add("--target-sdk-version");
            cmd.add(String.valueOf(targetSdk));
            if (!extraPackages.isEmpty()) {
                cmd.add("--extra-packages");
                StringBuilder sb = new StringBuilder();
                for (String p : extraPackages) {
                    if (sb.length() > 0) sb.append(':');
                    sb.append(p);
                }
                cmd.add(sb.toString());
            }
            if (assetsDir != null) {
                cmd.add("-A");
                cmd.add(assetsDir.getAbsolutePath());
            }
            for (File f : flatZips) cmd.add(f.getAbsolutePath());
            runProcess(log, "ربط الموارد والحزم (aapt2 link)", cmd);
        }

        // ---- compile Java with ECJ ----
        List<String> genJava = new ArrayList<String>();
        collectJava(genDir, genJava);
        javaFiles.addAll(genJava);
        File classesDir = new File(work, "classes");
        classesDir.mkdirs();
        StringBuilder cp = new StringBuilder(t.androidJar.getAbsolutePath());
        for (File j : jars) cp.append(':').append(j.getAbsolutePath());
        List<String> ecjArgs = new ArrayList<String>();
        ecjArgs.add("-encoding");
        ecjArgs.add("UTF-8");
        ecjArgs.add("-source");
        ecjArgs.add("8");
        ecjArgs.add("-target");
        ecjArgs.add("8");
        ecjArgs.add("-bootclasspath");
        ecjArgs.add(t.androidJar.getAbsolutePath());
        ecjArgs.add("-classpath");
        ecjArgs.add(cp.toString());
        ecjArgs.add("-d");
        ecjArgs.add(classesDir.getAbsolutePath());
        ecjArgs.add("-proceedOnError");
        ecjArgs.addAll(javaFiles);
        File ecjDex = ecjDex(ctx, t, log);
        // ECJ batch Main returns exit code via System.exit in some
        // versions; use its compile() API reflectively instead.
        log.line("▶ ترجمة Java (ECJ) — " + javaFiles.size() + " ملفًا");
        String ecjLog = runEcj(ctx, ecjDex, ecjArgs);
        if (ecjLog != null && ecjLog.trim().length() > 0) {
            log.line(ecjLog.trim());
        }
        List<String> classFiles = new ArrayList<String>();
        collectExt(classesDir, ".class", classFiles);
        if (classFiles.isEmpty()) {
            throw new BuildException("ترجمة Java (ECJ)",
                    "لم تُنتج أي كلاسات — راجع أخطاء الترجمة في السجل:\n"
                            + (ecjLog == null ? "" : ecjLog));
        }
        if (ecjLog != null && ecjLog.contains("ERROR")) {
            throw new BuildException("ترجمة Java (ECJ)",
                    "أخطاء ترجمة:\n" + ecjLog);
        }

        // ---- dex with D8 ----
        File dexDir = new File(work, "dex");
        dexDir.mkdirs();
        List<String> d8Args = new ArrayList<String>();
        d8Args.add("--lib");
        d8Args.add(t.androidJar.getAbsolutePath());
        d8Args.add("--min-api");
        d8Args.add(String.valueOf(minSdk));
        d8Args.add("--output");
        d8Args.add(dexDir.getAbsolutePath());
        d8Args.addAll(classFiles);
        for (File j : jars) d8Args.add(j.getAbsolutePath());
        runDexTool(ctx, t.d8Dex, "com.android.tools.r8.D8",
                d8Args.toArray(new String[0]), "تحويل Dex (D8)", log);

        // ---- package dex into APK ----
        log.line("▶ حزم APK");
        File withDex = new File(work, "with-dex.apk");
        try {
            copyZipAdding(unsigned, withDex, dexDir);
        } catch (IOException e) {
            throw new BuildException("حزم APK", String.valueOf(e));
        }

        // ---- sign ----
        log.line("▶ التوقيع بمفتاحك داخل التطبيق");
        File out = new File(buildDir, pkg + ".apk");
        try {
            Signing.sign(withDex, out, key, cert);
        } catch (Exception e) {
            throw new BuildException("التوقيع", String.valueOf(e));
        }
        log.line("✓ تم البناء: " + out.getAbsolutePath()
                + " (" + out.length() + " بايت)");
        return out;
    }

    private static String runEcj(Context ctx, File ecjDex,
                                 List<String> args) throws BuildException {
        File opt = new File(ctx.getCacheDir(), "dexopt");
        opt.mkdirs();
        try {
            DexClassLoader cl = new DexClassLoader(
                    ecjDex.getAbsolutePath(), opt.getAbsolutePath(), null,
                    OnDeviceBuilder.class.getClassLoader());
            Class<?> main = Class.forName(
                    "org.eclipse.jdt.internal.compiler.batch.Main", true, cl);
            StringWriter outW = new StringWriter();
            StringWriter errW = new StringWriter();
            Object instance = main.getConstructor(
                    PrintWriter.class, PrintWriter.class, boolean.class)
                    .newInstance(new PrintWriter(outW),
                            new PrintWriter(errW), false);
            Method compile = main.getMethod("compile", String[].class);
            compile.invoke(instance,
                    (Object) args.toArray(new String[0]));
            return outW.toString() + errW.toString();
        } catch (Exception e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new BuildException("ترجمة Java (ECJ)",
                    "تعذّر تشغيل المترجم: " + cause);
        }
    }

    private static String findNamespace(File root) {
        for (String rel : SourceProjects.tree(root)) {
            if (rel.endsWith("build.gradle") || rel.endsWith("build.gradle.kts")) {
                try {
                    String text = readText(new File(root, rel));
                    Matcher m = Pattern.compile(
                            "namespace\\s*=?\\s*[\"']([^\"']+)[\"']").matcher(text);
                    if (m.find()) return m.group(1);
                    m = Pattern.compile(
                            "applicationId\\s*=?\\s*[\"']([^\"']+)[\"']").matcher(text);
                    if (m.find()) return m.group(1);
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private static void collectJava(File dir, List<String> out) {
        collectExt(dir, ".java", out);
    }

    private static void collectExt(File dir, String ext, List<String> out) {
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) collectExt(k, ext, out);
            else if (k.getName().endsWith(ext)) out.add(k.getAbsolutePath());
        }
    }

    private static void copyZipAdding(File src, File dst, File dexDir)
            throws IOException {
        ZipInputStream zin = new ZipInputStream(new FileInputStream(src));
        ZipOutputStream zout = new ZipOutputStream(new FileOutputStream(dst));
        byte[] buf = new byte[65536];
        try {
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                ZipEntry ne = new ZipEntry(e.getName());
                if (e.getMethod() == ZipEntry.STORED) {
                    ne.setMethod(ZipEntry.STORED);
                    ne.setSize(e.getSize());
                    ne.setCompressedSize(e.getCompressedSize());
                    ne.setCrc(e.getCrc());
                }
                zout.putNextEntry(ne);
                int r;
                while ((r = zin.read(buf)) > 0) zout.write(buf, 0, r);
                zout.closeEntry();
            }
            File[] dexes = dexDir.listFiles();
            if (dexes != null) {
                for (File d : dexes) {
                    if (!d.getName().endsWith(".dex")) continue;
                    zout.putNextEntry(new ZipEntry(d.getName()));
                    InputStream in = new FileInputStream(d);
                    try {
                        int r;
                        while ((r = in.read(buf)) > 0) zout.write(buf, 0, r);
                    } finally {
                        in.close();
                    }
                    zout.closeEntry();
                }
            }
        } finally {
            zin.close();
            zout.close();
        }
    }
}
