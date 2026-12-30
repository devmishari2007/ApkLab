package com.defha.apklab.core;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/**
 * Offline LLM model catalog + manual downloader.
 * Download NEVER starts automatically: only download() called from an
 * explicit user tap. Supports resume (HTTP Range), cancel, progress,
 * exact-size verification. Models are MediaPipe .task bundles (Qwen2.5,
 * Apache-2.0) from litert-community on Hugging Face.
 */
public final class OfflineModel {
    private OfflineModel() {}

    public static final class Model {
        public final String id;
        public final String name;
        public final String description;
        public final String url;
        public final String fileName;
        public final long sizeBytes;
        public final int maxTokens;

        Model(String id, String name, String description, String url,
              String fileName, long sizeBytes, int maxTokens) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.url = url;
            this.fileName = fileName;
            this.sizeBytes = sizeBytes;
            this.maxTokens = maxTokens;
        }
    }

    // Sizes verified with HEAD requests against Hugging Face on 2026-12-15.
    public static final Model QWEN_05B = new Model(
            "qwen2.5-0.5b",
            "Qwen2.5 0.5B (سريع)",
            "الأصغر والأسرع — مناسب للجوالات الضعيفة، عربي وكود بمستوى أساسي",
            "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/"
                    + "Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
            "qwen2.5-0.5b.task",
            546660344L,
            1280);

    public static final Model QWEN_15B = new Model(
            "qwen2.5-1.5b",
            "Qwen2.5 1.5B (أذكى)",
            "أذكى بالعربي والكود، لكنه أكبر وأبطأ ويحتاج ذاكرة أكثر",
            "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/"
                    + "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.task",
            "qwen2.5-1.5b.task",
            1598556720L,
            4096);

    public static final Model[] MODELS = {QWEN_05B, QWEN_15B};

    public static Model byId(String id) {
        for (Model m : MODELS) if (m.id.equals(id)) return m;
        return QWEN_05B;
    }

    public static File modelFile(File modelsDir, Model model) {
        return new File(modelsDir, model.fileName);
    }

    public static File partFile(File modelsDir, Model model) {
        return new File(modelsDir, model.fileName + ".part");
    }

    /** Ready only when the full verified file is present. */
    public static boolean isReady(File modelsDir, Model model) {
        File f = modelFile(modelsDir, model);
        return f.exists() && f.length() == model.sizeBytes;
    }

    public static long downloadedBytes(File modelsDir, Model model) {
        if (isReady(modelsDir, model)) return model.sizeBytes;
        File part = partFile(modelsDir, model);
        return part.exists() ? part.length() : 0;
    }

    public interface Progress {
        void onProgress(long downloaded, long total);
    }

    public static final class Cancelled extends IOException {
        public Cancelled() { super("أُلغي التنزيل"); }
    }

    /**
     * Downloads (or resumes) the model. Explicit user action only.
     * @param cancelledFlag single-element array; set [0]=true to cancel.
     */
    public static void download(Model model, File modelsDir,
                                Progress progress,
                                boolean[] cancelledFlag) throws IOException {
        if (!modelsDir.exists() && !modelsDir.mkdirs()) {
            throw new IOException("تعذّر إنشاء مجلد النماذج");
        }
        File part = partFile(modelsDir, model);
        File dest = modelFile(modelsDir, model);
        if (isReady(modelsDir, model)) return;
        long existing = part.exists() ? part.length() : 0;
        if (existing > model.sizeBytes) {
            part.delete();
            existing = 0;
        }
        HttpURLConnection conn = open(model.url, existing);
        int code = conn.getResponseCode();
        boolean append = false;
        if (existing > 0 && code == HttpURLConnection.HTTP_PARTIAL) {
            append = true;
        } else if (code == HttpURLConnection.HTTP_OK) {
            existing = 0;
            append = false;
        } else {
            conn.disconnect();
            throw new IOException("فشل التنزيل: رد الخادم " + code
                    + ". تأكد من الاتصال وجرّب مرة ثانية — التنزيل يستأنف من حيث وقف.");
        }
        InputStream in = conn.getInputStream();
        FileOutputStream out = new FileOutputStream(part, append);
        try {
            byte[] buf = new byte[262144];
            long total = existing;
            long lastReport = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                if (cancelledFlag != null && cancelledFlag[0]) {
                    throw new Cancelled();
                }
                out.write(buf, 0, n);
                total += n;
                long now = System.currentTimeMillis();
                if (progress != null && now - lastReport > 300) {
                    lastReport = now;
                    progress.onProgress(total, model.sizeBytes);
                }
            }
            out.flush();
            if (progress != null) progress.onProgress(total, model.sizeBytes);
        } finally {
            try { out.close(); } catch (Exception ignored) {}
            try { in.close(); } catch (Exception ignored) {}
            conn.disconnect();
        }
        long got = part.length();
        if (got != model.sizeBytes) {
            throw new IOException("التنزيل لم يكتمل: وصل " + got + " من "
                    + model.sizeBytes + " بايت. اضغط «استئناف التنزيل» ليكمل من حيث وقف.");
        }
        if (dest.exists()) dest.delete();
        if (!part.renameTo(dest)) {
            throw new IOException("اكتمل التنزيل لكن تعذّر حفظ النموذج في مكانه");
        }
    }

    private static HttpURLConnection open(String url, long rangeFrom)
            throws IOException {
        String current = url;
        for (int hop = 0; hop < 6; hop++) {
            HttpURLConnection conn =
                    (HttpURLConnection) new URL(current).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(60000);
            conn.setRequestProperty("User-Agent", "ApkLab/1.4 Android");
            if (rangeFrom > 0) {
                conn.setRequestProperty("Range", "bytes=" + rangeFrom + "-");
            }
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303
                    || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null) throw new IOException("إعادة توجيه بلا عنوان");
                current = new URL(new URL(current), loc).toString();
                continue;
            }
            return conn;
        }
        throw new IOException("إعادة توجيه كثيرة أثناء التنزيل");
    }

    public static void delete(File modelsDir, Model model) {
        File f = modelFile(modelsDir, model);
        if (f.exists()) f.delete();
        File part = partFile(modelsDir, model);
        if (part.exists()) part.delete();
    }

    /** True on arm64 devices (the bundled MediaPipe engine is arm64-v8a). */
    public static boolean isArm64(String[] supportedAbis) {
        if (supportedAbis == null) return false;
        for (String abi : supportedAbis) {
            if ("arm64-v8a".equals(abi)) return true;
        }
        return false;
    }

    /**
     * Builds the offline prompt: system + recent history + chips + question,
     * capped to a character budget that fits the model's token window.
     * Plain conversation text; the .task prompt template wraps it.
     */
    public static String buildPrompt(String system,
                                     List<GeminiClient.Msg> history,
                                     String question, int maxChars) {
        StringBuilder sb = new StringBuilder();
        sb.append("أنت مساعد هندسة وبرمجة أندرويد داخل تطبيق «مختبر APK». "
                + "أجب بالعربية الواضحة وباختصار عملي.\n");
        if (system != null && system.trim().length() > 0) {
            String sys = system.trim();
            // keep the tail (project summary + chips) if too long
            int sysBudget = Math.max(400, maxChars / 3);
            if (sys.length() > sysBudget) {
                sys = sys.substring(sys.length() - sysBudget);
            }
            sb.append(sys).append('\n');
        }
        if (history != null) {
            int from = Math.max(0, history.size() - 6);
            for (int i = from; i < history.size(); i++) {
                GeminiClient.Msg m = history.get(i);
                if (m.text == null) continue;
                String text = m.text.length() > 600
                        ? m.text.substring(0, 600) + "…" : m.text;
                sb.append("user".equals(m.role) ? "المستخدم: " : "المساعد: ")
                        .append(text).append('\n');
            }
        }
        sb.append("المستخدم: ").append(question == null ? "" : question)
                .append("\nالمساعد:");
        String prompt = sb.toString();
        if (prompt.length() > maxChars) {
            // keep head instruction + tail (latest context/question)
            int head = 200;
            prompt = prompt.substring(0, head) + "\n…\n"
                    + prompt.substring(prompt.length() - (maxChars - head - 3));
        }
        return prompt;
    }

    public static int promptBudgetChars(Model model) {
        // Arabic ~2 chars/token; leave room for the reply.
        return model.maxTokens <= 1280 ? 2200 : 7000;
    }
}
