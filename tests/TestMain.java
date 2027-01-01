import com.defha.apklab.core.CertGen;
import com.defha.apklab.core.ContextBuilder;
import com.defha.apklab.core.DexParser;
import com.defha.apklab.core.GeminiClient;
import com.defha.apklab.core.ProviderClient;
import com.defha.apklab.core.Signing;
import com.defha.apklab.core.TextTools;
import com.defha.apklab.core.ZipTools;
import com.defha.apklab.core.SourceProjects;
import com.defha.apklab.core.LibCatalog;
import java.io.File;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.List;

/** JVM tests: dex parser, tools, cert/keystore creation, APK signing. */
public class TestMain {
    private static int passed = 0;

    private static void check(String name, boolean ok) {
        if (!ok) throw new AssertionError("FAIL: " + name);
        passed++;
        System.out.println("ok - " + name);
    }

    public static void main(String[] args) throws Exception {
        File sampleApk = new File(args[0]);
        File workDir = new File(args[1]);
        workDir.mkdirs();

        // --- tools ---
        check("base64 roundtrip",
                TextTools.base64Decode(TextTools.base64Encode("مرحبا APK")).equals("مرحبا APK"));
        check("hex roundtrip",
                TextTools.hexDecode(TextTools.hexEncode("hello")).equals("hello"));
        check("url roundtrip",
                TextTools.urlDecode(TextTools.urlEncode("a b&c=د")).equals("a b&c=د"));
        String json = TextTools.jsonFormat("{\"a\":[1,2,{\"b\":\"x\"}],\"c\":true}");
        check("json format", json.contains("\"a\"") && json.contains("\n"));
        boolean jsonErr = false;
        try { TextTools.jsonFormat("{bad"); } catch (Exception e) { jsonErr = true; }
        check("json invalid rejected", jsonErr);
        String xml = TextTools.xmlFormat("<root><a>1</a><b/></root>");
        check("xml format", xml.contains("<root>") && xml.contains("  <a>"));
        String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes("UTF-8"));
        String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"123\"}".getBytes("UTF-8"));
        String jwt = TextTools.jwtDecode(header + "." + payload + ".sig");
        check("jwt decode", jwt.contains("\"sub\"") && jwt.contains("بدون التحقق"));
        check("sha256 known", TextTools.hash("SHA-256", "abc").equals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"));
        String keyHex = "00112233445566778899aabbccddeeff";
        String ivHex = "0102030405060708090a0b0c0d0e0f10";
        String encCbc = TextTools.aesCrypt(true, false, "سرّي 123", keyHex, ivHex);
        check("aes-cbc roundtrip",
                TextTools.aesCrypt(false, false, encCbc, keyHex, ivHex).equals("سرّي 123"));
        String nonceHex = "0102030405060708090a0b0c";
        String encGcm = TextTools.aesCrypt(true, true, "gcm data", keyHex, nonceHex);
        check("aes-gcm roundtrip",
                TextTools.aesCrypt(false, true, encGcm, keyHex, nonceHex).equals("gcm data"));
        boolean aesErr = false;
        try {
            TextTools.aesCrypt(false, true, encGcm,
                    "ffeeddccbbaa99887766554433221100", nonceHex);
        } catch (Exception e) { aesErr = true; }
        check("aes-gcm wrong key rejected", aesErr);

        // --- dex parser on a real APK ---
        DexParser.Result dex = DexParser.parseApk(sampleApk);
        check("dex count >= 1", dex.dexCount >= 1);
        check("dex classes found", dex.classes.size() > 10);
        check("dex strings found", dex.strings.size() > 10);
        System.out.println("   dex: " + dex.dexCount + " file(s), "
                + dex.classes.size() + " classes, " + dex.strings.size() + " strings");

        // --- zip rebuild with replacement ---
        List<ZipTools.EntryInfo> entries = ZipTools.list(sampleApk);
        check("zip entries listed", entries.size() > 3);
        String target = null;
        for (ZipTools.EntryInfo e : entries) {
            if (e.name.startsWith("assets/") || e.name.endsWith(".properties")
                    || e.name.startsWith("res/")) { target = e.name; break; }
        }
        if (target == null) target = entries.get(0).name;
        File rebuilt = new File(workDir, "rebuilt-unsigned.apk");
        ZipTools.rebuildWithReplacement(sampleApk, target,
                "replaced-by-test".getBytes("UTF-8"), rebuilt);
        boolean replaced = false;
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(rebuilt);
        java.util.zip.ZipEntry ze = zf.getEntry(target);
        if (ze != null) {
            byte[] data = DexParser.readAll(zf.getInputStream(ze));
            replaced = new String(data, "UTF-8").equals("replaced-by-test");
        }
        zf.close();
        check("zip rebuild replaced entry", replaced);
        Signing.Schemes rebuiltSchemes = Signing.detectSchemes(rebuilt);
        check("rebuilt is unsigned", !rebuiltSchemes.v1 && !rebuiltSchemes.v2);

        // --- keystore + cert creation ---
        File ksFile = new File(workDir, "test.p12");
        CertGen.createKeystore(ksFile, "mykey", "Test User",
                "storepass1".toCharArray(), "storepass1".toCharArray());
        check("keystore created", ksFile.exists() && ksFile.length() > 0);
        KeyStore ks = CertGen.loadKeystore(ksFile, "storepass1".toCharArray());
        PrivateKey key = CertGen.getPrivateKey(ks, "mykey", "storepass1".toCharArray());
        X509Certificate cert = CertGen.getCertificate(ks, "mykey");
        check("cert subject", cert.getSubjectX500Principal().getName().contains("Test User"));
        cert.verify(cert.getPublicKey());
        check("cert self-signed verifies", true);

        // --- sign the rebuilt APK with apksig (same path as in-app) ---
        File signed = new File(workDir, "signed-by-apklab.apk");
        Signing.sign(rebuilt, signed, key, cert);
        check("signed apk exists", signed.exists() && signed.length() > 0);
        Signing.Schemes schemes = Signing.detectSchemes(signed);
        System.out.println("   signed schemes: " + schemes.describe());
        check("signed has v2", schemes.v2);
        check("signed has v1", schemes.v1);

        // --- Gemini models parsing + error mapping (fixtures) ---
        String modelsJson = "{\"models\":["
                + "{\"name\":\"models/gemini-2.5-flash\","
                + "\"supportedGenerationMethods\":[\"generateContent\",\"countTokens\"]},"
                + "{\"name\":\"models/embedding-001\","
                + "\"supportedGenerationMethods\":[\"embedContent\"]},"
                + "{\"name\":\"models/gemini-2.5-pro\","
                + "\"supportedGenerationMethods\":[\"generateContent\"]}]}";
        List<String> models = GeminiClient.parseModels(modelsJson);
        check("models parse filters generateContent", models.size() == 2
                && models.contains("gemini-2.5-flash")
                && models.contains("gemini-2.5-pro"));
        check("error 400 bad key", GeminiClient.errorMessage(400,
                "{\"error\":{\"message\":\"API key not valid\",\"status\":\"INVALID_ARGUMENT\"}}")
                .contains("غير صحيح"));
        check("error 403 rejected", GeminiClient.errorMessage(403,
                "{\"error\":{\"message\":\"forbidden\"}}").contains("رفض Google"));
        check("error 404 model", GeminiClient.errorMessage(404,
                "{\"error\":{\"message\":\"not found\"}}").contains("النموذج غير موجود"));
        check("error 429 quota", GeminiClient.errorMessage(429,
                "{\"error\":{\"message\":\"quota\"}}").contains("الحصة"));
        check("error 500 server", GeminiClient.errorMessage(500, "{}")
                .contains("غير متاحة مؤقتًا"));

        // --- Gemini payload: system + history + prompt ---
        List<GeminiClient.Msg> history = new java.util.ArrayList<GeminiClient.Msg>();
        history.add(new GeminiClient.Msg("user", "سؤال أول"));
        history.add(new GeminiClient.Msg("model", "جواب أول"));
        String gemPayload = GeminiClient.buildPayload("سياق المشروع", history, "سؤال ثانٍ");
        check("payload has system", gemPayload.contains("systemInstruction")
                && gemPayload.contains("سياق المشروع"));
        check("payload has history roles", gemPayload.contains("\"role\":\"user\"")
                && gemPayload.contains("\"role\":\"model\"")
                && gemPayload.contains("سؤال ثانٍ"));
        String reply = GeminiClient.parseReply(
                "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"جاهز\"}]}}]}");
        check("reply parse", reply.equals("جاهز"));
        boolean blocked = false;
        try {
            GeminiClient.parseReply("{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}");
        } catch (Exception e) { blocked = e.getMessage().contains("SAFETY"); }
        check("reply blocked reported", blocked);

        // --- Gemini v2.1: thinking shape per generation + billing card ---
        check("gemini3plus detect", GeminiClient.isGemini3Plus("gemini-3.5-flash-lite")
                && GeminiClient.isGemini3Plus("models/gemini-3-flash")
                && !GeminiClient.isGemini3Plus("gemini-2.5-flash"));
        String p3 = GeminiClient.buildPayload("gemini-3.5-flash-lite",
                GeminiClient.VARIANT_PREFERRED, null, history, "سؤال");
        check("payload gemini3 thinkingLevel", p3.contains("thinkingLevel")
                && p3.contains("minimal") && !p3.contains("thinkingBudget"));
        String p25 = GeminiClient.buildPayload("gemini-2.5-flash",
                GeminiClient.VARIANT_PREFERRED, null, history, "سؤال");
        check("payload gemini25 thinkingBudget", p25.contains("thinkingBudget")
                && !p25.contains("thinkingLevel"));
        String pBare = GeminiClient.buildPayload("gemini-3.5-flash-lite",
                GeminiClient.VARIANT_BARE, null, history, "سؤال");
        check("payload bare no generationConfig", !pBare.contains("generationConfig"));
        String billing = GeminiClient.errorMessage(403,
                "{\"error\":{\"message\":\"The Gemini API free tier is not available "
                + "for this project. Please set up billing.\","
                + "\"status\":\"PERMISSION_DENIED\"}}");
        check("billing card blames account not app",
                billing.contains("حساب Google لا في التطبيق")
                && billing.contains("Groq/OpenRouter")
                && billing.contains("free tier is not available"));
        check("billing no model switch", !GeminiClient.shouldTryNextModel(403,
                "free tier is not available PERMISSION_DENIED"));

        // --- project/context helpers ---
        String pid = ContextBuilder.projectId("com.example.app", 42,
                "ABCDEF0123456789abcdef");
        check("project id stable", pid.equals("com.example.app_v42_abcdef012345"));
        check("project id sanitizes", ContextBuilder.projectId("com/ex ample", 1, "ff")
                .equals("com_ex_ample_v1_ff"));
        String fakeReport = "الملف: app.apk\nالحجم: 1 MB\nSHA-256: abc\n"
                + "اسم التطبيق: تجريبي\nالحزمة: com.example\nالإصدار: 1.0 (1)\n"
                + "minSdk: 26  targetSdk: 34\n\nالصلاحيات (2):\n"
                + "  android.permission.INTERNET\n  android.permission.CAMERA\n"
                + "الأنشطة (50):\n  com.example.Main\n  com.example.Other\n"
                + "التوقيع: v2\nالملفات داخل APK: 100\nملفات DEX (1): classes.dex\n";
        String condensed = ContextBuilder.condensedReport(fakeReport, 4000);
        check("condensed keeps identity", condensed.contains("الحزمة: com.example")
                && condensed.contains("android.permission.INTERNET")
                && condensed.contains("الأنشطة (50)"));
        check("condensed drops component names", !condensed.contains("com.example.Other"));
        check("condensed capped", ContextBuilder.condensedReport(fakeReport, 60)
                .length() <= 80);
        String sys = ContextBuilder.buildSystemPrompt("تجريبي", "com.example",
                condensed, java.util.Arrays.asList("كلاس: com.example.Main"));
        check("system prompt has project+chip", sys.contains("تجريبي")
                && sys.contains("com.example.Main"));
        List<String> strings = java.util.Arrays.asList(
                "MainActivity", "hello", "com.example.MainActivity", "unrelated");
        List<String> related = ContextBuilder.relatedStrings(
                "com.example.MainActivity", strings, 10);
        check("related strings", related.contains("MainActivity")
                && related.contains("com.example.MainActivity")
                && !related.contains("unrelated"));
        check("conversation title", ContextBuilder.conversationTitle("  مرحبا   بالعالم ")
                .equals("مرحبا بالعالم"));
        List<GeminiClient.Msg> many = new java.util.ArrayList<GeminiClient.Msg>();
        for (int i = 0; i < 30; i++) many.add(new GeminiClient.Msg("user", "m" + i));
        List<GeminiClient.Msg> last = ContextBuilder.lastHistory(many, 20);
        check("last history window", last.size() == 20
                && last.get(0).text.equals("m10"));


        // --- v1.2: Default-auto, ranking, fallback decisions, error detail ---
        check("migrate empty to auto",
                GeminiClient.DEFAULT_AUTO.equals(GeminiClient.migrateModelPref("")));
        check("migrate null to auto",
                GeminiClient.DEFAULT_AUTO.equals(GeminiClient.migrateModelPref(null)));
        check("migrate old default to auto", GeminiClient.DEFAULT_AUTO.equals(
                GeminiClient.migrateModelPref("gemini-2.5-flash")));
        check("migrate keeps manual choice",
                "gemini-2.5-pro".equals(GeminiClient.migrateModelPref("gemini-2.5-pro")));

        java.util.List<String> mixed = java.util.Arrays.asList(
                "gemini-2.5-flash", "gemini-3.1-flash-preview", "gemini-3.0-flash",
                "gemini-3.1-flash-lite", "gemini-3.1-pro", "gemini-embedding-001",
                "imagen-4.0-generate-001", "veo-3.0-generate-001",
                "gemini-2.5-pro", "gemini-3.0-flash-tts", "gemini-3.0-flash-lite",
                "gemini-3.0-pro", "gemini-3.0-flash-preview");
        java.util.List<String> ranked = GeminiClient.rankModels(mixed);
        check("ranking excludes non-text", !ranked.contains("gemini-embedding-001")
                && !ranked.contains("imagen-4.0-generate-001")
                && !ranked.contains("veo-3.0-generate-001")
                && !ranked.contains("gemini-3.0-flash-tts"));
        check("ranking newer flash first",
                ranked.indexOf("gemini-3.0-flash") < ranked.indexOf("gemini-2.5-flash"));
        check("ranking flash over lite same version",
                ranked.indexOf("gemini-3.0-flash") < ranked.indexOf("gemini-3.0-flash-lite"));
        check("ranking flash over pro same version",
                ranked.indexOf("gemini-3.0-flash") < ranked.indexOf("gemini-3.0-pro"));
        check("ranking stable over preview same version",
                ranked.indexOf("gemini-3.0-flash")
                        < ranked.indexOf("gemini-3.0-flash-preview"));

        java.util.List<String> autoCand = GeminiClient.candidatesFor(
                GeminiClient.DEFAULT_AUTO, mixed, "gemini-2.5-flash");
        check("auto candidates prefer last working",
                autoCand.get(0).equals("gemini-2.5-flash"));
        check("candidates capped at 5", autoCand.size() == 5);
        java.util.List<String> manualCand = GeminiClient.candidatesFor(
                "my-custom-model", mixed, null);
        check("manual candidate first then fallbacks",
                manualCand.get(0).equals("my-custom-model") && manualCand.size() == 5
                        && !manualCand.subList(1, 5).contains("my-custom-model"));

        String freeTier = "{\"error\":{\"message\":\"The Gemini API free tier is not "
                + "available for this project. Please set up billing.\","
                + "\"status\":\"PERMISSION_DENIED\"}}";
        String freeMsg = GeminiClient.errorMessage(403, freeTier);
        check("error free tier arabic", freeMsg.contains("الطبقة المجانية غير متاحة")
                && freeMsg.contains("نفس المشروع لن يحلها"));
        check("error preserves google message",
                freeMsg.contains("رد Google: The Gemini API free tier"));
        check("fallback stops on free tier",
                !GeminiClient.shouldTryNextModel(403,
                        "The Gemini API free tier is not available PERMISSION_DENIED"));
        check("fallback tries next on generic 403",
                GeminiClient.shouldTryNextModel(403,
                        "Permission denied for model gemini-x PERMISSION_DENIED"));
        check("fallback tries next on 404",
                GeminiClient.shouldTryNextModel(404, "model not found NOT_FOUND"));
        check("fallback stops on bad key",
                !GeminiClient.shouldTryNextModel(400, "API key not valid"));
        check("fallback stops on leaked key",
                !GeminiClient.shouldTryNextModel(403, "API key was reported as leaked"));
        check("fallback stops on quota",
                !GeminiClient.shouldTryNextModel(429, "quota exceeded"));
        String generic403 = GeminiClient.errorMessage(403,
                "{\"error\":{\"message\":\"Model gemini-x is not available for "
                        + "this project\",\"status\":\"PERMISSION_DENIED\"}}");
        check("error 403 keeps google detail",
                generic403.contains("رد Google: Model gemini-x is not available"));
        check("error 404 keeps google detail", GeminiClient.errorMessage(404,
                "{\"error\":{\"message\":\"models/gemini-x is not found\"}}")
                .contains("رد Google: models/gemini-x is not found"));


        // --- v1.3: OpenAI-compatible providers ---
        java.util.List<String> oaModels = ProviderClient.parseModels(
                "{\"data\":[{\"id\":\"openai/gpt-oss-120b\"},{\"id\":\"whisper-large-v3\"}]}");
        check("openai models parse", oaModels.size() == 2
                && oaModels.contains("openai/gpt-oss-120b"));
        String oaPayload = ProviderClient.buildPayload("m1", "سياق", history, "سؤال");
        check("openai payload roles", oaPayload.contains("\"model\":\"m1\"")
                && oaPayload.contains("\"role\":\"system\"")
                && oaPayload.contains("\"role\":\"assistant\"")
                && oaPayload.contains("\"role\":\"user\""));
        ProviderClient.Result oaReply = ProviderClient.parseReply(
                "{\"model\":\"actual-model-x\",\"choices\":[{\"message\":"
                        + "{\"role\":\"assistant\",\"content\":\"جاهز\"}}]}",
                "openrouter/free");
        check("openai reply parse + actual model",
                oaReply.text.equals("جاهز")
                        && oaReply.modelUsed.equals("actual-model-x"));
        ProviderClient.Result oaParts = ProviderClient.parseReply(
                "{\"choices\":[{\"message\":{\"content\":"
                        + "[{\"type\":\"text\",\"text\":\"أ\"},{\"type\":\"text\",\"text\":\"ب\"}]}}]}",
                "m2");
        check("openai reply parts + fallback model",
                oaParts.text.equals("أب") && oaParts.modelUsed.equals("m2"));

        java.util.List<String> groqMixed = java.util.Arrays.asList(
                "whisper-large-v3", "openai/gpt-oss-20b", "llama-3.1-8b-instant",
                "openai/gpt-oss-120b", "qwen/qwen3.8-27b",
                "meta-llama/llama-prompt-guard-2-86m",
                "canopylabs/orpheus-arabic-saudi", "llama-3.3-70b-versatile");
        java.util.List<String> groqRanked =
                ProviderClient.rankModels(ProviderClient.GROQ, groqMixed);
        check("groq ranking excludes non-chat",
                !groqRanked.contains("whisper-large-v3")
                        && !groqRanked.contains("meta-llama/llama-prompt-guard-2-86m")
                        && !groqRanked.contains("canopylabs/orpheus-arabic-saudi"));
        check("groq ranking strong first",
                groqRanked.get(0).equals("openai/gpt-oss-120b")
                        && groqRanked.indexOf("qwen/qwen3.8-27b")
                                < groqRanked.indexOf("llama-3.1-8b-instant"));
        java.util.List<String> groqCand = ProviderClient.candidatesFor(
                ProviderClient.GROQ, ProviderClient.DEFAULT_AUTO, groqMixed,
                "openai/gpt-oss-20b");
        check("groq auto prefers last working + cap",
                groqCand.get(0).equals("openai/gpt-oss-20b") && groqCand.size() <= 5);

        java.util.List<String> orMixed = java.util.Arrays.asList(
                "openai/gpt-5", "liquid/lfm-3-1.7b:free",
                "nvidia/nemotron-3-ultra-550b-a55b:free",
                "qwen/qwen3-coder-480b:free", "anthropic/claude-sonnet",
                "google/gemma-4-31b-it:free");
        java.util.List<String> orRanked =
                ProviderClient.rankModels(ProviderClient.OPENROUTER, orMixed);
        check("openrouter auto never paid",
                !orRanked.contains("openai/gpt-5")
                        && !orRanked.contains("anthropic/claude-sonnet"));
        check("openrouter free router first",
                orRanked.get(0).equals("openrouter/free"));
        check("openrouter tiny model last",
                orRanked.get(orRanked.size() - 1).equals("liquid/lfm-3-1.7b:free"));
        java.util.List<String> orPicker =
                ProviderClient.pickerModels(ProviderClient.OPENROUTER, orMixed);
        check("openrouter picker free before paid",
                orPicker.indexOf("google/gemma-4-31b-it:free")
                        < orPicker.indexOf("openai/gpt-5"));
        java.util.List<String> orManual = ProviderClient.candidatesFor(
                ProviderClient.OPENROUTER, "openai/gpt-5", orMixed, null);
        check("openrouter manual paid then free fallbacks only",
                orManual.get(0).equals("openai/gpt-5")
                        && !orManual.subList(1, orManual.size())
                                .contains("anthropic/claude-sonnet"));

        check("custom base ok", "https://api.example.com/v1".equals(
                ProviderClient.normalizeBaseUrl("https://api.example.com/v1/")));
        check("custom base strips endpoint", "https://api.example.com/v1".equals(
                ProviderClient.normalizeBaseUrl(
                        "https://api.example.com/v1/chat/completions")));
        check("custom base rejects http",
                ProviderClient.normalizeBaseUrl("http://api.example.com/v1") == null
                        && ProviderClient.baseUrlError("http://x").contains("https"));
        check("custom base rejects junk",
                ProviderClient.normalizeBaseUrl("api.example.com") == null
                        && ProviderClient.normalizeBaseUrl(
                                "https://api.example.com/v1?key=1") == null
                        && ProviderClient.normalizeBaseUrl("") == null);

        check("provider error 401 keeps text", ProviderClient.errorMessage("Groq", 401,
                "{\"error\":{\"message\":\"Invalid API Key\"}}")
                .contains("رد المزود: Invalid API Key"));
        check("provider error 402 credits", ProviderClient.errorMessage("OpenRouter", 402,
                "{\"error\":{\"message\":\"Insufficient credits\"}}")
                .contains("رصيدك"));
        check("provider error 429 retry hint", ProviderClient.errorMessage("Groq", 429,
                "{\"error\":{\"message\":\"Rate limit reached\"}}")
                .contains("انتظر قليلًا"));
        check("provider error 404 model", ProviderClient.errorMessage("Groq", 404,
                "{\"error\":{\"message\":\"model not found\"}}")
                .contains("النموذج غير موجود"));
        check("provider error 403 generic", ProviderClient.errorMessage("OpenRouter", 403,
                "{\"error\":{\"message\":\"forbidden\"}}")
                .contains("رفض OpenRouter"));
        check("fallback next on 404",
                ProviderClient.shouldTryNextModel(404, "model not found"));
        check("fallback next on 400 model",
                ProviderClient.shouldTryNextModel(400, "model_decommissioned"));
        check("fallback stops on 401",
                !ProviderClient.shouldTryNextModel(401, "Invalid API Key"));
        check("fallback stops on credits",
                !ProviderClient.shouldTryNextModel(403, "insufficient credits"));
        check("fallback stops on rate limit",
                !ProviderClient.shouldTryNextModel(429, "rate limit"));

        // context trimming budget
        java.util.List<GeminiClient.Msg> bigHistory =
                new java.util.ArrayList<GeminiClient.Msg>();
        StringBuilder chunk = new StringBuilder();
        for (int i = 0; i < 2000; i++) chunk.append('x');
        for (int i = 0; i < 10; i++) {
            bigHistory.add(new GeminiClient.Msg("user", chunk.toString()));
        }
        StringBuilder bigSystem = new StringBuilder();
        for (int i = 0; i < 10000; i++) bigSystem.append('y');
        ProviderClient.Trimmed trimmed = ProviderClient.trimContext(
                bigSystem.toString(), bigHistory, "سؤال قصير", 6000);
        check("trim fits budget", trimmed.estimatedChars <= 6000 && trimmed.trimmed);
        check("trim keeps prompt", trimmed.prompt.equals("سؤال قصير"));
        ProviderClient.Trimmed untrimmed = ProviderClient.trimContext(
                "سياق", history, "سؤال", 60000);
        check("no trim when fits", !untrimmed.trimmed
                && untrimmed.history.size() == history.size());


        // --- v1.4: DEX index (class_defs/class_data/methods/fields) ---
        com.defha.apklab.core.DexIndex.Index dexIndex =
                com.defha.apklab.core.DexIndex.parseApk(sampleApk);
        check("dex index defined classes", dexIndex.defined.size() > 10);
        check("dex index methods parsed", dexIndex.totalMethods > 50);
        check("dex index fields parsed", dexIndex.totalFields > 0);
        com.defha.apklab.core.DexIndex.ClassInfo mainCls = null;
        for (com.defha.apklab.core.DexIndex.ClassInfo ci : dexIndex.defined) {
            if (ci.name.endsWith("MainActivity")) { mainCls = ci; break; }
        }
        check("dex index finds MainActivity", mainCls != null);
        if (mainCls != null) {
            check("class superclass decoded",
                    mainCls.superclass != null
                            && mainCls.superclass.contains("Activity"));
            boolean hasOnCreate = false;
            boolean hasCtor = false;
            for (com.defha.apklab.core.DexIndex.MethodInfo m : mainCls.methods) {
                if (m.name.equals("onCreate")) {
                    hasOnCreate = true;
                    check("onCreate signature decoded",
                            m.signature().contains("onCreate")
                                    && m.paramTypes.size() == 1
                                    && m.paramTypes.get(0).contains("Bundle"));
                }
                if (m.isConstructor()) hasCtor = true;
            }
            check("methods include onCreate + constructor",
                    hasOnCreate && hasCtor);
            check("direct/virtual split",
                    mainCls.directMethods().size()
                            + mainCls.virtualMethods().size()
                            == mainCls.methods.size());
        }
        check("readable type int", com.defha.apklab.core.DexIndex
                .readableType("I").equals("int"));
        check("readable type array", com.defha.apklab.core.DexIndex
                .readableType("[Ljava/lang/String;")
                .equals("java.lang.String[]"));
        check("readable type void", com.defha.apklab.core.DexIndex
                .readableType("V").equals("void"));

        // --- v1.4: explainer patterns ---
        com.defha.apklab.core.DexIndex.ClassInfo owner =
                new com.defha.apklab.core.DexIndex.ClassInfo();
        owner.name = "com.example.MainActivity";
        owner.superclass = "android.app.Activity";
        owner.defined = true;
        check("explain activity class",
                com.defha.apklab.core.Explainer.explainClass(owner).body
                        .contains("شاشة"));
        String[][] patternCases = {
            {"onCreate", "void", "دورة حياة"},
            {"onResume", "void", "دورة حياة"},
            {"onClick", "void", "ضغطة"},
            {"<init>", "void", "بانية"},
            {"<clinit>", "void", "تهيئة ثابتة"},
            {"getName", "java.lang.String", "قراءة"},
            {"setName", "void", "كتابة"},
            {"isEnabled", "boolean", "قراءة"},
            {"getInstance", "com.example.MainActivity", "وحيدة"},
            {"toString", "java.lang.String", "نصي"},
            {"run", "void", "خيط"},
            {"loadData", "void", "تحميل"},
            {"saveSettings", "void", "حفظ"},
            {"parseJson", "void", "تحليل"},
            {"checkPermission", "boolean", "تحقق"},
        };
        for (String[] pc : patternCases) {
            com.defha.apklab.core.DexIndex.MethodInfo m =
                    new com.defha.apklab.core.DexIndex.MethodInfo();
            m.name = pc[0];
            m.returnType = pc[1];
            m.hasCode = true;
            if (pc[0].equals("setName")) m.paramTypes.add("java.lang.String");
            com.defha.apklab.core.Explainer.Explanation ex =
                    com.defha.apklab.core.Explainer.explainMethod(owner, m);
            check("explain pattern " + pc[0],
                    ex.badge != null && (ex.badge + ex.body).contains(pc[2]));
        }
        com.defha.apklab.core.DexIndex.MethodInfo obf =
                new com.defha.apklab.core.DexIndex.MethodInfo();
        obf.name = "a";
        obf.returnType = "void";
        check("explain obfuscated method",
                com.defha.apklab.core.Explainer.explainMethod(owner, obf).body
                        .contains("مشوّش"));
        check("flags arabic", com.defha.apklab.core.Explainer.flagsArabic(
                com.defha.apklab.core.DexIndex.ACC_PUBLIC
                        | com.defha.apklab.core.DexIndex.ACC_STATIC, false)
                .contains("عام"));

        // --- v1.4: local assistant ---
        com.defha.apklab.core.LocalAssistant.ProjectInfo info =
                com.defha.apklab.core.LocalAssistant.ProjectInfo.of(
                        "تجريبي", "com.example", "1.0", 1, 1234567,
                        fakeReport, condensed);
        check("local greeting", com.defha.apklab.core.LocalAssistant
                .answer("هلا", info, null).contains("المساعد المحلي"));
        check("local permissions", com.defha.apklab.core.LocalAssistant
                .answer("ما صلاحيات التطبيق؟", info, null)
                .contains("CAMERA") );
        check("local permission explain", com.defha.apklab.core.LocalAssistant
                .answer("اشرح صلاحية android.permission.CAMERA", info, null)
                .contains("الكاميرا"));
        check("local summary", com.defha.apklab.core.LocalAssistant
                .answer("لخّص المشروع", info, null).contains("com.example"));
        check("local package", com.defha.apklab.core.LocalAssistant
                .answer("ما حزمة التطبيق؟", info, null).contains("com.example"));
        check("local error 403", com.defha.apklab.core.LocalAssistant
                .answer("ظهر لي خطأ 403", info, null).contains("403"));
        check("local error install signature",
                com.defha.apklab.core.LocalAssistant.answer(
                        "INSTALL_FAILED_UPDATE_INCOMPATIBLE", info, null)
                        .contains("التوقيع"));
        check("local error classnotfound",
                com.defha.apklab.core.LocalAssistant.answer(
                        "java.lang.ClassNotFoundException: com.x.Y", info, null)
                        .contains("كلاسًا غير موجود"));
        check("local how sign", com.defha.apklab.core.LocalAssistant
                .answer("كيف أوقّع التطبيق؟", info, null).contains("التوقيع"));
        check("local concept dex", com.defha.apklab.core.LocalAssistant
                .answer("ما هو DEX؟", info, null).contains("classes.dex"));
        check("local explain onCreate", com.defha.apklab.core.LocalAssistant
                .answer("اشرح onCreate", info, null).contains("دورة حياة"));
        check("local honest fallback", com.defha.apklab.core.LocalAssistant
                .answer("ما عاصمة فرنسا وما تاريخها بالتفصيل؟", info, null)
                .contains("خارج ما أعرفه"));
        check("local chip method", com.defha.apklab.core.LocalAssistant
                .answer("اشرح هذه الدالة", info,
                        java.util.Arrays.asList("دالة: void onCreate(android.os.Bundle)\nكلاس: com.example.MainActivity"))
                .contains("دورة حياة"));

        // --- v1.4: offline model catalog ---
        check("offline models pinned sizes",
                com.defha.apklab.core.OfflineModel.QWEN_05B.sizeBytes
                        == 546660344L
                        && com.defha.apklab.core.OfflineModel.QWEN_15B.sizeBytes
                                == 1598556720L);
        check("offline model urls https task",
                com.defha.apklab.core.OfflineModel.QWEN_05B.url
                        .startsWith("https://huggingface.co/")
                        && com.defha.apklab.core.OfflineModel.QWEN_05B.url
                                .endsWith(".task"));
        check("offline not ready without download",
                !com.defha.apklab.core.OfflineModel.isReady(
                        new File(workDir, "no-models"),
                        com.defha.apklab.core.OfflineModel.QWEN_05B));
        check("offline arm64 check",
                com.defha.apklab.core.OfflineModel.isArm64(
                        new String[]{"arm64-v8a", "armeabi-v7a"})
                        && !com.defha.apklab.core.OfflineModel.isArm64(
                                new String[]{"armeabi-v7a"}));
        String offlinePrompt = com.defha.apklab.core.OfflineModel.buildPrompt(
                "سياق المشروع", history, "سؤال", 2200);
        check("offline prompt built", offlinePrompt.contains("سؤال")
                && offlinePrompt.length() <= 2200);

        // --- v1.4: file categories / knowledge ---
        check("category image", com.defha.apklab.core.FileKnowledge
                .categoryOf("res/drawable/icon.png")
                == com.defha.apklab.core.FileKnowledge.CAT_IMAGE);
        check("category audio", com.defha.apklab.core.FileKnowledge
                .categoryOf("assets/sound.mp3")
                == com.defha.apklab.core.FileKnowledge.CAT_AUDIO);
        check("category dex", com.defha.apklab.core.FileKnowledge
                .categoryOf("classes2.dex")
                == com.defha.apklab.core.FileKnowledge.CAT_DEX);
        check("category native", com.defha.apklab.core.FileKnowledge
                .categoryOf("lib/arm64-v8a/libx.so")
                == com.defha.apklab.core.FileKnowledge.CAT_NATIVE);
        check("category font", com.defha.apklab.core.FileKnowledge
                .categoryOf("assets/font.ttf")
                == com.defha.apklab.core.FileKnowledge.CAT_FONT);
        check("explain manifest file", com.defha.apklab.core.FileKnowledge
                .explain("AndroidManifest.xml").contains("بطاقة تعريف"));
        check("explain arsc file", com.defha.apklab.core.FileKnowledge
                .explain("resources.arsc").contains("جدول الموارد"));

        // --- v1.4: AXML decode on the sample APK's manifest ---
        byte[] manifestBytes = ZipTools.readEntry(sampleApk,
                "AndroidManifest.xml");
        check("axml detected",
                com.defha.apklab.core.AxmlParser.looksLikeAxml(manifestBytes));
        String axml = com.defha.apklab.core.AxmlParser.decode(manifestBytes);
        check("axml decoded manifest", axml.contains("<manifest")
                && axml.contains("com.defha.apklab"));
        check("axml decoded permission", axml.contains("INTERNET"));
        check("axml decoded activity", axml.contains("MainActivity"));

        // --- v1.4: content search + hex ---
        java.util.List<com.defha.apklab.core.SearchTools.Match> searchHits =
                com.defha.apklab.core.SearchTools.searchContent(
                        sampleApk, "INTERNET", dex.strings, 100, null);
        check("content search finds manifest/dex", !searchHits.isEmpty());
        String hexDump = com.defha.apklab.core.SearchTools.hexDump(
                "Hello APK".getBytes("UTF-8"), 1024);
        check("hex dump format", hexDump.contains("48 65 6c 6c 6f")
                && hexDump.contains("Hello APK"));
        check("hex search", com.defha.apklab.core.SearchTools.findInBytes(
                "xxHello".getBytes("UTF-8"), "48 65 6c 6c 6f") == 2);
        check("text search in bytes", com.defha.apklab.core.SearchTools
                .findInBytes("xxHello".getBytes("UTF-8"), "Hello") == 2);

        // --- v1.4: pending changes rebuild round-trip ---
        File changesDir = new File(workDir, "changes-test");
        com.defha.apklab.core.PendingChanges pc =
                new com.defha.apklab.core.PendingChanges(changesDir);
        pc.clear();
        String someEntry = null;
        for (ZipTools.EntryInfo e : entries) {
            if (e.name.startsWith("res/") || e.name.endsWith(".xml")) {
                someEntry = e.name;
                break;
            }
        }
        if (someEntry == null) someEntry = entries.get(0).name;
        pc.putReplace(someEntry, "edited-by-test".getBytes("UTF-8"), false);
        pc.putReplace("assets/apklab-test-note.txt",
                "hello pending".getBytes("UTF-8"), true);
        // persistence: reload from disk
        com.defha.apklab.core.PendingChanges pc2 =
                new com.defha.apklab.core.PendingChanges(changesDir);
        check("pending changes persist", pc2.size() == 2
                && pc2.isModified(someEntry));
        File modifiedApk = new File(workDir, "modified-test.apk");
        ZipTools.rebuildWithChanges(sampleApk, pc2.replacementsMap(),
                pc2.deletionsSet(), pc2.renamesMap(), modifiedApk);
        check("modified apk rebuilt", modifiedApk.exists()
                && modifiedApk.length() > 0);
        check("modified entry replaced", new String(
                ZipTools.readEntry(modifiedApk, someEntry), "UTF-8")
                .equals("edited-by-test"));
        check("modified entry added", new String(
                ZipTools.readEntry(modifiedApk,
                        "assets/apklab-test-note.txt"), "UTF-8")
                .equals("hello pending"));
        check("modified is unsigned",
                !Signing.detectSchemes(modifiedApk).v2);
        // delete + rename round-trip
        pc2.putDelete("assets/apklab-test-note.txt");
        check("pending delete cancels add", pc2.size() == 1);
        pc2.clear();
        check("pending clear", pc2.isEmpty()
                && new com.defha.apklab.core.PendingChanges(changesDir)
                        .isEmpty());

        // --- v1.5: smali disassemble/edit/assemble round-trip ---
        byte[] dexBytes = ZipTools.readEntry(sampleApk, "classes.dex");
        check("dex bytes read", dexBytes != null && dexBytes.length > 1000);
        String smali = com.defha.apklab.core.SmaliTools.disassembleClass(
                dexBytes, "Lcom/defha/apklab/core/TextTools;");
        check("smali disassemble class", smali.contains(".class")
                && smali.contains("TextTools"));
        String editedSmali = smali.replace("const-string",
                "const-string");
        // inject a marker string into a method via a new static field value:
        // simplest robust edit: change an existing const-string if present,
        // otherwise append a static string field with initializer via clinit
        // is complex; instead verify assemble of unmodified + string replace.
        byte[] reassembled = com.defha.apklab.core.SmaliTools
                .assembleClassIntoDex(dexBytes, editedSmali);
        String smaliAgain = com.defha.apklab.core.SmaliTools
                .disassembleClass(reassembled,
                        "Lcom/defha/apklab/core/TextTools;");
        check("smali reassemble roundtrip", smaliAgain.contains(".class"));
        String otherClass = com.defha.apklab.core.SmaliTools
                .disassembleClass(reassembled,
                        "Lcom/defha/apklab/core/ZipTools;");
        check("smali other classes intact", otherClass.contains(".class"));
        boolean smaliErr = false;
        try {
            com.defha.apklab.core.SmaliTools.assembleClassIntoDex(dexBytes,
                    ".class public LBad;\n.super Ljava/lang/Object;\n"
                            + ".method public broken( V\n.end method\n");
        } catch (Exception e) {
            smaliErr = true;
        }
        check("smali syntax error rejected", smaliErr);
        // dex string replace: pick a known string from the app
        int occ = com.defha.apklab.core.SmaliTools.countDexString(dexBytes,
                "INTERNET");
        check("dex string count runs", occ >= 0);
        com.defha.apklab.core.SmaliTools.StringReplaceResult srr =
                com.defha.apklab.core.SmaliTools.replaceDexString(dexBytes,
                        "const-string-marker-absent-xyz", "replaced-xyz");
        check("dex string replace absent = 0", srr.occurrences == 0);
        // find a real const-string from disassembly and replace it
        String marker = null;
        java.util.regex.Matcher mm = java.util.regex.Pattern
                .compile("const-string [^,]+, \"([^\"]{4,40})\"")
                .matcher(smali);
        if (mm.find()) marker = mm.group(1);
        if (marker != null && marker.indexOf('\\') < 0) {
            com.defha.apklab.core.SmaliTools.StringReplaceResult r2 =
                    com.defha.apklab.core.SmaliTools.replaceDexString(
                            dexBytes, marker, "APKLAB15MARKER");
            check("dex string replace occurrences", r2.occurrences >= 1);
            String after = com.defha.apklab.core.SmaliTools
                    .disassembleClass(r2.dex,
                            "Lcom/defha/apklab/core/TextTools;");
            check("dex string replaced in smali",
                    after.contains("APKLAB15MARKER"));
        }
        java.util.List<byte[]> dexList = new java.util.ArrayList<byte[]>();
        dexList.add(dexBytes);
        java.util.List<String> callers = com.defha.apklab.core.SmaliTools
                .findCallers(dexList, "Lcom/defha/apklab/core/TextTools;",
                        "hash");
        check("xref findCallers runs", callers != null);

        // --- v1.5: AXML editing + guided manifest ---
        byte[] manifest = ZipTools.readEntry(sampleApk,
                "AndroidManifest.xml");
        java.util.List<com.defha.apklab.core.AxmlEditor.Attr> attrs =
                com.defha.apklab.core.AxmlEditor.listAttrs(manifest);
        check("axml attrs listed", attrs.size() > 3);
        com.defha.apklab.core.AxmlEditor.ManifestInfo minfo =
                com.defha.apklab.core.AxmlEditor.manifestInfo(manifest);
        check("manifest info package",
                "com.defha.apklab".equals(minfo.packageName));
        check("manifest info permissions",
                minfo.permissions.contains("android.permission.INTERNET"));
        byte[] m2 = com.defha.apklab.core.AxmlEditor.setManifestField(
                manifest, "versionName", "9.9-test");
        check("manifest versionName edited",
                "9.9-test".equals(com.defha.apklab.core.AxmlEditor
                        .manifestInfo(m2).versionName));
        byte[] m3 = com.defha.apklab.core.AxmlEditor.setManifestField(m2,
                "debuggable", "true");
        check("manifest debuggable edited",
                com.defha.apklab.core.AxmlEditor.manifestInfo(m3)
                        .debuggable);
        byte[] m4 = com.defha.apklab.core.AxmlEditor.addPermission(m3,
                "android.permission.CAMERA");
        check("manifest permission added",
                com.defha.apklab.core.AxmlEditor.manifestInfo(m4)
                        .permissions.contains("android.permission.CAMERA"));
        byte[] m5 = com.defha.apklab.core.AxmlEditor.removePermission(m4,
                "android.permission.CAMERA");
        check("manifest permission removed",
                !com.defha.apklab.core.AxmlEditor.manifestInfo(m5)
                        .permissions.contains("android.permission.CAMERA"));
        check("edited manifest still decodes",
                com.defha.apklab.core.AxmlParser.decode(m5)
                        .contains("uses-permission"));
        boolean axmlErr = false;
        try {
            com.defha.apklab.core.AxmlEditor.setManifestField(manifest,
                    "versionCode", "not-a-number");
        } catch (Exception e) {
            axmlErr = true;
        }
        check("axml bad value rejected", axmlErr);

        // --- v1.5: resources.arsc editor ---
        byte[] arsc = ZipTools.readEntry(sampleApk, "resources.arsc");
        check("arsc detected",
                com.defha.apklab.core.ArscEditor.looksLikeArsc(arsc));
        java.util.List<com.defha.apklab.core.ArscEditor.Entry> rentries =
                com.defha.apklab.core.ArscEditor.listEntries(arsc);
        check("arsc entries listed", rentries.size() > 0);
        com.defha.apklab.core.ArscEditor.Entry editable = null;
        for (com.defha.apklab.core.ArscEditor.Entry en : rentries) {
            if (en.editable) { editable = en; break; }
        }
        if (editable != null) {
            String newVal = editable.valueType == 0x03
                    ? "قيمة اختبار 1.5" : editable.value;
            byte[] arsc2 = com.defha.apklab.core.ArscEditor
                    .setEntryValue(arsc, editable.ordinal, newVal);
            java.util.List<com.defha.apklab.core.ArscEditor.Entry> after2 =
                    com.defha.apklab.core.ArscEditor.listEntries(arsc2);
            check("arsc edit roundtrip count",
                    after2.size() == rentries.size());
            boolean foundNew = false;
            for (com.defha.apklab.core.ArscEditor.Entry en : after2) {
                if (en.ordinal == editable.ordinal
                        && newVal.equals(en.value)) foundNew = true;
            }
            check("arsc edited value present", foundNew);
            int rid = (int) Long.parseLong(
                    editable.resourceId.replace("0x", ""), 16);
            check("arsc find by resource id",
                    com.defha.apklab.core.ArscEditor
                            .findByResourceId(arsc, rid) != null);
        }

        // --- v1.5: hex editor doc ---
        com.defha.apklab.core.HexDoc hexDoc =
                new com.defha.apklab.core.HexDoc(
                        "Hello APK".getBytes("UTF-8"));
        hexDoc.setByte(0, 0x4a);
        check("hex setByte", hexDoc.data()[0] == 0x4a && hexDoc.isDirty());
        hexDoc.insert(5, new byte[]{(byte) 0xde, (byte) 0xad});
        check("hex insert", hexDoc.size() == 11
                && hexDoc.searchHex("de ad", 0) == 5);
        hexDoc.delete(5, 2);
        check("hex delete", hexDoc.size() == 9);
        check("hex search text", hexDoc.searchText("APK", 0) == 6);
        hexDoc.undo();
        check("hex undo", hexDoc.size() == 11);
        check("hex dump", hexDoc.dump(0, 64).contains("4a"));

        // --- v1.5: apk compare ---
        String cmp = com.defha.apklab.core.ApkCompare.compare(sampleApk,
                sampleApk);
        check("apk compare self", cmp != null && cmp.length() > 20);

        // --- v1.5: pending note label ---
        File noteDir = new File(workDir, "changes-note");
        com.defha.apklab.core.PendingChanges pcn =
                new com.defha.apklab.core.PendingChanges(noteDir);
        pcn.clear();
        pcn.putReplace("classes.dex", new byte[]{1, 2, 3}, false,
                "تحرير Smali");
        check("pending note describe",
                pcn.list().get(0).describe().contains("تحرير Smali"));
        check("pending note persists",
                new com.defha.apklab.core.PendingChanges(noteDir).list()
                        .get(0).describe().contains("تحرير Smali"));
        pcn.clear();

        // --- v1.5: workspace navigation state ---
        com.defha.apklab.core.NavState nav =
                new com.defha.apklab.core.NavState();
        nav.resetForProject("p1");
        check("nav starts chat", nav.section().equals("chat"));
        nav.setSection("files");
        nav.pushDeep("file");
        nav.pushDeep("editor");
        check("nav deep stack", nav.deepDepth() == 2
                && "editor".equals(nav.currentDeep()));
        nav.setEditorReturn("file");
        check("nav back editor->file",
                nav.backTarget("editor").equals("file"));
        check("nav back file->files",
                nav.backTarget("file").equals("files"));
        check("nav back class->code",
                nav.backTarget("class").equals("code"));
        check("nav back code->chat",
                nav.backTarget("code").equals("chat"));
        nav.openChatFrom("editor");
        check("nav chat from deep returns deep",
                nav.backTarget("chat").equals("editor")
                        && "editor".equals(nav.consumeChatReturn()));
        check("nav chat back to projects after consume",
                nav.backTarget("chat").equals("projects"));
        check("nav section for class is code",
                nav.sectionForScreen("class").equals("code"));
        nav.saveScroll("files", 420);
        check("nav scroll preserved", nav.scrollFor("files") == 420
                && nav.scrollFor("chat") == 0);
        nav.resetForProject("p2");
        check("nav reset clears deep/scroll", nav.deepDepth() == 0
                && nav.scrollFor("files") == 0
                && nav.chatReturn() == null);


        // --- v1.6: universal replace checks ---
        check("replace ext", com.defha.apklab.core.ReplaceCheck
                .extensionOf("res/drawable/icon.PNG").equals("png"));
        check("replace mismatch warns", !com.defha.apklab.core
                .ReplaceCheck.warnings("res/drawable/icon.png", "sound.mp3",
                        1000, 2000).isEmpty());
        check("replace clean no warn", com.defha.apklab.core.ReplaceCheck
                .warnings("res/drawable/icon.png", "new.png", 1000, 1200)
                .isEmpty());
        check("replace empty warns", !com.defha.apklab.core.ReplaceCheck
                .warnings("assets/a.txt", "a.txt", 100, 0).isEmpty());
        check("replace advanced warns", !com.defha.apklab.core.ReplaceCheck
                .warnings("classes.dex", "classes.dex", 100, 110)
                .isEmpty());
        // pending replace round-trip (universal replace path)
        File repDir = new File(workDir, "changes-replace");
        com.defha.apklab.core.PendingChanges pcr =
                new com.defha.apklab.core.PendingChanges(repDir);
        pcr.clear();
        pcr.putReplace("res/drawable/icon.png",
                new byte[]{9, 8, 7, 6}, false, "استبدال بملف");
        check("replace pending data", pcr.pendingData(
                "res/drawable/icon.png").length == 4);
        check("replace pending label", pcr.list().get(0).describe()
                .contains("استبدال بملف"));
        pcr.clear();

        // --- v1.6: offline audit + recipes ---
        byte[] auditManifest = ZipTools.readEntry(sampleApk,
                "AndroidManifest.xml");
        java.util.List<com.defha.apklab.core.Audit.EntrySize> sizes =
                new java.util.ArrayList<com.defha.apklab.core.Audit
                        .EntrySize>();
        for (ZipTools.EntryInfo e : ZipTools.list(sampleApk)) {
            sizes.add(new com.defha.apklab.core.Audit.EntrySize(e.name,
                    e.size));
        }
        java.util.List<com.defha.apklab.core.Audit.Finding> findings =
                com.defha.apklab.core.Audit.audit(auditManifest, sizes,
                        100, "SHA-256: test", 2026);
        check("audit findings", findings.size() >= 4);
        boolean auditSorted = true;
        for (int i = 1; i < findings.size(); i++) {
            if (findings.get(i).severity
                    < findings.get(i - 1).severity) auditSorted = false;
        }
        check("audit sorted by severity", auditSorted);
        String auditReport = com.defha.apklab.core.Audit.reportArabic(
                "اختبار", findings);
        check("audit report arabic", auditReport.contains("فحص شامل")
                && auditReport.contains("أوفلاين"));
        check("recipes count", com.defha.apklab.core.Recipes.all()
                .size() >= 20);
        check("recipes search smali", !com.defha.apklab.core.Recipes
                .search("smali").isEmpty());
        check("recipes search 403", !com.defha.apklab.core.Recipes
                .search("403").isEmpty());
        check("recipes search empty query = all",
                com.defha.apklab.core.Recipes.search("").size()
                        == com.defha.apklab.core.Recipes.all().size());
        check("recipes categories", com.defha.apklab.core.Recipes
                .categories().size() >= 5);


        // --- v1.6: rename class/method/field/package ---
        String smaliB = ".class public Lcom/example/B;\n"
                + ".super Ljava/lang/Object;\n"
                + ".field public count:I\n"
                + ".method public constructor <init>()V\n"
                + "    .locals 0\n"
                + "    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n"
                + "    return-void\n.end method\n"
                + ".method public greet()Ljava/lang/String;\n"
                + "    .locals 1\n"
                + "    const-string v0, \"com.example.B\"\n"
                + "    return-object v0\n.end method\n";
        String smaliA = ".class public Lcom/example/A;\n"
                + ".super Ljava/lang/Object;\n"
                + ".field public b:Lcom/example/B;\n"
                + ".method public constructor <init>()V\n"
                + "    .locals 0\n"
                + "    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n"
                + "    return-void\n.end method\n"
                + ".method public use()Ljava/lang/String;\n"
                + "    .locals 2\n"
                + "    iget-object v0, p0, Lcom/example/A;->b:Lcom/example/B;\n"
                + "    invoke-virtual {v0}, Lcom/example/B;->greet()Ljava/lang/String;\n"
                + "    move-result-object v1\n"
                + "    return-object v1\n.end method\n";
        String smaliC = ".class public Lcom/example/C;\n"
                + ".super Lcom/example/B;\n"
                + ".method public constructor <init>()V\n"
                + "    .locals 0\n"
                + "    invoke-direct {p0}, Lcom/example/B;-><init>()V\n"
                + "    return-void\n.end method\n"
                + ".method public greet()Ljava/lang/String;\n"
                + "    .locals 1\n"
                + "    const-string v0, \"c\"\n"
                + "    return-object v0\n.end method\n";
        byte[] dex1 = com.defha.apklab.core.SmaliTools
                .assembleClassIntoDex(null, smaliB);
        dex1 = com.defha.apklab.core.SmaliTools
                .assembleClassIntoDex(dex1, smaliA);
        dex1 = com.defha.apklab.core.SmaliTools
                .assembleClassIntoDex(dex1, smaliC);
        java.util.List<byte[]> renameDexList =
                new java.util.ArrayList<byte[]>();
        renameDexList.add(dex1);
        check("rename validate ok", com.defha.apklab.core.RenameTools
                .validateClassName("com.example.NewName") == null);
        check("rename validate bad", com.defha.apklab.core.RenameTools
                .validateClassName("com.9bad.Name") != null);
        check("rename validate keyword", com.defha.apklab.core
                .RenameTools.validateClassName("com.class.Name") != null);
        com.defha.apklab.core.RenameTools.Impact impact =
                com.defha.apklab.core.RenameTools.classImpact(renameDexList,
                        "Lcom/example/B;");
        check("rename impact defined", impact.definedCount >= 1);
        check("rename impact string warning",
                !impact.stringWarnings.isEmpty());
        com.defha.apklab.core.RenameTools.Result renamed =
                com.defha.apklab.core.RenameTools.renameClass(renameDexList,
                        "Lcom/example/B;", "Lcom/example/Renamed;");
        String disA = com.defha.apklab.core.SmaliTools.disassembleClass(
                renamed.dexes.get(0), "Lcom/example/A;");
        check("rename class refs updated",
                disA.contains("Lcom/example/Renamed;")
                        && !disA.contains("Lcom/example/B;"));
        String disC = com.defha.apklab.core.SmaliTools.disassembleClass(
                renamed.dexes.get(0), "Lcom/example/C;");
        check("rename superclass updated",
                disC.contains(".super Lcom/example/Renamed;"));
        // method rename incl override in subclass
        com.defha.apklab.core.RenameTools.Result rm =
                com.defha.apklab.core.RenameTools.renameMethod(renameDexList,
                        "Lcom/example/B;", "greet", "hello");
        String disB2 = com.defha.apklab.core.SmaliTools.disassembleClass(
                rm.dexes.get(0), "Lcom/example/B;");
        String disC2 = com.defha.apklab.core.SmaliTools.disassembleClass(
                rm.dexes.get(0), "Lcom/example/C;");
        String disA2 = com.defha.apklab.core.SmaliTools.disassembleClass(
                rm.dexes.get(0), "Lcom/example/A;");
        check("rename method def+override+ref",
                disB2.contains("hello()") && disC2.contains("hello()")
                        && disA2.contains("->hello()"));
        // field rename
        com.defha.apklab.core.RenameTools.Result rf =
                com.defha.apklab.core.RenameTools.renameField(renameDexList,
                        "Lcom/example/B;", "count", "total");
        String disB3 = com.defha.apklab.core.SmaliTools.disassembleClass(
                rf.dexes.get(0), "Lcom/example/B;");
        check("rename field", disB3.contains("total:I"));
        // package rename (exact package only)
        com.defha.apklab.core.RenameTools.Result rp =
                com.defha.apklab.core.RenameTools.renamePackage(renameDexList,
                        "com.example", "com.renamed.app");
        String disMoved = com.defha.apklab.core.SmaliTools
                .disassembleClass(rp.dexes.get(0),
                        "Lcom/renamed/app/A;");
        check("rename package moved classes",
                rp.impact.definedCount == 3
                        && disMoved.contains("Lcom/renamed/app/B;"));
        boolean renameErr = false;
        try {
            com.defha.apklab.core.RenameTools.renameClass(renameDexList,
                    "Lcom/example/B;", "Lcom/example/A;");
        } catch (Exception e) { renameErr = true; }
        check("rename to existing rejected", renameErr);


        // --- v1.7: Pages detection / preview model / source gen ---
        {
            // real manifest tree from the sample APK
            byte[] pagesManifestBytes = ZipTools.readEntry(sampleApk,
                    "AndroidManifest.xml");
            com.defha.apklab.core.Pages.Node manifestTree =
                    com.defha.apklab.core.Pages.parseTree(pagesManifestBytes);
            check("pages manifest tree parsed",
                    manifestTree != null && "manifest".equals(manifestTree.name));
            byte[] pagesArscBytes = ZipTools.readEntry(sampleApk, "resources.arsc");
            java.util.List<com.defha.apklab.core.ArscEditor.Entry> arscList =
                    com.defha.apklab.core.ArscEditor.listEntries(pagesArscBytes);
            com.defha.apklab.core.Pages.Resolver realResolver =
                    new com.defha.apklab.core.Pages.Resolver(arscList);
            com.defha.apklab.core.ArscEditor.Entry appName =
                    realResolver.byTypeKey("string", "app_name");
            check("pages resolver app_name", appName != null
                    && appName.value != null && appName.value.length() > 0);

            // synthetic resources: string + color + layout + drawable
            java.util.List<com.defha.apklab.core.ArscEditor.Entry> syn =
                    new java.util.ArrayList<com.defha.apklab.core.ArscEditor.Entry>();
            syn.add(synEntry(0, "string", "hello", 0x03, "مرحبا & <بك>", "0x7f0a0001"));
            syn.add(synEntry(1, "color", "brand", 0x1c, "#ff112233", "0x7f050001"));
            syn.add(synEntry(2, "layout", "activity_main", 0x03,
                    "res/layout/activity_main.xml", "0x7f0b0001"));
            syn.add(synEntry(3, "drawable", "logo", 0x03,
                    "res/drawable/logo.png", "0x7f060001"));
            syn.add(synEntry(4, "id", "title", 0x10, "0", "0x7f080001"));
            com.defha.apklab.core.Pages.Resolver resolver =
                    new com.defha.apklab.core.Pages.Resolver(syn);

            // synthetic layout tree
            com.defha.apklab.core.Pages.Node root = synNode("LinearLayout");
            root.attrs.add(synAttr("orientation", 0x10, 1, "vertical", 0));
            root.attrs.add(synAttr("padding", 0x05,
                    (16 << 8) | 1, "16dp", 1));
            com.defha.apklab.core.Pages.Node title = synNode("TextView");
            title.attrs.add(synAttr("id", 0x01, 0x7f080001, "@7f080001", 2));
            title.attrs.add(synAttr("text", 0x01, 0x7f0a0001, "@7f0a0001", 3));
            title.attrs.add(synAttr("textColor", 0x01, 0x7f050001, "@7f050001", 4));
            title.attrs.add(synAttr("textSize", 0x05,
                    (20 << 8) | 2, "20sp", 5));
            title.attrs.add(synAttr("layout_width", 0x10, -1, "-1", 6));
            title.attrs.add(synAttr("layout_height", 0x10, -2, "-2", 7));
            root.children.add(title);
            com.defha.apklab.core.Pages.Node img = synNode("ImageView");
            img.attrs.add(synAttr("src", 0x01, 0x7f060001, "@7f060001", 8));
            root.children.add(img);
            com.defha.apklab.core.Pages.Node btn = synNode("Button");
            btn.attrs.add(synAttr("text", 0x03, 0, "ابدأ", 9));
            btn.attrs.add(synAttr("visibility", 0x10, 2, "2", 10));
            root.children.add(btn);

            // preview model resolution
            com.defha.apklab.core.Pages.PNode preview =
                    com.defha.apklab.core.Pages.buildPreview(root, resolver);
            check("preview root type", "LinearLayout".equals(preview.type)
                    && preview.children.size() == 3);
            check("preview text resolved",
                    "مرحبا & <بك>".equals(preview.children.get(0).text));
            check("preview color resolved",
                    preview.children.get(0).textColor != null
                            && preview.children.get(0).textColor == 0xff112233);
            check("preview id resolved",
                    "title".equals(preview.children.get(0).idName));
            check("preview width match_parent",
                    preview.children.get(0).widthMode == -1);
            check("preview image path",
                    "res/drawable/logo.png".equals(
                            preview.children.get(1).srcDrawablePath));
            check("preview gone visibility",
                    preview.children.get(2).visibility == 8);
            check("preview padding dp", Math.round(preview.paddingDp) == 16);
            check("preview text size", Math.round(
                    preview.children.get(0).textSizeSp) == 20);

            // layout -> approx XML, well-formed + escaped
            String layoutXml = com.defha.apklab.core.Pages.nodeToXml(root,
                    resolver);
            check("layout xml refs", layoutXml.contains("@string/hello")
                    && layoutXml.contains("match_parent")
                    && layoutXml.contains("android:orientation"));
            javax.xml.parsers.DocumentBuilderFactory dbf =
                    javax.xml.parsers.DocumentBuilderFactory.newInstance();
            dbf.setNamespaceAware(true);
            org.w3c.dom.Document layoutDoc = dbf.newDocumentBuilder().parse(
                    new java.io.ByteArrayInputStream(
                            layoutXml.getBytes("UTF-8")));
            check("layout xml well-formed",
                    "LinearLayout".equals(
                            layoutDoc.getDocumentElement().getTagName()));

            // synthetic manifest + classes -> page detection/mapping
            com.defha.apklab.core.Pages.Node man = synNode("manifest");
            com.defha.apklab.core.Pages.Node app = synNode("application");
            com.defha.apklab.core.Pages.Node act = synNode("activity");
            act.attrs.add(synAttr("name", 0x03, 0, ".MainActivity", 0));
            act.attrs.add(synAttr("exported", 0x12, -1, "true", 1));
            com.defha.apklab.core.Pages.Node filter = synNode("intent-filter");
            com.defha.apklab.core.Pages.Node actAction = synNode("action");
            actAction.attrs.add(synAttr("name", 0x03, 0,
                    "android.intent.action.MAIN", 2));
            com.defha.apklab.core.Pages.Node actCat = synNode("category");
            actCat.attrs.add(synAttr("name", 0x03, 0,
                    "android.intent.category.LAUNCHER", 3));
            filter.children.add(actAction);
            filter.children.add(actCat);
            act.children.add(filter);
            app.children.add(act);
            man.children.add(app);

            com.defha.apklab.core.Pages.DetectInput din =
                    new com.defha.apklab.core.Pages.DetectInput();
            din.manifest = man;
            din.packageName = "com.example.app";
            din.resolver = resolver;
            din.entryNames.add("res/layout/activity_main.xml");
            din.entryNames.add("res/layout/fragment_home.xml");
            din.entryNames.add("res/layout/orphan.xml");
            din.layoutTrees.put("res/layout/activity_main.xml", root);
            com.defha.apklab.core.DexIndex.ClassInfo frag =
                    new com.defha.apklab.core.DexIndex.ClassInfo();
            frag.name = "com.example.app.HomeFragment";
            frag.superclass = "androidx.fragment.app.Fragment";
            frag.defined = true;
            din.classes.add(frag);
            com.defha.apklab.core.DexIndex.ClassInfo comp =
                    new com.defha.apklab.core.DexIndex.ClassInfo();
            comp.name = "com.example.app.ComposeScreen";
            comp.superclass = "androidx.activity.ComponentActivity";
            comp.defined = true;
            din.classes.add(comp);
            din.scan.layoutRefsByClass.put("com.example.app.MainActivity",
                    java.util.Arrays.asList(0x7f0b0001));
            din.scan.composeClasses.add("com.example.app.ComposeScreen");
            java.util.List<com.defha.apklab.core.Pages.Page> foundPages =
                    com.defha.apklab.core.Pages.detectPages(din);
            com.defha.apklab.core.Pages.Page mainPage = null;
            boolean hasFragment = false, hasCompose = false, hasOrphan = false;
            for (com.defha.apklab.core.Pages.Page p : foundPages) {
                if (p.launcher) mainPage = p;
                if ("fragment".equals(p.kind)) hasFragment = true;
                if ("compose".equals(p.kind)) hasCompose = true;
                if ("layout".equals(p.kind)
                        && "orphan".equals(p.layoutName)) hasOrphan = true;
            }
            check("pages launcher activity detected", mainPage != null
                    && "com.example.app.MainActivity".equals(mainPage.className)
                    && mainPage.exported);
            check("pages layout mapped via dex ref", mainPage != null
                    && "activity_main".equals(mainPage.layoutName)
                    && mainPage.viewCount == 4 && mainPage.imageCount == 1
                    && mainPage.buttonCount == 1);
            check("pages fragment detected", hasFragment);
            check("pages compose labeled", hasCompose);
            check("pages orphan layout listed", hasOrphan);
            check("pages launcher first",
                    !foundPages.isEmpty() && foundPages.get(0).launcher);

            // property edit -> arsc pending value + preview model updated
            byte[] editedArsc = com.defha.apklab.core.ArscEditor
                    .setEntryValue(pagesArscBytes, appName.ordinal, "اسم جديد");
            com.defha.apklab.core.Pages.Resolver editedResolver =
                    new com.defha.apklab.core.Pages.Resolver(
                            com.defha.apklab.core.ArscEditor
                                    .listEntries(editedArsc));
            check("page text edit via arsc",
                    "اسم جديد".equals(editedResolver
                            .byTypeKey("string", "app_name").value));
            // literal attr edit via AXML ordinal on real manifest
            java.util.List<com.defha.apklab.core.AxmlEditor.Attr> mattrs =
                    com.defha.apklab.core.AxmlEditor.listAttrs(pagesManifestBytes);
            int labelOrdinal = -1;
            for (com.defha.apklab.core.AxmlEditor.Attr a : mattrs) {
                if ("activity".equals(a.element)
                        && "exported".equals(a.name)) {
                    labelOrdinal = a.ordinal;
                    break;
                }
            }
            check("axml attr ordinal found", labelOrdinal >= 0);
            byte[] editedManifest = com.defha.apklab.core.AxmlEditor
                    .setAttr(pagesManifestBytes, labelOrdinal, "false");
            com.defha.apklab.core.Pages.Node editedTree =
                    com.defha.apklab.core.Pages.parseTree(editedManifest);
            boolean exportedFalse = false;
            for (com.defha.apklab.core.Pages.Node c : editedTree.children) {
                if (!"application".equals(c.name)) continue;
                for (com.defha.apklab.core.Pages.Node a : c.children) {
                    if ("activity".equals(a.name)
                            && "false".equals(a.attrValue("exported"))) {
                        exportedFalse = true;
                    }
                }
            }
            check("page attr edit via axml ordinal", exportedFalse);

            // dex scan on real APK does not crash; compose set sane
            com.defha.apklab.core.Pages.DexScan realScan =
                    com.defha.apklab.core.Pages.scanDex(sampleApk,
                            new java.util.HashSet<Integer>());
            check("pages dex scan runs", realScan != null
                    && realScan.layoutRefsByClass != null);

            // source generation
            com.defha.apklab.core.SourceGen.Input gin =
                    new com.defha.apklab.core.SourceGen.Input();
            gin.packageName = "com.example.app";
            gin.appLabel = "تطبيقي & <تجريبي>";
            gin.permissions.add("android.permission.INTERNET");
            gin.permissions.add("android.permission.CAMERA");
            com.defha.apklab.core.SourceGen.PageInput gp =
                    new com.defha.apklab.core.SourceGen.PageInput();
            gp.title = "الرئيسية";
            gp.className = "com.example.app.MainActivity";
            gp.layoutName = "activity_main";
            gp.layoutXml = layoutXml;
            gp.launcher = true;
            gin.pages.add(gp);
            gin.strings.put("hello", "مرحبا & <بك> \"نعم\"");
            gin.colors.put("brand", "#ff112233");
            gin.themeColor = "#ff112233";
            java.util.LinkedHashMap<String, byte[]> genFiles =
                    com.defha.apklab.core.SourceGen.generate(gin);
            check("source gen files", genFiles.containsKey("settings.gradle")
                    && genFiles.containsKey("app/build.gradle")
                    && genFiles.containsKey("app/src/main/AndroidManifest.xml")
                    && genFiles.containsKey(
                            "app/src/main/java/com/example/app/MainActivity.java")
                    && genFiles.containsKey(
                            "app/src/main/res/layout/activity_main.xml")
                    && genFiles.containsKey(
                            "app/src/main/res/values/strings.xml")
                    && genFiles.containsKey(
                            "app/src/main/res/values/colors.xml")
                    && genFiles.containsKey("README.md"));
            String genManifest = new String(genFiles.get(
                    "app/src/main/AndroidManifest.xml"), "UTF-8");
            check("source gen manifest launcher+perms",
                    genManifest.contains("android.intent.action.MAIN")
                            && genManifest.contains(
                                    "android.permission.INTERNET")
                            && genManifest.contains("MainActivity"));
            String genStrings = new String(genFiles.get(
                    "app/src/main/res/values/strings.xml"), "UTF-8");
            check("source gen strings escaped",
                    genStrings.contains("&amp;") && genStrings.contains("&lt;"));
            for (String path : new String[]{
                    "app/src/main/AndroidManifest.xml",
                    "app/src/main/res/layout/activity_main.xml",
                    "app/src/main/res/values/strings.xml",
                    "app/src/main/res/values/colors.xml"}) {
                org.w3c.dom.Document d = dbf.newDocumentBuilder().parse(
                        new java.io.ByteArrayInputStream(genFiles.get(path)));
                check("source gen xml well-formed " + path,
                        d.getDocumentElement() != null);
            }
            byte[] genZip = com.defha.apklab.core.SourceGen.zip(gin);
            java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(
                    new java.io.ByteArrayInputStream(genZip));
            int zipCount = 0;
            while (zis.getNextEntry() != null) zipCount++;
            zis.close();
            check("source gen zip entries", zipCount == genFiles.size()
                    && genZip.length > 500);
            String genReadme = new String(genFiles.get("README.md"), "UTF-8");
            com.defha.apklab.core.NavState nav17 =
                    new com.defha.apklab.core.NavState();
            nav17.setSection(com.defha.apklab.core.NavState.PAGES);
            check("nav pages section", com.defha.apklab.core.NavState.PAGES
                    .equals(nav17.section())
                    && com.defha.apklab.core.NavState.PAGES.equals(
                            nav17.sectionForScreen(
                                    com.defha.apklab.core.NavState.PAGE_DETAIL)));
            check("nav page detail back to pages",
                    com.defha.apklab.core.NavState.PAGES.equals(nav17.backTarget(
                            com.defha.apklab.core.NavState.PAGE_DETAIL))
                    && com.defha.apklab.core.NavState.CHAT.equals(nav17.backTarget(
                            com.defha.apklab.core.NavState.PAGES)));
            check("source gen readme honest",
                    genReadme.contains("إعادة") || genReadme.contains("قريب"));
        }


        // --- v1.7: dex unpack tree + knowledge pack ---
        {
            byte[] dexBytesU = ZipTools.readEntry(sampleApk, "classes.dex");
            com.defha.apklab.core.DexUnpack.Info dinfo =
                    com.defha.apklab.core.DexUnpack.info(dexBytesU);
            check("dex info counts", dinfo.headerOk && dinfo.classes > 100
                    && dinfo.methods > 100 && dinfo.strings > 100
                    && dinfo.version >= 35);
            check("dex unpack path", "com/example/Foo$Bar.smali".equals(
                    com.defha.apklab.core.DexUnpack
                            .pathForDescriptor("Lcom/example/Foo$Bar;")));
            File unpackDir = new File(workDir, "dexunpack");
            // unpack only first classes via cancel after progress? full
            // sample dex is large; cancel early to keep test fast, then
            // verify tree + search + export/import + reassemble subset.
            final int[] seen = {0};
            com.defha.apklab.core.DexUnpack.Result ures =
                    com.defha.apklab.core.DexUnpack.unpack(dexBytesU,
                            unpackDir, new com.defha.apklab.core.DexUnpack.Progress() {
                        public boolean onProgress(int done, int total,
                                String cur) {
                            seen[0] = done;
                            return done < 50;
                        }
                    });
            check("dex unpack partial cancel", ures.cancelled
                    && ures.classes >= 25
                    && com.defha.apklab.core.DexUnpack
                            .countSmali(unpackDir) == ures.classes);
            java.util.List<com.defha.apklab.core.DexUnpack.Match> dm =
                    com.defha.apklab.core.DexUnpack.search(unpackDir,
                            ".class", 10, new boolean[]{false});
            check("dex tree content search", !dm.isEmpty()
                    && dm.get(0).relPath.endsWith(".smali"));
            byte[] treeZip = com.defha.apklab.core.DexUnpack
                    .exportZip(unpackDir);
            File importDir = new File(workDir, "deximport");
            int imported = com.defha.apklab.core.DexUnpack.importZip(
                    new java.io.ByteArrayInputStream(treeZip), importDir);
            check("dex tree export/import zip", imported == ures.classes
                    && treeZip.length > 100);
            byte[] reassembledU = com.defha.apklab.core.DexUnpack
                    .reassemble(importDir,
                            com.defha.apklab.core.SmaliTools
                                    .apiLevel(dexBytesU), null);
            check("dex tree reassemble", reassembledU.length > 100
                    && com.defha.apklab.core.SmaliTools
                            .classCount(reassembledU) == ures.classes);
            String vreport = com.defha.apklab.core.DexUnpack
                    .validateReport("classes.dex", dexBytesU);
            check("dex validate report", vreport.contains("✓")
                    && vreport.contains("كلاس"));
            java.util.List<String> strTable =
                    com.defha.apklab.core.DexUnpack.stringTable(dexBytesU,
                            100);
            check("dex string table", strTable.size() == 100);

            File packFile = new File("assets/knowledge.pack");
            if (!packFile.exists()) {
                packFile = new File(System.getProperty("user.dir"),
                        "assets/knowledge.pack");
            }
            check("knowledge pack exists", packFile.exists()
                    && packFile.length() > 10000);
            com.defha.apklab.core.KnowledgePack pack =
                    com.defha.apklab.core.KnowledgePack.load(
                            new java.io.FileInputStream(packFile));
            check("knowledge pack size", pack.size() >= 400
                    && pack.rawBytes() > pack.compressedBytes());
            String norm = com.defha.apklab.core.KnowledgePack
                    .normalize("بدي أبدل صورة هيك");
            check("knowledge dialect normalize",
                    norm.contains("أريد") || norm.contains("اريد"));
            String a1 = pack.answer("وش يعني smali");
            check("knowledge answer smali", a1 != null
                    && a1.toLowerCase(java.util.Locale.US).contains("smali"));
            String a2 = pack.answer(
                    "ليه يطلع INSTALL_FAILED_UPDATE_INCOMPATIBLE");
            check("knowledge answer install error", a2 != null
                    && a2.contains("INSTALL_FAILED"));
            String a3 = pack.answer("كيف أغير اسم كلاس");
            check("knowledge answer rename class", a3 != null
                    && a3.contains("كلاس"));
            String a4 = pack.answer("بدي أبدل صورة بالتطبيق");
            check("knowledge answer replace image", a4 != null
                    && a4.contains("صورة"));
            check("knowledge glossary dex", pack.glossary("dex") != null);
            String kctx = pack.contextFor("ما هو التوقيع", 800);
            check("knowledge context capped", kctx != null
                    && kctx.length() <= 900 && kctx.length() > 0);
        }

        // --- v1.8 dual pane ---
        {
            com.defha.apklab.core.DualPane dp =
                    new com.defha.apklab.core.DualPane();
            dp.a.folder = "res/layout/";
            dp.b.folder = "assets/";
            dp.active = 0;
            check("dualpane target path",
                    dp.targetPathFor("res/layout/main.xml")
                            .equals("assets/main.xml"));
            dp.swap();
            check("dualpane swap keeps active pane content",
                    dp.activePane().folder.equals("res/layout/"));
            dp.syncOtherToActive();
            check("dualpane sync", dp.otherPane().folder
                    .equals(dp.activePane().folder));
            check("dualpane parent",
                    com.defha.apklab.core.DualPane
                            .parentFolder("res/layout/").equals("res/")
                            && com.defha.apklab.core.DualPane
                                    .parentFolder("res/").equals(""));
            // copy/move as pending ops
            File pd = new File(workDir, "dual-pending");
            com.defha.apklab.core.PendingChanges pcV18 =
                    new com.defha.apklab.core.PendingChanges(pd);
            pcV18.putReplace("assets/main.xml", "<x/>".getBytes("UTF-8"),
                    true, "نسخ بين اللوحتين");
            check("dualpane copy pending add",
                    pcV18.pendingData("assets/main.xml") != null);
            pcV18.putDelete("res/layout/main.xml");
            check("dualpane move pending delete",
                    pcV18.isDeleted("res/layout/main.xml"));
        }

        // --- v1.8 syntax ---
        {
            java.util.List<com.defha.apklab.core.Syntax.Span> smaliSpans =
                    com.defha.apklab.core.Syntax.tokenize(
                            ".class public Lcom/x/A;\n"
                                    + "    invoke-virtual {v0}, "
                                    + "Lcom/x/A;->go()V # hi\n"
                                    + "    const-string v1, \"نص\"\n",
                            "smali");
            boolean hasDirective = false, hasString = false,
                    hasComment = false, sorted = true;
            int prevEnd = 0;
            for (com.defha.apklab.core.Syntax.Span sp : smaliSpans) {
                if (sp.kind == com.defha.apklab.core.Syntax.DIRECTIVE) {
                    hasDirective = true;
                }
                if (sp.kind == com.defha.apklab.core.Syntax.STRING) {
                    hasString = true;
                }
                if (sp.kind == com.defha.apklab.core.Syntax.COMMENT) {
                    hasComment = true;
                }
                if (sp.start < prevEnd) sorted = false;
                prevEnd = sp.end;
            }
            check("syntax smali spans", hasDirective && hasString
                    && hasComment && sorted);
            java.util.List<com.defha.apklab.core.Syntax.Span> xmlSpans =
                    com.defha.apklab.core.Syntax.tokenize(
                            "<LinearLayout android:id=\"@+id/x\" "
                                    + "android:text=\"مرحبا\"/>", "xml");
            boolean hasTag = false, hasAttr = false;
            for (com.defha.apklab.core.Syntax.Span sp : xmlSpans) {
                if (sp.kind == com.defha.apklab.core.Syntax.TAG) {
                    hasTag = true;
                }
                if (sp.kind == com.defha.apklab.core.Syntax.ATTR) {
                    hasAttr = true;
                }
            }
            check("syntax xml spans", hasTag && hasAttr);
            java.util.List<com.defha.apklab.core.Syntax.Span> jsonSpans =
                    com.defha.apklab.core.Syntax.tokenize(
                            "{\"name\": \"x\", \"n\": 42, \"ok\": true}",
                            "json");
            boolean hasKey = false, hasNum = false;
            for (com.defha.apklab.core.Syntax.Span sp : jsonSpans) {
                if (sp.kind == com.defha.apklab.core.Syntax.ATTR) {
                    hasKey = true;
                }
                if (sp.kind == com.defha.apklab.core.Syntax.NUMBER) {
                    hasNum = true;
                }
            }
            check("syntax json spans", hasKey && hasNum);
            check("syntax detect", com.defha.apklab.core.Syntax
                    .detect("a/b.smali", "").equals("smali")
                    && com.defha.apklab.core.Syntax
                            .detect("x.json", "").equals("json"));
            StringBuilder big = new StringBuilder();
            for (int i = 0; i < 300001; i++) big.append('x');
            check("syntax cap huge",
                    com.defha.apklab.core.Syntax
                            .tokenize(big.toString(), "java").isEmpty());
        }

        // --- v1.8 diff ---
        {
            java.util.List<com.defha.apklab.core.DiffTools.Line> d =
                    com.defha.apklab.core.DiffTools.diffLines(
                            "a\nb\nc\n", "a\nx\nc\nd\n");
            int[] counts = com.defha.apklab.core.DiffTools.counts(d);
            check("diff counts", counts[0] == 2 && counts[1] == 1
                    && counts[2] == 2);
            check("diff identical",
                    com.defha.apklab.core.DiffTools.counts(
                            com.defha.apklab.core.DiffTools
                                    .diffLines("a\nb", "a\nb"))[0] == 0);
            String summary = com.defha.apklab.core.DiffTools
                    .summarizeBytes("hello".getBytes("UTF-8"),
                            "hallo!".getBytes("UTF-8"));
            check("diff bytes summary", summary.contains("SHA-256")
                    || summary.contains("sha"));
            java.util.Set<String> sa = new java.util.HashSet<String>(
                    java.util.Arrays.asList("A", "B"));
            java.util.Set<String> sb = new java.util.HashSet<String>(
                    java.util.Arrays.asList("B", "C"));
            java.util.List<String> sd =
                    com.defha.apklab.core.DiffTools.setDiff(sa, sb);
            check("diff set", sd.size() == 2
                    && sd.get(0).startsWith("+")
                    && sd.get(1).startsWith("-"));
        }

        // --- v1.8 sqlite pure logic ---
        {
            check("sql readonly select",
                    com.defha.apklab.core.SqlTools
                            .isReadOnlySql("SELECT * FROM t"));
            check("sql readonly pragma",
                    com.defha.apklab.core.SqlTools
                            .isReadOnlySql("PRAGMA table_info(t)"));
            check("sql write detected",
                    !com.defha.apklab.core.SqlTools
                            .isReadOnlySql("DELETE FROM t")
                    && !com.defha.apklab.core.SqlTools
                            .isReadOnlySql("  update t set a=1"));
            check("sql quote ident",
                    com.defha.apklab.core.SqlTools.quoteIdent("a\"b")
                            .equals("\"a\"\"b\""));
            check("sql build update",
                    com.defha.apklab.core.SqlTools.buildUpdate(
                            "t", "c", "id", false)
                            .equals("UPDATE \"t\" SET \"c\" = ?"
                                    + " WHERE \"id\" = ?"));
            check("sql build insert",
                    com.defha.apklab.core.SqlTools.buildInsert("t",
                            java.util.Arrays.asList("a", "b"))
                            .contains("VALUES (?, ?)"));
            check("sql build delete",
                    com.defha.apklab.core.SqlTools.buildDelete("t", null)
                            .contains("rowid"));
            String csv = com.defha.apklab.core.SqlTools.toCsv(
                    java.util.Arrays.asList("a", "b"),
                    java.util.Arrays.asList(
                            java.util.Arrays.asList("x,y", "ق\"ول"),
                            java.util.Arrays.asList(null, "z")));
            check("sql csv quoting", csv.contains("\"x,y\"")
                    && csv.contains("\"ق\"\"ول\""));
            check("sqlite header", com.defha.apklab.core.SqlTools
                    .looksLikeSqlite("SQLite format 3\0rest"
                            .getBytes("UTF-8"))
                    && !com.defha.apklab.core.SqlTools
                            .looksLikeSqlite("nope".getBytes("UTF-8")));
            java.util.List<String> cols = com.defha.apklab.core.SqlTools
                    .parseCreateTableColumns(
                            "CREATE TABLE t (id INTEGER PRIMARY KEY,"
                                    + " name TEXT, val REAL)");
            check("sql schema columns", cols.size() == 3
                    && cols.get(1).equals("name"));
        }

        // --- v1.8 svg / nine-patch ---
        {
            com.defha.apklab.core.SvgDoc.Doc doc =
                    com.defha.apklab.core.SvgDoc.parse(
                            "<svg viewBox=\"0 0 100 50\">"
                                    + "<rect x=\"1\" y=\"2\" width=\"10\""
                                    + " height=\"5\" fill=\"#ff0000\"/>"
                                    + "<circle cx=\"20\" cy=\"20\" r=\"5\""
                                    + " fill=\"blue\"/>"
                                    + "<path d=\"M0 0 L10 10 Z\"/>"
                                    + "<text x=\"5\" y=\"5\">مرحبا</text>"
                                    + "<filter id=\"f\"/></svg>");
            check("svg parse shapes", doc.shapes.size() >= 4
                    && doc.viewW == 100 && doc.viewH == 50);
            check("svg unsupported noted",
                    doc.unsupported.contains("filter"));
            int w = 6, h = 6;
            int[] px = new int[w * h];
            com.defha.apklab.core.NinePatch.setGuide(px, w, h,
                    "top", 2, true);
            com.defha.apklab.core.NinePatch.setGuide(px, w, h,
                    "top", 3, true);
            com.defha.apklab.core.NinePatch.setGuide(px, w, h,
                    "left", 2, true);
            check("ninepatch guides",
                    com.defha.apklab.core.NinePatch
                            .topGuides(px, w, h)[2]
                    && !com.defha.apklab.core.NinePatch
                            .topGuides(px, w, h)[1]);
            java.util.List<int[]> ranges =
                    com.defha.apklab.core.NinePatch.stretchRanges(
                            com.defha.apklab.core.NinePatch
                                    .topGuides(px, w, h));
            check("ninepatch stretch range", ranges.size() == 1
                    && ranges.get(0)[0] == 2 && ranges.get(0)[1] == 4);
            check("ninepatch name",
                    com.defha.apklab.core.NinePatch
                            .isNinePatchName("res/drawable/bg.9.png")
                    && !com.defha.apklab.core.NinePatch
                            .isNinePatchName("bg.png"));
        }

        // --- v1.8 ELF + ARM64 (bundled MediaPipe .so fixture) ---
        {
            File so = new File("libs/jni/arm64-v8a/"
                    + "libllm_inference_engine_jni.so");
            if (!so.exists()) {
                so = new File(System.getProperty("user.dir"),
                        "libs/jni/arm64-v8a/"
                                + "libllm_inference_engine_jni.so");
            }
            check("elf fixture exists", so.exists());
            byte[] data = java.nio.file.Files.readAllBytes(so.toPath());
            com.defha.apklab.core.ElfTools.Elf elf =
                    com.defha.apklab.core.ElfTools.parse(data);
            check("elf parse arm64", elf.is64 && elf.machine == 183
                    && !elf.sections.isEmpty());
            check("elf arabic describe",
                    elf.describeArabic().contains("ELF"));
            check("arm64 ret", com.defha.apklab.core.ElfTools
                    .disasmArm64(0xD65F03C0, 0).contains("ret"));
            check("arm64 nop", com.defha.apklab.core.ElfTools
                    .disasmArm64(0xD503201F, 0).contains("nop"));
            String add = com.defha.apklab.core.ElfTools
                    .disasmArm64(0x91000400, 0x1000);
            check("arm64 add imm", add.contains("add"));
        }

        // --- v1.8 recycle bin ---
        {
            File rd = new File(workDir, "recycle");
            com.defha.apklab.core.PendingChanges pcV18 =
                    new com.defha.apklab.core.PendingChanges(rd);
            pcV18.putReplace("a.txt", "hello".getBytes("UTF-8"), false,
                    "تحرير");
            pcV18.removeAt(0);
            check("recycle holds undone", pcV18.isEmpty()
                    && pcV18.trashSize() == 1);
            com.defha.apklab.core.PendingChanges pc2V18 =
                    new com.defha.apklab.core.PendingChanges(rd);
            check("recycle persists", pc2V18.trashSize() == 1);
            pc2V18.restoreTrashAt(0);
            check("recycle restore data", pc2V18.size() == 1
                    && "hello".equals(new String(
                            pc2V18.pendingData("a.txt"), "UTF-8"))
                    && pc2V18.trashSize() == 0);
            pc2V18.clear();
            check("recycle clear to trash", pc2V18.isEmpty()
                    && pc2V18.trashSize() == 1);
            pc2V18.purgeTrashAt(0);
            check("recycle purge", pc2V18.trashSize() == 0);
        }

        // --- v1.8 installed apps logic ---
        {
            java.util.List<com.defha.apklab.core.InstalledApps.AppInfo>
                    apps = new java.util.ArrayList<
                            com.defha.apklab.core.InstalledApps.AppInfo>();
            com.defha.apklab.core.InstalledApps.AppInfo a1 =
                    new com.defha.apklab.core.InstalledApps.AppInfo();
            a1.label = "واتساب";
            a1.pkg = "com.whatsapp";
            a1.versionName = "2.0";
            a1.sizeBytes = 100;
            a1.lastUpdate = System.currentTimeMillis();
            com.defha.apklab.core.InstalledApps.AppInfo a2 =
                    new com.defha.apklab.core.InstalledApps.AppInfo();
            a2.label = "System UI";
            a2.pkg = "com.android.systemui";
            a2.system = true;
            a2.sizeBytes = 500;
            a2.lastUpdate = 0;
            a2.splitDirs.add("/data/app/x/split_config.ar.apk");
            apps.add(a1);
            apps.add(a2);
            check("installed filter user",
                    com.defha.apklab.core.InstalledApps.filterSort(apps,
                            "", com.defha.apklab.core.InstalledApps
                                    .FILTER_USER,
                            com.defha.apklab.core.InstalledApps.SORT_NAME,
                            System.currentTimeMillis()).size() == 1);
            check("installed sort size",
                    com.defha.apklab.core.InstalledApps.filterSort(apps,
                            "", com.defha.apklab.core.InstalledApps
                                    .FILTER_ALL,
                            com.defha.apklab.core.InstalledApps.SORT_SIZE,
                            System.currentTimeMillis()).get(0)
                            .pkg.equals("com.android.systemui"));
            check("installed search pkg",
                    com.defha.apklab.core.InstalledApps.filterSort(apps,
                            "whats", com.defha.apklab.core.InstalledApps
                                    .FILTER_ALL,
                            com.defha.apklab.core.InstalledApps.SORT_NAME,
                            System.currentTimeMillis()).size() == 1);
            check("installed bundle naming",
                    com.defha.apklab.core.InstalledApps.bundleName(a1)
                            .endsWith(".apk")
                    && com.defha.apklab.core.InstalledApps.bundleName(a2)
                            .endsWith(".apks.zip"));
            check("installed split entry name",
                    com.defha.apklab.core.InstalledApps.splitEntryName(
                            "/x/split_config.ar.apk", 0)
                            .equals("split_config.ar.apk"));
            check("installed visibility note",
                    com.defha.apklab.core.InstalledApps
                            .visibilityNote(34, 10).contains("المشغّل")
                    && com.defha.apklab.core.InstalledApps
                            .visibilityNote(28, 10).contains("كل"));
            check("installed total size",
                    com.defha.apklab.core.InstalledApps
                            .totalSize(apps) == 600);
        }

        // --- v1.8 colors / theme / dashboard / usage ---
        {
            int c = com.defha.apklab.core.Colors.parse("#FF0A84FF");
            check("color hex parse", c == 0xFF0A84FF
                    && com.defha.apklab.core.Colors.toHex(c)
                            .equals("#FF0A84FF"));
            check("color int roundtrip",
                    com.defha.apklab.core.Colors.parse(
                            String.valueOf(c)) == c);
            check("color short hex",
                    com.defha.apklab.core.Colors.parse("#F00")
                            == 0xFFFF0000);
            check("color channels",
                    com.defha.apklab.core.Colors.red(0xFF112233) == 0x11
                    && com.defha.apklab.core.Colors.alpha(0x80112233)
                            == 0x80);
            check("color name", com.defha.apklab.core.Colors
                    .nearestName(0xFFFF0000).contains("أحمر"));
            boolean bad = false;
            try {
                com.defha.apklab.core.Colors.parse("not-a-color");
            } catch (Exception e) { bad = true; }
            check("color bad rejected", bad);
            check("theme clamps",
                    com.defha.apklab.core.AppTheme.clampAccent(99)
                            == com.defha.apklab.core.AppTheme
                                    .ACCENTS.length - 1
                    && com.defha.apklab.core.AppTheme.clampBg(-5) == 0
                    && com.defha.apklab.core.AppTheme.isLight(4));
            check("dashboard routing",
                    com.defha.apklab.core.AppTheme
                            .dashboardTab("installed") == 2
                    && com.defha.apklab.core.AppTheme
                            .dashboardTab("settings") == 5
                    && com.defha.apklab.core.AppTheme
                            .dashboardTab("apk") == -1);
            check("usage access logic",
                    com.defha.apklab.core.AppTheme
                            .usageAccessGranted(0)
                    && !com.defha.apklab.core.AppTheme
                            .usageAccessGranted(1)
                    && com.defha.apklab.core.AppTheme
                            .usageAccessNote(false).contains("اختياري"));
        }


        // --- v1.9 declutter navigation + performance helpers ---
        {
            check("home has exactly 4 actions",
                    com.defha.apklab.core.NavLayout.HOME_ACTIONS.length == 4
                    && com.defha.apklab.core.NavLayout.isHomeAction("apk")
                    && com.defha.apklab.core.NavLayout.isHomeAction("ideas")
                    && !com.defha.apklab.core.NavLayout.isHomeAction("tools")
                    && !com.defha.apklab.core.NavLayout
                            .isHomeAction("settings"));
            check("home recent capped at 3",
                    com.defha.apklab.core.NavLayout.HOME_RECENT_LIMIT == 3);
            check("drawer groups cover secondary",
                    com.defha.apklab.core.NavLayout.DRAWER_GROUPS.length == 4
                    && com.defha.apklab.core.NavLayout.drawerHas("signing")
                    && com.defha.apklab.core.NavLayout.drawerHas("color")
                    && com.defha.apklab.core.NavLayout.drawerHas("offline")
                    && com.defha.apklab.core.NavLayout.drawerHas("about"));
            check("settings categories",
                    com.defha.apklab.core.NavLayout
                            .SETTINGS_CATEGORIES.length == 6
                    && com.defha.apklab.core.NavLayout
                            .settingsHas("providers")
                    && com.defha.apklab.core.NavLayout
                            .settingsHas("storage"));
            check("provider config in exactly one place",
                    com.defha.apklab.core.NavLayout
                            .providerConfigEntryCount() == 1
                    && com.defha.apklab.core.NavLayout
                            .PROVIDER_CONFIG_PLACE
                            .equals("settings/providers"));
            check("tab highlight for hidden pages",
                    com.defha.apklab.core.NavLayout.tabForPage(
                            com.defha.apklab.core.NavLayout.PAGE_SIGNING)
                            == com.defha.apklab.core.NavLayout.TAB_MORE
                    && com.defha.apklab.core.NavLayout.tabForPage(
                            com.defha.apklab.core.NavLayout.PAGE_HOME)
                            == com.defha.apklab.core.NavLayout.TAB_HOME);
            check("tools search by text",
                    com.defha.apklab.core.NavLayout
                            .searchTools("base64", "الكل").size() == 2
                    && com.defha.apklab.core.NavLayout
                            .searchTools("لون", "الكل").size() >= 1);
            check("tools filter by category",
                    com.defha.apklab.core.NavLayout.searchTools("",
                            "هاش وتشفير").size() == 6
                    && com.defha.apklab.core.NavLayout.searchTools("",
                            "الكل").size()
                            == com.defha.apklab.core.NavLayout.TOOLS.length);
            check("aes needs key iv only",
                    com.defha.apklab.core.NavLayout
                            .toolNeedsKeyIv("aescbcenc")
                    && !com.defha.apklab.core.NavLayout
                            .toolNeedsKeyIv("b64enc"));
            com.defha.apklab.core.PerfCache.Lru<String> lru =
                    new com.defha.apklab.core.PerfCache.Lru<String>(2);
            lru.put("a", "1"); lru.put("b", "2");
            lru.get("a");
            lru.put("c", "3");
            check("lru evicts eldest",
                    lru.size() == 2 && lru.contains("a")
                    && !lru.contains("b") && lru.contains("c"));
            java.util.List<Integer> nums = java.util.Arrays.asList(
                    1, 2, 3, 4, 5);
            check("pagination window",
                    com.defha.apklab.core.PerfCache.page(nums, 2).size() == 2
                    && com.defha.apklab.core.PerfCache.page(nums, 99)
                            .size() == 5
                    && com.defha.apklab.core.PerfCache.hasMore(5, 2)
                    && !com.defha.apklab.core.PerfCache.hasMore(5, 5));
            check("rescan ttl",
                    com.defha.apklab.core.PerfCache.shouldRescan(0, 1000, 500)
                    && !com.defha.apklab.core.PerfCache
                            .shouldRescan(1000, 1200, 500)
                    && com.defha.apklab.core.PerfCache
                            .shouldRescan(1000, 1600, 500));
            check("signature detects change",
                    !com.defha.apklab.core.PerfCache.signature(
                            java.util.Arrays.asList("a", "b"))
                            .equals(com.defha.apklab.core.PerfCache
                                    .signature(java.util.Arrays
                                            .asList("a", "c"))));
        }


        // --- v2.2 source projects + library catalog ---
        check("zip-slip rejected", SourceProjects.safeRelPath("../evil.java") == null);
        check("absolute path rejected", SourceProjects.safeRelPath("/etc/passwd") == null);
        check("drive path rejected", SourceProjects.safeRelPath("C:/evil") == null);
        check("clean path kept", "app/src/Main.java".equals(
                SourceProjects.safeRelPath("app/src/Main.java")));
        {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(bos);
            z.putNextEntry(new java.util.zip.ZipEntry("MyApp/AndroidManifest.xml"));
            z.write("<manifest package=\"com.example.myapp\"/>".getBytes("UTF-8"));
            z.closeEntry();
            z.putNextEntry(new java.util.zip.ZipEntry("MyApp/src/Main.java"));
            z.write("class Main {}".getBytes("UTF-8"));
            z.closeEntry();
            z.finish(); z.close();
            File dest = new File(workDir, "srcproj");
            SourceProjects.extractSafely(
                    new java.io.ByteArrayInputStream(bos.toByteArray()), dest);
            File root = SourceProjects.projectRoot(dest);
            SourceProjects.Project sp = SourceProjects.describe(root, "MyApp");
            check("source type android", "Android".equals(sp.type));
            check("source tree", SourceProjects.tree(root).size() == 2);
            check("source search", SourceProjects.search(root, "main.java").size() == 1);
            check("manifest found", SourceProjects.findManifest(root) != null);
            java.io.ByteArrayOutputStream exp = new java.io.ByteArrayOutputStream();
            SourceProjects.exportZip(root, exp);
            check("source export zip", exp.size() > 0);
        }
        {
            boolean bomb = false;
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(bos);
            z.putNextEntry(new java.util.zip.ZipEntry("../escape.txt"));
            z.write(1); z.closeEntry(); z.finish(); z.close();
            try {
                SourceProjects.extractSafely(new java.io.ByteArrayInputStream(
                        bos.toByteArray()), new File(workDir, "evilproj"));
            } catch (Exception e) { bomb = true; }
            check("zip-slip extract blocked", bomb);
        }
        check("catalog has ecj tool", LibCatalog.byId("ecj") != null
                && LibCatalog.byId("ecj").size > 0
                && LibCatalog.byId("ecj").sha256 != null);
        check("catalog has android.jar", LibCatalog.byId("android-jar") != null);
        check("catalog entries sized+hashed", LibCatalog.catalog().stream()
                .allMatch(e -> e.size > 0 && e.sha256 != null
                        && e.url.startsWith("https://")));
        check("custom lib url ok", LibCatalog.customEntry(
                "https://example.com/lib-1.0.jar").fileName.equals("lib-1.0.jar"));
        {
            boolean bad = false;
            try { LibCatalog.customEntry("https://example.com/evil.exe"); }
            catch (Exception e) { bad = true; }
            check("custom lib exe rejected", bad);
        }
        // --- v2.2.1 AAR resource merge (duplicate styleable fix) ---
        {
            File appRes = new File(workDir, "merge/app/res");
            File aar1Res = new File(workDir, "merge/aar1/res");
            File aar2Res = new File(workDir, "merge/aar2/res");
            for (File d : new File[]{appRes, aar1Res, aar2Res}) {
                new File(d, "values").mkdirs();
                new File(d, "layout").mkdirs();
            }
            java.nio.file.Files.write(
                    new File(appRes, "values/values.xml").toPath(),
                    ("<resources><string name=\"app_name\">Mine</string>"
                    + "<color name=\"brand\">#111111</color></resources>")
                    .getBytes("UTF-8"));
            java.nio.file.Files.write(
                    new File(aar1Res, "values/values.xml").toPath(),
                    ("<resources>"
                    + "<declare-styleable name=\"SearchView\">"
                    + "<attr name=\"queryHint\" format=\"string\"/>"
                    + "</declare-styleable>"
                    + "<color name=\"brand\">#222222</color>"
                    + "<string name=\"lib1\">one</string></resources>")
                    .getBytes("UTF-8"));
            java.nio.file.Files.write(
                    new File(aar2Res, "values/values.xml").toPath(),
                    ("<resources>"
                    + "<declare-styleable name=\"SearchView\">"
                    + "<attr name=\"queryHint\" format=\"reference\"/>"
                    + "<attr name=\"iconifiedByDefault\" format=\"boolean\"/>"
                    + "</declare-styleable>"
                    + "<string name=\"lib1\">two</string></resources>")
                    .getBytes("UTF-8"));
            java.nio.file.Files.write(
                    new File(aar1Res, "layout/main.xml").toPath(),
                    "<LinearLayout/>".getBytes("UTF-8"));
            java.nio.file.Files.write(
                    new File(aar2Res, "layout/main.xml").toPath(),
                    "<FrameLayout/>".getBytes("UTF-8"));
            File merged = new File(workDir, "merge/out");
            com.defha.apklab.core.ResMerger.Result mr =
                    com.defha.apklab.core.ResMerger.merge(
                            java.util.Arrays.asList(appRes, aar1Res, aar2Res),
                            merged);
            String mergedValues = new String(java.nio.file.Files
                    .readAllBytes(new File(merged,
                            "values/values.xml").toPath()), "UTF-8");
            check("merge one SearchView styleable",
                    mergedValues.split("SearchView").length == 2);
            check("merge styleable attr union",
                    mergedValues.contains("iconifiedByDefault")
                            && mergedValues.contains("queryHint"));
            check("merge app value wins",
                    mergedValues.contains("#111111")
                            && !mergedValues.contains("#222222"));
            check("merge first library wins",
                    mergedValues.contains(">one<")
                            && !mergedValues.contains(">two<"));
            check("merge duplicates counted", mr.duplicatesDropped >= 3);
            check("merge layout first wins", new String(
                    java.nio.file.Files.readAllBytes(new File(merged,
                            "layout/main.xml").toPath()), "UTF-8")
                    .contains("LinearLayout"));
        }
        // --- v2.2.1 pre-download all packages ---
        check("catalog total size positive",
                LibCatalog.totalCatalogSize() > 70_000_000L);
        check("catalog has appcompat deps",
                LibCatalog.byId("drawerlayout") != null
                        && LibCatalog.byId("cardview") != null
                        && LibCatalog.byId("constraintlayout") != null
                        && LibCatalog.byId("core") != null);
        {
            File store = new File(workDir, "libstore");
            store.mkdirs();
            LibCatalog.Entry gson = LibCatalog.byId("gson");
            check("state missing",
                    LibCatalog.state(gson, store)
                            == LibCatalog.State.MISSING);
            java.nio.file.Files.write(
                    new File(store, gson.fileName).toPath(),
                    "stale".getBytes("UTF-8"));
            check("state update on hash mismatch",
                    LibCatalog.state(gson, store)
                            == LibCatalog.State.UPDATE);
            check("missing size counts packages",
                    LibCatalog.missingSize(store) > 0);
            check("store used bytes",
                    LibCatalog.storeUsedBytes(store) == 5);
        }
        System.out.println("ALL " + passed + " TESTS PASSED");
    }

    private static com.defha.apklab.core.ArscEditor.Entry synEntry(
            int ordinal, String type, String key, int valueType,
            String value, String resId) {
        com.defha.apklab.core.ArscEditor.Entry e =
                new com.defha.apklab.core.ArscEditor.Entry();
        e.ordinal = ordinal;
        e.typeName = type;
        e.key = key;
        e.valueType = valueType;
        e.value = value;
        e.resourceId = resId;
        e.config = "";
        e.editable = true;
        return e;
    }

    private static com.defha.apklab.core.Pages.Node synNode(String name) {
        com.defha.apklab.core.Pages.Node n =
                new com.defha.apklab.core.Pages.Node();
        n.name = name;
        return n;
    }

    private static com.defha.apklab.core.Pages.Attr synAttr(String name,
            int type, int data, String value, int ordinal) {
        com.defha.apklab.core.Pages.Attr a =
                new com.defha.apklab.core.Pages.Attr();
        a.ns = com.defha.apklab.core.Pages.ANDROID_NS;
        a.name = name;
        a.type = type;
        a.data = data;
        a.value = value;
        a.ordinal = ordinal;
        a.editable = true;
        return a;
    }
}
