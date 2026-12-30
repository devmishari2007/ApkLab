package com.defha.apklab;

import android.content.Context;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession;
import com.google.mediapipe.tasks.genai.llminference.ProgressListener;
import com.defha.apklab.core.OfflineModel;
import java.io.File;

/**
 * Real on-device LLM inference via Google MediaPipe LLM Inference
 * (tasks-genai, Apache-2.0), arm64-v8a native engine bundled in the APK.
 * The model file itself is downloaded manually by the user into
 * app-private storage; nothing runs until then. Streaming + cancel.
 */
public final class OfflineEngine {
    private static OfflineEngine instance;

    private LlmInference engine;
    private String loadedModelId;
    private LlmInferenceSession session;
    private volatile boolean generating;

    private OfflineEngine() {}

    public static synchronized OfflineEngine get() {
        if (instance == null) instance = new OfflineEngine();
        return instance;
    }

    public interface Listener {
        void onPartial(String partialText);
        void onDone(String fullText);
        void onError(String arabicMessage);
    }

    public synchronized boolean isGenerating() {
        return generating;
    }

    public void cancel() {
        LlmInferenceSession s = session;
        if (s != null) {
            try { s.cancelGenerateResponseAsync(); } catch (Exception ignored) {}
        }
    }

    /**
     * Generates a reply on the calling (background) thread, streaming
     * partials to the listener. Blocks until done/cancelled/error.
     */
    public void generate(Context ctx, OfflineModel.Model model, File modelFile,
                         String prompt, Listener listener) {
        generating = true;
        try {
            ensureLoaded(ctx, model, modelFile);
            LlmInferenceSession.LlmInferenceSessionOptions opts =
                    LlmInferenceSession.LlmInferenceSessionOptions.builder()
                            .setTopK(40)
                            .setTopP(0.95f)
                            .setTemperature(0.7f)
                            .build();
            session = LlmInferenceSession.createFromOptions(engine, opts);
            session.addQueryChunk(prompt);
            final StringBuilder full = new StringBuilder();
            ListenableFuture<String> future =
                    session.generateResponseAsync(new ProgressListener<String>() {
                        public void run(String partial, boolean done) {
                            if (partial != null && partial.length() > 0) {
                                full.append(partial);
                                listener.onPartial(full.toString());
                            }
                        }
                    });
            String result = future.get();
            String text = result != null && result.trim().length() > 0
                    ? result : full.toString();
            listener.onDone(text.trim());
        } catch (Throwable t) {
            listener.onError(arabicError(t));
        } finally {
            generating = false;
            if (session != null) {
                try { session.close(); } catch (Exception ignored) {}
                session = null;
            }
        }
    }

    private synchronized void ensureLoaded(Context ctx, OfflineModel.Model model,
                                           File modelFile) {
        if (engine != null && model.id.equals(loadedModelId)) return;
        if (engine != null) {
            try { engine.close(); } catch (Exception ignored) {}
            engine = null;
            loadedModelId = null;
        }
        LlmInference.LlmInferenceOptions opts =
                LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(modelFile.getAbsolutePath())
                        .setMaxTokens(model.maxTokens)
                        .setMaxTopK(40)
                        .setPreferredBackend(LlmInference.Backend.CPU)
                        .build();
        engine = LlmInference.createFromOptions(ctx.getApplicationContext(), opts);
        loadedModelId = model.id;
    }

    public synchronized void release() {
        cancel();
        if (engine != null) {
            try { engine.close(); } catch (Exception ignored) {}
            engine = null;
            loadedModelId = null;
        }
    }

    static String arabicError(Throwable t) {
        String msg = t.getMessage();
        String name = t.getClass().getSimpleName();
        String low = (msg == null ? "" : msg).toLowerCase(java.util.Locale.US);
        if (t instanceof OutOfMemoryError || low.contains("out of memory")
                || low.contains("bad_alloc") || low.contains("memory")) {
            return "ذاكرة الجهاز لم تكفِ لتشغيل النموذج. جرّب النموذج الأصغر "
                    + "Qwen2.5 0.5B من الإعدادات، وأغلق التطبيقات الأخرى.";
        }
        if (low.contains("cancel")) {
            return "أُوقف التوليد.";
        }
        return "فشل تشغيل النموذج الأوفلاين (" + name
                + (msg != null && msg.length() > 0 ? ": " + msg : "")
                + "). تأكد أن التنزيل اكتمل، أو احذف النموذج ونزّله من جديد، "
                + "أو جرّب الحجم الآخر.";
    }
}
