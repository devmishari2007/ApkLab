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

/**
 * OpenAI-compatible provider client (Groq, OpenRouter, custom gateways)
 * using the user's own API key, sent only to that provider.
 */
public final class ProviderClient {
    public static final String DEFAULT_AUTO = "__default_auto__";
    public static final int MAX_ATTEMPTS = 5;

    public static final String GROQ = "groq";
    public static final String OPENROUTER = "openrouter";
    public static final String CUSTOM = "custom";
    public static final String GEMINI = "gemini";

    private ProviderClient() {}

    public static final class Result {
        public final String text;
        public final String modelUsed;   // actual responding model if reported
        public final String requested;   // model id we asked for
        public final String firstTried;
        public Result(String text, String modelUsed, String requested, String firstTried) {
            this.text = text;
            this.modelUsed = modelUsed;
            this.requested = requested;
            this.firstTried = firstTried;
        }
        public boolean switched() {
            return firstTried != null && requested != null
                    && !firstTried.equals(requested);
        }
    }

    public static final class ApiException extends Exception {
        public final int code;
        public final String providerMessage;
        public ApiException(String providerName, int code, String body) {
            super(errorMessage(providerName, code, body));
            this.code = code;
            this.providerMessage = parseError(body);
        }
        public ApiException(String providerName, int code, String body,
                            String displayMessage) {
            super(displayMessage);
            this.code = code;
            this.providerMessage = parseError(body);
        }
    }

    public static boolean isAuto(String stored) {
        return stored == null || stored.trim().length() == 0
                || DEFAULT_AUTO.equals(stored.trim());
    }

    // ---------- base URL validation (custom provider) ----------

    /** Returns normalized base URL, or null if invalid. HTTPS only. */
    public static String normalizeBaseUrl(String raw) {
        if (raw == null) return null;
        String u = raw.trim();
        if (u.length() == 0) return null;
        // tolerate a pasted full endpoint
        String low = u.toLowerCase(Locale.US);
        if (low.endsWith("/chat/completions")) {
            u = u.substring(0, u.length() - "/chat/completions".length());
        } else if (low.endsWith("/models")) {
            u = u.substring(0, u.length() - "/models".length());
        }
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        try {
            URL url = new URL(u);
            if (!"https".equalsIgnoreCase(url.getProtocol())) return null;
            if (url.getHost() == null || url.getHost().length() == 0) return null;
            if (url.getUserInfo() != null) return null;
            if (url.getQuery() != null || url.getRef() != null) return null;
            if (u.contains(" ")) return null;
            return u;
        } catch (Exception e) {
            return null;
        }
    }

    public static String baseUrlError(String raw) {
        if (raw == null || raw.trim().length() == 0) {
            return "اكتب رابط الأساس أولًا، مثل https://api.example.com/v1";
        }
        String u = raw.trim().toLowerCase(Locale.US);
        if (u.startsWith("http://")) {
            return "الرابط لازم يكون https:// عشان مفتاحك ما يمشي مكشوفًا";
        }
        if (!u.startsWith("https://")) {
            return "الرابط لازم يبدأ بـ https:// ويكون رابط أساس كاملًا مثل https://api.example.com/v1";
        }
        return "الرابط غير صالح. اكتب رابط الأساس فقط بدون مسار إضافي مثل /chat/completions وبدون علامات استفهام";
    }

    // ---------- model ranking ----------

    private static final String[] EXCLUDED = {
            "whisper", "tts", "orpheus", "playai", "prompt-guard", "safeguard",
            "embed", "embedding", "image", "imagen", "veo", "audio", "speech",
            "transcri", "moderation", "rerank", "guard"
    };

    public static boolean isChatModel(String name) {
        if (name == null) return false;
        String n = name.trim().toLowerCase(Locale.US);
        if (n.length() == 0) return false;
        for (String bad : EXCLUDED) if (n.contains(bad)) return false;
        return true;
    }

    private static final Pattern SIZE_B =
            Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*b\\b");

    /** Parameter size in billions parsed from the id, 0 if unknown. */
    public static double sizeB(String name) {
        Matcher m = SIZE_B.matcher(name.toLowerCase(Locale.US));
        double best = 0;
        while (m.find()) {
            try { best = Math.max(best, Double.parseDouble(m.group(1))); }
            catch (Exception ignored) {}
        }
        return best;
    }

    public static int groqScore(String name) {
        String n = name.trim().toLowerCase(Locale.US);
        int score = 0;
        if (n.contains("gpt-oss-120b")) score += 1000;
        else if (n.contains("gpt-oss-20b")) score += 700;
        else if (n.contains("qwen")) score += 900;
        else if (n.contains("kimi")) score += 850;
        else if (n.contains("deepseek")) score += 800;
        else if (n.contains("llama") && n.contains("versatile")) score += 750;
        else if (n.contains("llama")) score += 500;
        else if (n.contains("gpt-oss")) score += 650;
        else if (n.contains("mistral") || n.contains("mixtral")) score += 450;
        else if (n.contains("gemma")) score += 400;
        else score += 200;
        score += (int) Math.min(sizeB(n), 200);
        if (n.contains("preview") || n.contains("experimental")) score -= 120;
        if (n.contains("instant") || n.contains("flash") || n.contains("turbo")) score -= 60;
        if (n.contains("coder") || n.contains("code")) score += 40;
        return score;
    }

    public static int openRouterScore(String name) {
        String n = name.trim().toLowerCase(Locale.US);
        int score = 0;
        double size = sizeB(n);
        score += (int) Math.min(size, 600);
        if (size > 0 && size < 7) score -= 500; // tiny models last
        if (n.contains("qwen")) score += 220;
        else if (n.contains("deepseek")) score += 210;
        else if (n.contains("nemotron")) score += 180;
        else if (n.contains("llama")) score += 160;
        else if (n.contains("gemma")) score += 140;
        else if (n.contains("mistral")) score += 130;
        else if (n.contains("gpt-oss")) score += 170;
        else score += 80;
        if (n.contains("coder") || n.contains("code")) score += 60;
        if (n.contains("preview")) score -= 40;
        return score;
    }

    public static int customScore(String name) {
        String n = name.trim().toLowerCase(Locale.US);
        int score = (int) Math.min(sizeB(n), 200);
        if (n.contains("coder") || n.contains("code")) score += 150;
        if (n.contains("qwen") || n.contains("deepseek")) score += 120;
        if (n.contains("llama") || n.contains("gpt") || n.contains("claude")
                || n.contains("gemini") || n.contains("mistral")) score += 100;
        if (n.contains("instruct") || n.contains("chat")) score += 40;
        if (n.contains("preview") || n.contains("experimental")) score -= 60;
        return score;
    }

    private static int scoreFor(String provider, String name) {
        if (GROQ.equals(provider)) return groqScore(name);
        if (OPENROUTER.equals(provider)) return openRouterScore(name);
        return customScore(name);
    }

    public static boolean isFreeOpenRouter(String name) {
        if (name == null) return false;
        String n = name.trim().toLowerCase(Locale.US);
        return n.equals("openrouter/free") || n.endsWith(":free");
    }

    /**
     * Ranked chat models for a provider. For OpenRouter auto-selection this
     * returns ONLY free models (openrouter/free first) — never paid ones.
     */
    public static List<String> rankModels(String provider, List<String> models) {
        List<String> out = new ArrayList<String>();
        if (models != null) {
            for (String m : models) {
                if (m == null) continue;
                String name = m.trim();
                if (!isChatModel(name)) continue;
                if (OPENROUTER.equals(provider) && !isFreeOpenRouter(name)) continue;
                if (!out.contains(name)) out.add(name);
            }
        }
        final String p = provider;
        Collections.sort(out, new Comparator<String>() {
            public int compare(String a, String b) {
                boolean af = a.equalsIgnoreCase("openrouter/free");
                boolean bf = b.equalsIgnoreCase("openrouter/free");
                if (af != bf) return af ? -1 : 1;
                int d = scoreFor(p, b) - scoreFor(p, a);
                if (d != 0) return d;
                d = a.length() - b.length();
                return d != 0 ? d : a.compareTo(b);
            }
        });
        if (OPENROUTER.equals(provider) && !out.contains("openrouter/free")) {
            out.add(0, "openrouter/free");
        }
        return out;
    }

    /** Picker order: OpenRouter free models first, then paid (manual only). */
    public static List<String> pickerModels(String provider, List<String> models) {
        List<String> ranked = rankModels(provider, models);
        if (!OPENROUTER.equals(provider)) return ranked;
        List<String> paid = new ArrayList<String>();
        if (models != null) {
            for (String m : models) {
                if (m == null) continue;
                String name = m.trim();
                if (isChatModel(name) && !isFreeOpenRouter(name)
                        && !paid.contains(name)) {
                    paid.add(name);
                }
            }
        }
        Collections.sort(paid);
        ranked.addAll(paid);
        return ranked;
    }

    /**
     * Ordered candidates (max MAX_ATTEMPTS). Manual first, then ranked
     * fallbacks. OpenRouter fallbacks are always free models.
     */
    public static List<String> candidatesFor(String provider, String selected,
                                             List<String> available,
                                             String lastWorking) {
        List<String> ranked = rankModels(provider, available);
        List<String> out = new ArrayList<String>();
        if (!isAuto(selected)) {
            out.add(selected.trim());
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

    // ---------- context trimming (small free-tier limits) ----------

    public static final class Trimmed {
        public String system;
        public List<GeminiClient.Msg> history;
        public String prompt;
        public boolean trimmed;
        public int estimatedChars;
    }

    public static int estimateChars(String system, List<GeminiClient.Msg> history,
                                    String prompt) {
        int total = (system == null ? 0 : system.length())
                + (prompt == null ? 0 : prompt.length());
        if (history != null) {
            for (GeminiClient.Msg m : history) {
                if (m.text != null) total += m.text.length();
            }
        }
        return total;
    }

    /**
     * Fits system+history+prompt into a character budget: drops oldest
     * history first, then truncates the system context (keeping its head).
     * The user's prompt is kept whole unless it alone busts the budget.
     */
    public static Trimmed trimContext(String system, List<GeminiClient.Msg> history,
                                      String prompt, int budgetChars) {
        Trimmed t = new Trimmed();
        t.system = system == null ? "" : system;
        t.prompt = prompt == null ? "" : prompt;
        t.history = history == null
                ? new ArrayList<GeminiClient.Msg>()
                : new ArrayList<GeminiClient.Msg>(history);
        if (budgetChars <= 0) {
            t.estimatedChars = estimateChars(t.system, t.history, t.prompt);
            return t;
        }
        while (!t.history.isEmpty()
                && estimateChars(t.system, t.history, t.prompt) > budgetChars) {
            t.history.remove(0);
            t.trimmed = true;
        }
        int over = estimateChars(t.system, t.history, t.prompt) - budgetChars;
        if (over > 0 && t.system.length() > 400) {
            int keep = Math.max(400, t.system.length() - over - 60);
            if (keep < t.system.length()) {
                t.system = t.system.substring(0, keep)
                        + "\n[…قُصّ باقي السياق ليناسب حد هذا المزود]";
                t.trimmed = true;
            }
        }
        over = estimateChars(t.system, t.history, t.prompt) - budgetChars;
        if (over > 0 && t.prompt.length() > budgetChars / 2) {
            int keep = Math.max(200, t.prompt.length() - over - 60);
            t.prompt = t.prompt.substring(0, keep)
                    + "\n[…قُصّت نهاية الرسالة ليناسب حد هذا المزود]";
            t.trimmed = true;
        }
        t.estimatedChars = estimateChars(t.system, t.history, t.prompt);
        return t;
    }

    // ---------- API ----------

    public static List<String> listModels(String providerName, String baseUrl,
                                          String apiKey) throws Exception {
        String body = request(providerName, "GET", baseUrl + "/models", apiKey, null);
        return parseModels(body);
    }

    /** OpenAI-style models list: {"data":[{"id":...}, ...]}. */
    public static List<String> parseModels(String body) throws Exception {
        JSONObject root = new JSONObject(body);
        JSONArray data = root.optJSONArray("data");
        List<String> out = new ArrayList<String>();
        if (data != null) {
            for (int i = 0; i < data.length(); i++) {
                String id = data.getJSONObject(i).optString("id").trim();
                if (id.length() > 0 && !out.contains(id)) out.add(id);
            }
        }
        return out;
    }

    public static Result ping(String provider, String providerName, String baseUrl,
                              String apiKey, String selected, List<String> available,
                              String lastWorking) throws Exception {
        return generateWithFallback(provider, providerName, baseUrl, apiKey, selected,
                available, lastWorking, null, new ArrayList<GeminiClient.Msg>(),
                "رد بكلمة واحدة فقط: جاهز");
    }

    public static Result generateWithFallback(String provider, String providerName,
            String baseUrl, String apiKey, String selected, List<String> available,
            String lastWorking, String system, List<GeminiClient.Msg> history,
            String prompt) throws Exception {
        List<String> avail = available;
        if ((avail == null || avail.isEmpty()) && isAuto(selected)) {
            try {
                avail = listModels(providerName, baseUrl, apiKey);
            } catch (Exception e) {
                // OpenRouter auto can still try the free router blind.
                if (!OPENROUTER.equals(provider)) throw e;
                avail = new ArrayList<String>();
            }
        }
        List<String> candidates = candidatesFor(provider, selected, avail, lastWorking);
        if (candidates.isEmpty()) {
            throw new Exception("لا يوجد نموذج محادثة متاح لهذا المزود. "
                    + "افحص الاتصال من الإعدادات أو اكتب نموذجًا يدويًا");
        }
        ApiException lastError = null;
        List<String> tried = new ArrayList<String>();
        for (String model : candidates) {
            tried.add(model);
            try {
                String payload = buildPayload(model, system, history, prompt);
                String body = request(providerName, "POST",
                        baseUrl + "/chat/completions", apiKey, payload);
                Result r = parseReply(body, model);
                return new Result(r.text, r.modelUsed, model, candidates.get(0));
            } catch (ApiException e) {
                lastError = e;
                if (!shouldTryNextModel(e.code, e.providerMessage)
                        || tried.size() >= candidates.size()) {
                    throw e;
                }
            }
        }
        String note = "\nجرّبنا النماذج: " + join(tried) + " وكلها رفضت الطلب.";
        throw new ApiException(providerName, lastError.code, "",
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

    /** OpenAI chat-completions payload: system + history + prompt. */
    public static String buildPayload(String model, String system,
                                      List<GeminiClient.Msg> history,
                                      String prompt) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("model", model);
        JSONArray messages = new JSONArray();
        if (system != null && system.trim().length() > 0) {
            messages.put(new JSONObject().put("role", "system").put("content", system));
        }
        if (history != null) {
            for (GeminiClient.Msg m : history) {
                if (m.text == null || m.text.trim().length() == 0) continue;
                String role = "model".equals(m.role) ? "assistant" : "user";
                messages.put(new JSONObject().put("role", role).put("content", m.text));
            }
        }
        messages.put(new JSONObject().put("role", "user").put("content", prompt));
        payload.put("messages", messages);
        return payload.toString();
    }

    /** Parses chat-completions reply; modelUsed is the actual model if reported. */
    public static Result parseReply(String body, String requestedModel) throws Exception {
        JSONObject root = new JSONObject(body);
        String actual = root.optString("model").trim();
        JSONArray choices = root.optJSONArray("choices");
        if (choices == null || choices.length() == 0) {
            JSONObject err = root.optJSONObject("error");
            String em = err != null ? err.optString("message") : "";
            throw new Exception("لم يرجع المزود ردًا"
                    + (em.length() > 0 ? "\nرد المزود: " + em : ""));
        }
        JSONObject message = choices.getJSONObject(0).optJSONObject("message");
        String text = "";
        if (message != null) {
            Object content = message.opt("content");
            if (content instanceof String) {
                text = (String) content;
            } else if (content instanceof JSONArray) {
                JSONArray parts = (JSONArray) content;
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < parts.length(); i++) {
                    JSONObject part = parts.optJSONObject(i);
                    if (part != null) sb.append(part.optString("text"));
                }
                text = sb.toString();
            }
            if (text.trim().length() == 0) {
                // some reasoning models put the answer here when content is empty
                text = message.optString("reasoning_content");
                if (text.trim().length() == 0) text = message.optString("reasoning");
            }
        }
        if (text.trim().length() == 0) throw new Exception("رجع رد فارغ من المزود");
        return new Result(text,
                actual.length() > 0 ? actual : requestedModel,
                requestedModel, requestedModel);
    }

    // ---------- errors ----------

    /** Provider error message from common shapes, "" if none. */
    public static String parseError(String body) {
        if (body == null) return "";
        try {
            JSONObject root = new JSONObject(body);
            JSONObject err = root.optJSONObject("error");
            if (err != null) {
                String m = err.optString("message");
                if (m.length() > 0) return m;
                String code = err.optString("code");
                if (code.length() > 0) return code;
            }
            String m = root.optString("message");
            if (m.length() > 0) return m;
            return root.optString("detail");
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean containsAny(String low, String... needles) {
        for (String n : needles) if (low.contains(n)) return true;
        return false;
    }

    public static boolean shouldTryNextModel(int code, String providerText) {
        String low = providerText == null ? "" : providerText.toLowerCase(Locale.US);
        if (containsAny(low, "insufficient", "credit", "billing", "payment",
                "invalid api key", "incorrect api key", "unauthorized",
                "authentication", "rate limit", "quota")) {
            return false;
        }
        if (code == 403 || code == 404) return true;
        if (code == 400 && low.contains("model")) return true;
        return false;
    }

    /** Arabic explanation first, then the provider's actual message. */
    public static String errorMessage(String providerName, int code, String body) {
        String msg = parseError(body);
        String low = msg.toLowerCase(Locale.US);
        String ar;
        if (code == 402 || containsAny(low, "insufficient credit", "insufficient_credits",
                "add credits", "payment required")) {
            ar = "رصيدك عند " + providerName + " غير كافٍ لهذا النموذج (" + code
                    + "). اختر نموذجًا مجانيًا (Default تلقائي) أو أضف رصيدًا";
        } else if (code == 401 || containsAny(low, "invalid api key",
                "incorrect api key", "unauthorized", "authentication")) {
            ar = "مفتاح " + providerName + " غير صحيح (" + code
                    + "). تأكد من نسخه كاملًا من صفحة مفاتيح المزود";
        } else if (code == 429 || containsAny(low, "rate limit", "quota")) {
            ar = "وصلت حد الاستخدام عند " + providerName + " (429). "
                    + "انتظر قليلًا ثم أعد المحاولة، أو جرّب نموذجًا آخر";
        } else if (code == 404 || (code == 400 && low.contains("model"))) {
            ar = "النموذج غير موجود أو لم يعد متاحًا عند " + providerName
                    + " (" + code + "). اترك Default (تلقائي) ليبدّل لبديل يعمل";
        } else if (code == 403) {
            ar = "رفض " + providerName + " الطلب (403). قد يكون النموذج "
                    + "غير متاح لحسابك أو خطتك";
        } else if (code >= 500) {
            ar = "خدمة " + providerName + " غير متاحة مؤقتًا (" + code + "). جرّب بعد قليل";
        } else {
            ar = "خطأ من " + providerName + " (" + code + ")";
        }
        if (msg.length() > 0) ar += "\nرد المزود: " + msg;
        return ar;
    }

    private static String request(String providerName, String method, String url,
                                  String apiKey, String jsonBody) throws Exception {
        HttpURLConnection conn;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
        } catch (Exception e) {
            throw new Exception("تعذّر الاتصال بالشبكة: " + e.getMessage());
        }
        conn.setRequestMethod(method);
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(120000);
        if (apiKey != null && apiKey.trim().length() > 0) {
            conn.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
        }
        conn.setRequestProperty("X-Title", "APK Lab");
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
                throw new ApiException(providerName, code, body);
            }
            return body;
        } catch (java.net.UnknownHostException e) {
            throw new Exception("لا يوجد اتصال بالإنترنت أو تعذّر الوصول إلى " + providerName);
        } catch (java.net.SocketTimeoutException e) {
            throw new Exception("انتهت مهلة الاتصال بـ " + providerName + ". جرّب مرة ثانية");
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
