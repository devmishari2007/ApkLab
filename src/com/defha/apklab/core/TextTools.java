package com.defha.apklab.core;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Text/crypto utilities for the user's own data and keys. */
public final class TextTools {
    private TextTools() {}

    public static String base64Encode(String in) throws Exception {
        return Base64.getEncoder().encodeToString(in.getBytes("UTF-8"));
    }

    public static String base64Decode(String in) throws Exception {
        byte[] data = decodeBase64Loose(in.trim());
        return new String(data, "UTF-8");
    }

    static byte[] decodeBase64Loose(String in) throws Exception {
        String s = in.replaceAll("\\s", "");
        try {
            return Base64.getDecoder().decode(s);
        } catch (IllegalArgumentException e) {
            return Base64.getUrlDecoder().decode(s);
        }
    }

    public static String hexEncode(String in) throws Exception {
        return toHex(in.getBytes("UTF-8"));
    }

    public static String hexDecode(String in) throws Exception {
        return new String(fromHex(in), "UTF-8");
    }

    public static String toHex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (byte b : data) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    public static byte[] fromHex(String in) throws Exception {
        String s = in.replaceAll("[\\s:]", "").replaceFirst("(?i)^0x", "");
        if (s.length() % 2 != 0 || !s.matches("[0-9a-fA-F]*")) {
            throw new Exception("نص Hex غير صالح");
        }
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    public static String urlEncode(String in) throws Exception {
        return URLEncoder.encode(in, "UTF-8");
    }

    public static String urlDecode(String in) throws Exception {
        return URLDecoder.decode(in, "UTF-8");
    }

    public static String hash(String algo, String in) throws Exception {
        MessageDigest md = MessageDigest.getInstance(algo);
        return toHex(md.digest(in.getBytes("UTF-8")));
    }

    public static String jwtDecode(String in) throws Exception {
        String[] parts = in.trim().split("\\.");
        if (parts.length < 2) throw new Exception("صيغة JWT غير صالحة: لازم جزأين على الأقل مفصولين بنقطة");
        String header = new String(Base64.getUrlDecoder().decode(pad(parts[0])), "UTF-8");
        String payload = new String(Base64.getUrlDecoder().decode(pad(parts[1])), "UTF-8");
        StringBuilder sb = new StringBuilder();
        sb.append("Header:\n").append(jsonFormat(header));
        sb.append("\n\nPayload:\n").append(jsonFormat(payload));
        sb.append("\n\nملاحظة: هذا فك عرض فقط، بدون التحقق من التوقيع.");
        return sb.toString();
    }

    private static String pad(String s) {
        int r = s.length() % 4;
        if (r == 0) return s;
        StringBuilder sb = new StringBuilder(s);
        for (int i = 0; i < 4 - r; i++) sb.append('=');
        return sb.toString();
    }

    // ---------- JSON pretty printer / validator ----------
    public static String jsonFormat(String in) throws Exception {
        JsonParser p = new JsonParser(in);
        StringBuilder out = new StringBuilder();
        p.value(out, 0);
        p.ws();
        if (!p.end()) throw new Exception("JSON غير صالح: توجد أحرف زائدة بعد النهاية");
        return out.toString();
    }

    private static final class JsonParser {
        private final String s;
        private int i;
        JsonParser(String s) { this.s = s; }
        boolean end() { return i >= s.length(); }
        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        private char peek() throws Exception {
            ws();
            if (end()) throw new Exception("JSON غير صالح: نهاية مفاجئة");
            return s.charAt(i);
        }
        private void indent(StringBuilder out, int depth) {
            for (int k = 0; k < depth; k++) out.append("  ");
        }
        void value(StringBuilder out, int depth) throws Exception {
            char c = peek();
            if (c == '{') object(out, depth);
            else if (c == '[') array(out, depth);
            else if (c == '"') out.append(string());
            else if (s.startsWith("true", i)) { i += 4; out.append("true"); }
            else if (s.startsWith("false", i)) { i += 5; out.append("false"); }
            else if (s.startsWith("null", i)) { i += 4; out.append("null"); }
            else number(out);
        }
        private void object(StringBuilder out, int depth) throws Exception {
            i++; // {
            out.append("{\n");
            if (peek() == '}') { i++; out.append('}'); return; }
            boolean first = true;
            while (true) {
                if (!first) out.append(",\n");
                first = false;
                indent(out, depth + 1);
                out.append(string());
                if (peek() != ':') throw new Exception("JSON غير صالح: متوقع ':'");
                i++;
                out.append(": ");
                value(out, depth + 1);
                char c = peek();
                if (c == ',') { i++; continue; }
                if (c == '}') { i++; break; }
                throw new Exception("JSON غير صالح: متوقع ',' أو '}'");
            }
            out.append('\n');
            indent(out, depth);
            out.append('}');
        }
        private void array(StringBuilder out, int depth) throws Exception {
            i++; // [
            out.append("[\n");
            if (peek() == ']') { i++; out.append(']'); return; }
            boolean first = true;
            while (true) {
                if (!first) out.append(",\n");
                first = false;
                indent(out, depth + 1);
                value(out, depth + 1);
                char c = peek();
                if (c == ',') { i++; continue; }
                if (c == ']') { i++; break; }
                throw new Exception("JSON غير صالح: متوقع ',' أو ']'");
            }
            out.append('\n');
            indent(out, depth);
            out.append(']');
        }
        private String string() throws Exception {
            if (peek() != '"') throw new Exception("JSON غير صالح: متوقع نص بين علامتي تنصيص");
            int start = i;
            i++;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == '\\') { i += 2; continue; }
                if (c == '"') { i++; return s.substring(start, i); }
                i++;
            }
            throw new Exception("JSON غير صالح: نص غير مغلق");
        }
        private void number(StringBuilder out) throws Exception {
            int start = i;
            while (i < s.length() && "-+0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            if (start == i) throw new Exception("JSON غير صالح عند الموضع " + i);
            out.append(s.substring(start, i));
        }
    }

    // ---------- XML formatter (best effort) ----------
    public static String xmlFormat(String in) throws Exception {
        String s = in.trim();
        if (!s.startsWith("<")) throw new Exception("النص لا يبدو XML");
        String[] tokens = s.replaceAll(">\\s*<", ">\n<").split("\n");
        StringBuilder out = new StringBuilder();
        int depth = 0;
        for (String raw : tokens) {
            String t = raw.trim();
            if (t.length() == 0) continue;
            boolean closing = t.startsWith("</");
            boolean selfClose = t.endsWith("/>") || t.startsWith("<?") || t.startsWith("<!");
            if (closing) depth = Math.max(0, depth - 1);
            for (int k = 0; k < depth; k++) out.append("  ");
            out.append(t).append('\n');
            if (!closing && !selfClose && t.startsWith("<") && t.contains(">")) depth++;
        }
        return out.toString().trim();
    }

    // ---------- AES with user-supplied key/IV ----------
    static byte[] parseKeyMaterial(String in, int[] allowed, String what) throws Exception {
        String s = in.trim();
        if (s.length() == 0) throw new Exception("أدخل " + what);
        // hex?
        String hex = s.replaceAll("[\\s:]", "");
        if (hex.matches("[0-9a-fA-F]+") && hex.length() % 2 == 0) {
            byte[] b = fromHex(hex);
            for (int a : allowed) if (b.length == a) return b;
        }
        // base64?
        try {
            byte[] b = decodeBase64Loose(s);
            for (int a : allowed) if (b.length == a) return b;
        } catch (Exception ignored) {}
        // raw text bytes
        byte[] b = s.getBytes("UTF-8");
        for (int a : allowed) if (b.length == a) return b;
        StringBuilder lens = new StringBuilder();
        for (int a : allowed) { if (lens.length() > 0) lens.append(" أو "); lens.append(a); }
        throw new Exception(what + " لازم يكون " + lens + " بايت (Hex أو Base64 أو نص بنفس الطول)");
    }

    public static String aesCrypt(boolean encrypt, boolean gcm, String input, String key, String iv)
            throws Exception {
        byte[] keyBytes = parseKeyMaterial(key, new int[]{16, 24, 32}, "المفتاح");
        byte[] ivBytes = gcm
                ? parseKeyMaterial(iv, new int[]{12, 16}, "IV/Nonce")
                : parseKeyMaterial(iv, new int[]{16}, "IV");
        Cipher cipher = Cipher.getInstance(gcm ? "AES/GCM/NoPadding" : "AES/CBC/PKCS5Padding");
        SecretKeySpec ks = new SecretKeySpec(keyBytes, "AES");
        if (gcm) cipher.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, ks,
                new GCMParameterSpec(128, ivBytes));
        else cipher.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, ks,
                new IvParameterSpec(ivBytes));
        if (encrypt) {
            byte[] out = cipher.doFinal(input.getBytes("UTF-8"));
            return Base64.getEncoder().encodeToString(out);
        } else {
            byte[] data;
            try {
                data = decodeBase64Loose(input.trim());
            } catch (Exception e) {
                data = fromHex(input);
            }
            try {
                return new String(cipher.doFinal(data), "UTF-8");
            } catch (Exception e) {
                throw new Exception("فشل الفك: تأكد من المفتاح وIV ووضع التشفير (CBC/GCM)");
            }
        }
    }
}
