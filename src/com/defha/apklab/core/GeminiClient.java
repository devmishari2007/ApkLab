package com.defha.apklab.core;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Gemini API client using the user's own API key (sent only to Google). */
public final class GeminiClient {
    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta";

    /** Stored preference value for «Default (تلقائي)». */
    public static final String DEFAULT_AUTO = "__default_auto__";
    /** The old hardcoded default; migrated to DEFAULT_AUTO on upgrade. */
    public static final String OLD_DEFAULT = "gemini-2.5-flash";
    public static final int MAX_ATTEMPTS = 5;

    private GeminiClient() {}

    public static final class Msg {
        public final String role; // "user" or "model"
        public final String text;
        public Msg(String role, String text) { this.role = role; this.text = text; }
    }

    /** A generation result plus which model actually produced it. */
    public static final class Result {
        public final String text;
        public final String modelUsed;
        /** First candidate tried; differs from modelUsed when fallback switched. */
        public final String firstTried;
        public Result(String text, String modelUsed, String firstTried) {
            this.text = text;
            this.modelUsed = modelUsed;
            this.firstTried = firstTried;
        }
        public boolean switched() {
            return firstTried != null && !firstTried.equals(modelUsed);
        }
    }

    /** HTTP error from Google, keeping the real message/status for display. */
    public static final class ApiException extends Exception {
        public final int code;
        public final String googleMessage;
        public final String googleStatus;
        public ApiException(int code, String body) {
            super(errorMessage(code, body));
            this.code = code;
            String[] parts = parseError(body);
            this.googleMessage = parts[0];
            this.googleStatus = parts[1];
        }
        public ApiException(int code, String body, String displayMessage) {
            super(displayMessage);
            this.code = code;
            String[] parts = parseError(body);
            this.googleMessage = parts[0];
            this.googleStatus = parts[1];
        }
    }

    // ---------- model selection ----------

    public static boolean isAuto(String stored) {
        return stored == null || stored.trim().length() == 0
                || DEFAULT_AUTO.equals(stored.trim());
    }

    /** Migration: empty or the old hardcoded default becomes Default-auto. */
    public static String migrateModelPref(String stored) {
        if (stored == null || stored.trim().length() == 0
                || OLD_DEFAULT.equals(stored.trim())) {
            return DEFAULT_AUTO;
        }
        return stored.trim();
    }

    /** True for gemini-3, gemini-3.5-flash-lite, gemini-4... and later. */
    public static boolean isGemini3Plus(String model) {
        if (model == null) return false;
        String m = model.trim().toLowerCase(Locale.US);
        if (m.startsWith("models/")) m = m.substring("models/".length());
        Matcher matcher = Pattern.compile("^gemini-(\\d+)").matcher(m);
        if (!matcher.find()) return false;
        try {
            return Integer.parseInt(matcher.group(1)) >= 3;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * thinkingConfig for a model generation, or null when unknown.
     * Gemini 3+: thinkingLevel minimal (Flash-Lite rejects
     * thinkingBudget=0 with HTTP 400). Gemini 2.5 and older:
     * thinkingBudget 0. Unknown families: send nothing.
     */
    public static JSONObject thinkingConfig(String model) throws Exception {
        if (model == null) return null;
        String m = model.trim().toLowerCase(Locale.US);
        if (m.startsWith("models/")) m = m.substring("models/".length());
        if (!m.startsWith("gemini-")) return null;
        if (isGemini3Plus(m)) {
            return new JSONObject().put("thinkingLevel", "minimal");
        }
        return new JSONObject().put("thinkingBudget", 0);
    }

    /** Payload variants: 0 preferred shape, 1 no thinkingConfig, 2 bare. */
    public static final int VARIANT_PREFERRED = 0;
    public static final int VARIANT_NO_THINKING = 1;
    public static final int VARIANT_BARE = 2;

    private static final String[] EXCLUDED = {
            "embedding", "embed", "imagen", "image", "veo", "tts", "audio",
            "live", "robotics", "computer-use", "computer_use", "aqa",
            "translate", "translation", "dialog", "native-audio"
    };

    public static boolean isTextGenerationModel(String name) {
        if (name == null) return false;
        String n = name.trim().toLowerCase(Locale.US);
        if (n.length() == 0) return false;
        for (String bad : EXCLUDED) if (n.contains(bad)) return false;
        return true;
    }

    private static final Pattern VERSION =
            Pattern.compile("gemini-(\\d+)(?:\\.(\\d+))?");

    /** Higher is better: newer version, flash > flash-lite > pro, stable > preview. */
    public static int modelScore(String name) {
        String n = name.trim().toLowerCase(Locale.US);
        int score = 0;
        Matcher m = VERSION.matcher(n);
        if (m.find()) {
            int major = Integer.parseInt(m.group(1));
            int minor = m.group(2) != null ? Integer.parseInt(m.group(2)) : 0;
            score += (major * 10 + minor) * 100;
        }
        if (n.contains("flash-lite") || n.contains("flash_lite")) {
            score += 200;
        } else if (n.contains("flash")) {
            score += 300;
        } else if (n.contains("pro")) {
            score += 100;
        } else {
            score += 50;
        }
        if (n.contains("preview") || n.contains("-exp") || n.contains("experimental")) {
            score -= 250;
        }
        if (n.matches(".*-\\d{3}$")) score -= 15; // dated snapshot, prefer alias
        if (n.contains("latest")) score += 5;
        if (n.startsWith("gemini")) score += 10;
        return score;
    }

    /** Filtered, best-first list of text-generation models. */
    public static List<String> rankModels(List<String> models) {
        List<String> out = new ArrayList<String>();
        if (models != null) {
            for (String m : models) {
                if (m == null) continue;
                String name = m.trim();
                if (name.startsWith("models/")) name = name.substring(7);
                if (isTextGenerationModel(name) && !out.contains(name)) out.add(name);
            }
        }
        Collections.sort(out, new Comparator<String>() {
            public int compare(String a, String b) {
                int d = modelScore(b) - modelScore(a);
                if (d != 0) return d;
                d = a.length() - b.length();
                return d != 0 ? d : a.compareTo(b);
            }
        });
        return out;
    }

    /**
     * Ordered candidates to try (max MAX_ATTEMPTS). Manual choice first,
     * then ranked fallbacks. Auto: ranked list with last-working first.
     */
    public static List<String> candidatesFor(String selected, List<String> available,
                                             String lastWorking) {
        List<String> ranked = rankModels(available);
        List<String> out = new ArrayList<String>();
        if (!isAuto(selected)) {
            String manual = selected.trim();
            if (manual.startsWith("models/")) manual = manual.substring(7);
            out.add(manual);
        } else if (lastWorking != null && ranked.contains(lastWorking.trim())) {
            out.add(lastWorking.trim());
        }
        for (String m : ranked) {
            if (!out.contains(m)) out.add(m);
            if (out.size() >= MAX_ATTEMPTS) break;
        }
        if (out.size() > MAX_ATTEMPTS) {
            out = new ArrayList<String>(out.subList(0, MAX_ATTEMPTS));
        }
        return out;
    }

    // ---------- connection / listing ----------

    /** Lists models. NOTE: proves the key is recognized, not that generation works. */
    public static List<String> checkConnection(String apiKey) throws Exception {
        return listModels(apiKey);
    }

    public static List<String> listModels(String apiKey) throws Exception {
        String body = request("GET", BASE + "/models?pageSize=200", apiKey, null);
        return parseModels(body);
    }

    /** Parses a models-list response; only generateContent-capable models. */
    public static List<String> parseModels(String body) throws Exception {
        JSONObject root = new JSONObject(body);
        JSONArray models = root.optJSONArray("models");
        List<String> out = new ArrayList<String>();
        if (models != null) {
            for (int i = 0; i < models.length(); i++) {
                JSONObject m = models.getJSONObject(i);
                String name = m.optString("name");
                if (name.startsWith("models/")) name = name.substring("models/".length());
                JSONArray methods = m.optJSONArray("supportedGenerationMethods");
                boolean canGenerate = methods == null;
                if (methods != null) {
                    for (int j = 0; j < methods.length(); j++) {
                        if ("generateContent".equals(methods.optString(j))) canGenerate = true;
                    }
                }
                if (canGenerate && name.length() > 0 && !out.contains(name)) out.add(name);
            }
        }
        return out;
    }

    // ---------- generation with fallback ----------

    /** Full check: tiny generation ping through the fallback chain. */
    public static Result ping(String apiKey, String selected, List<String> available,
                              String lastWorking) throws Exception {
        List<Msg> history = new ArrayList<Msg>();
        return generateChatWithFallback(apiKey, selected, available, lastWorking,
                null, history, "رد بكلمة واحدة فقط: جاهز");
    }

    public static Result generateChatWithFallback(String apiKey, String selected,
            List<String> available, String lastWorking, String systemPrompt,
            List<Msg> history, String prompt) throws Exception {
        List<String> avail = available;
        if (avail == null || avail.isEmpty()) {
            try {
                avail = listModels(apiKey);
            } catch (Exception e) {
                if (isAuto(selected)) throw e;
                avail = new ArrayList<String>();
            }
        }
        List<String> candidates = candidatesFor(selected, avail, lastWorking);
        if (candidates.isEmpty()) {
            throw new Exception("لا يوجد نموذج توليد نصي متاح لهذا المفتاح. "
                    + "افحص الاتصال من الإعدادات أو اختر نموذجًا يدويًا");
        }
        ApiException lastError = null;
        List<String> tried = new ArrayList<String>();
        for (String model : candidates) {
            tried.add(model);
            // Request shape depends on the model generation; on HTTP 400
            // strip thinkingConfig, then generationConfig, same model.
            for (int variant = VARIANT_PREFERRED; variant <= VARIANT_BARE; variant++) {
                try {
                    String payload = buildPayload(model, variant,
                            systemPrompt, history, prompt);
                    String body = request("POST",
                            BASE + "/models/" + model + ":generateContent",
                            apiKey, payload);
                    return new Result(parseReply(body), model, candidates.get(0));
                } catch (ApiException e) {
                    lastError = e;
                    if (e.code == 400 && variant < VARIANT_BARE) continue;
                    break;
                }
            }
            if (!shouldTryNextModel(lastError.code,
                    lastError.googleMessage + " " + lastError.googleStatus)
                    || tried.size() >= candidates.size()) {
                throw lastError;
            }
            // else: model unavailable/restricted — try the next candidate
        }
        String note = "\nجرّبنا النماذج: " + join(tried) + " وكلها رفضت الطلب.";
        throw new ApiException(lastError.code, "",
                lastError.getMessage() + note);
    }

    private static String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append("، ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    /** Single-model generation (kept for compatibility). */
    public static String generate(String apiKey, String model, String prompt) throws Exception {
        List<Msg> history = new ArrayList<Msg>();
        return generateChat(apiKey, model, null, history, prompt);
    }

    public static String generateChat(String apiKey, String model, String systemPrompt,
                                      List<Msg> history, String prompt) throws Exception {
        String m = model.trim();
        if (m.startsWith("models/")) m = m.substring("models/".length());
        ApiException lastError = null;
        for (int variant = VARIANT_PREFERRED; variant <= VARIANT_BARE; variant++) {
            try {
                String payload = buildPayload(m, variant, systemPrompt, history, prompt);
                String body = request("POST",
                        BASE + "/models/" + m + ":generateContent", apiKey, payload);
                return parseReply(body);
            } catch (ApiException e) {
                lastError = e;
                if (e.code != 400 || variant >= VARIANT_BARE) throw e;
            }
        }
        throw lastError;
    }

    /** Builds the generateContent JSON payload (system + history + prompt). */
    public static String buildPayload(String systemPrompt, List<Msg> history,
                                      String prompt) throws Exception {
        return buildPayload(null, VARIANT_BARE, systemPrompt, history, prompt);
    }

    /**
     * Payload for one model and ladder variant. Variant 0 adds a
     * generationConfig with the thinking control of the model's
     * generation; variant 1 drops thinkingConfig; variant 2 sends no
     * generationConfig at all (the pre-v2.1 shape).
     */
    public static String buildPayload(String model, int variant,
            String systemPrompt, List<Msg> history, String prompt) throws Exception {
        JSONObject payload = new JSONObject();
        if (systemPrompt != null && systemPrompt.trim().length() > 0) {
            JSONObject sysPart = new JSONObject().put("text", systemPrompt);
            payload.put("systemInstruction",
                    new JSONObject().put("parts", new JSONArray().put(sysPart)));
        }
        JSONArray contents = new JSONArray();
        if (history != null) {
            String lastRole = null;
            StringBuilder merged = new StringBuilder();
            List<Msg> clean = new ArrayList<Msg>();
            for (Msg msg : history) {
                if (msg.text == null || msg.text.trim().length() == 0) continue;
                String role = "model".equals(msg.role) ? "model" : "user";
                if (role.equals(lastRole)) {
                    merged.append("\n\n").append(msg.text);
                } else {
                    if (lastRole != null) clean.add(new Msg(lastRole, merged.toString()));
                    lastRole = role;
                    merged = new StringBuilder(msg.text);
                }
            }
            if (lastRole != null) clean.add(new Msg(lastRole, merged.toString()));
            while (!clean.isEmpty() && "model".equals(clean.get(0).role)) {
                clean.remove(0);
            }
            for (Msg msg : clean) {
                JSONObject part = new JSONObject().put("text", msg.text);
                contents.put(new JSONObject()
                        .put("role", msg.role)
                        .put("parts", new JSONArray().put(part)));
            }
        }
        JSONObject part = new JSONObject().put("text", prompt);
        contents.put(new JSONObject().put("role", "user")
                .put("parts", new JSONArray().put(part)));
        payload.put("contents", contents);
        if (variant < VARIANT_BARE) {
            JSONObject gen = new JSONObject();
            if (variant == VARIANT_PREFERRED) {
                JSONObject thinking = thinkingConfig(model);
                if (thinking != null) gen.put("thinkingConfig", thinking);
            }
            if (gen.length() > 0) payload.put("generationConfig", gen);
        }
        return payload.toString();
    }

    public static String parseReply(String body) throws Exception {
        JSONObject root = new JSONObject(body);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            JSONObject feedback = root.optJSONObject("promptFeedback");
            String reason = feedback != null ? feedback.optString("blockReason") : "";
            throw new Exception("لم يرجع النموذج ردًا"
                    + (reason.length() > 0 ? " (حظر: " + reason + ")" : ""));
        }
        JSONObject contentObj = candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = contentObj != null ? contentObj.optJSONArray("parts") : null;
        StringBuilder sb = new StringBuilder();
        if (parts != null) {
            for (int i = 0; i < parts.length(); i++) {
                sb.append(parts.getJSONObject(i).optString("text"));
            }
        }
        if (sb.length() == 0) throw new Exception("رجع رد فارغ من النموذج");
        return sb.toString();
    }

    // ---------- errors ----------

    /** Returns {message, status} from a Google error body (either may be ""). */
    public static String[] parseError(String body) {
        String msg = "";
        String status = "";
        try {
            JSONObject err = new JSONObject(body).optJSONObject("error");
            if (err != null) {
                msg = err.optString("message");
                status = err.optString("status");
            }
        } catch (Exception ignored) {}
        return new String[]{msg, status};
    }

    private static boolean containsAny(String low, String... needles) {
        for (String n : needles) if (low.contains(n)) return true;
        return false;
    }

    public static boolean isFreeTierError(String googleText) {
        String low = googleText == null ? "" : googleText.toLowerCase(Locale.US);
        return containsAny(low, "free tier", "free-tier", "free_tier");
    }

    /**
     * True when switching model might help (model unavailable/restricted).
     * False when the problem is the key/project/quota — switching cannot help.
     */
    public static boolean shouldTryNextModel(int code, String googleText) {
        if (code != 403 && code != 404) return false;
        String low = googleText == null ? "" : googleText.toLowerCase(Locale.US);
        if (isFreeTierError(low)) return false;
        if (containsAny(low,
                "billing", "api key not valid", "api_key_invalid", "api key invalid",
                "api key expired", "leaked", "not eligible", "ineligible",
                "has not been used", "is disabled", "service_disabled",
                "permission_denied") && !low.contains("model")) {
            // PERMISSION_DENIED alone can be per-model; only stop when the
            // text points at key/project/service rather than the model.
            if (!low.contains("permission_denied")
                    || containsAny(low, "billing", "leaked", "api key",
                            "has not been used", "is disabled", "service_disabled",
                            "eligible")) {
                return false;
            }
        }
        return true;
    }

    /** Arabic explanation first, then Google's actual message — never hidden. */
    public static String errorMessage(int code, String body) {
        String[] parts = parseError(body);
        String msg = parts[0];
        String status = parts[1];
        String low = (msg + " " + status).toLowerCase(Locale.US);
        String ar;
        if (isFreeTierError(low)) {
            ar = "المشكلة في حساب Google لا في التطبيق (" + code + "): "
                    + "الطبقة المجانية غير متاحة لمشروع هذا المفتاح. "
                    + "إنشاء مفتاح جديد في نفس المشروع لن يحلها. الخطوة التالية: "
                    + "فعّل الفوترة/رصيدًا مدفوعًا مسبقًا في AI Studio، أو جرّب مفتاحًا "
                    + "من مشروع آخر مؤهل، أو استخدم Groq/OpenRouter المجاني من الإعدادات";
        } else if (low.contains("leaked")) {
            ar = "Google أوقف هذا المفتاح لأنه تسرّب (" + code + "). "
                    + "أنشئ مفتاحًا جديدًا من AI Studio ولا تنشره في أي مكان";
        } else if ((code == 400 || code == 401 || code == 403)
                && containsAny(low, "api key", "api_key")) {
            ar = "مفتاح API غير صحيح (" + code + "). تأكد من نسخه كاملًا من Google AI Studio";
        } else if (code == 401 || code == 403) {
            ar = "رفض Google الطلب (" + code + "). قد يكون النموذج غير متاح لمشروعك "
                    + "أو الخدمة غير مفعّلة لهذا المفتاح";
        } else if (code == 404) {
            ar = "النموذج غير موجود أو لم يعد متاحًا لمفتاحك (" + code + ")";
        } else if (code == 429) {
            ar = "تجاوزت حد الاستخدام أو الحصة (429). انتظر قليلًا أو راجع حصتك في Google AI Studio";
        } else if (code >= 500) {
            ar = "خدمة Google غير متاحة مؤقتًا (" + code + "). جرّب بعد قليل";
        } else {
            ar = "خطأ من Google (" + code + ")";
        }
        if (msg.length() > 0) {
            ar += "\nرد Google: " + msg
                    + (status.length() > 0 ? " (" + status + ")" : "");
        }
        return ar;
    }

    private static String request(String method, String url, String apiKey, String jsonBody)
            throws Exception {
        HttpURLConnection conn;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
        } catch (Exception e) {
            throw new Exception("تعذّر الاتصال بالشبكة: " + e.getMessage());
        }
        conn.setRequestMethod(method);
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(120000);
        conn.setRequestProperty("x-goog-api-key", apiKey.trim());
        try {
            if (jsonBody != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                OutputStream out = conn.getOutputStream();
                out.write(jsonBody.getBytes("UTF-8"));
                out.close();
            }
            int code = conn.getResponseCode();
            InputStream in = code >= 200 && code < 300
                    ? conn.getInputStream() : conn.getErrorStream();
            String body = readAll(in);
            if (code < 200 || code >= 300) {
                throw new ApiException(code, body);
            }
            return body;
        } catch (java.net.UnknownHostException e) {
            throw new Exception("لا يوجد اتصال بالإنترنت أو تعذّر الوصول إلى Google");
        } catch (java.net.SocketTimeoutException e) {
            throw new Exception("انتهت مهلة الاتصال بـ Google. جرّب مرة ثانية");
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        return sb.toString();
    }
}
