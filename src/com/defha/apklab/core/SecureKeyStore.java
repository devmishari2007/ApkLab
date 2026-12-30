package com.defha.apklab.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Stores each provider's API key encrypted with its own Android Keystore
 * AES-GCM key (separate alias per provider). Plaintext never touches disk.
 * Gemini keeps its original v1.0 alias/preference so existing keys survive.
 */
public final class SecureKeyStore {
    private static final String PREFS = "apklab_secure";

    private SecureKeyStore() {}

    private static String alias(String provider) {
        if (provider == null || "gemini".equals(provider)) return "apklab_gemini_key";
        return "apklab_" + provider + "_key";
    }

    private static String prefValue(String provider) {
        if (provider == null || "gemini".equals(provider)) return "gemini_key_enc";
        return provider + "_key_enc";
    }

    private static SecretKey getOrCreateKey(String provider) throws Exception {
        String alias = alias(provider);
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(alias)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(alias, null)).getSecretKey();
        }
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return gen.generateKey();
    }

    public static void save(Context ctx, String provider, String apiKey) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(provider));
        byte[] iv = cipher.getIV();
        byte[] enc = cipher.doFinal(apiKey.trim().getBytes("UTF-8"));
        byte[] combined = new byte[iv.length + enc.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(enc, 0, combined, iv.length, enc.length);
        prefs(ctx).edit()
                .putString(prefValue(provider),
                        Base64.encodeToString(combined, Base64.NO_WRAP))
                .apply();
    }

    public static String load(Context ctx, String provider) {
        try {
            String stored = prefs(ctx).getString(prefValue(provider), null);
            if (stored == null) return null;
            byte[] combined = Base64.decode(stored, Base64.NO_WRAP);
            byte[] iv = new byte[12];
            System.arraycopy(combined, 0, iv, 0, 12);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(provider),
                    new GCMParameterSpec(128, iv));
            byte[] plain = cipher.doFinal(combined, 12, combined.length - 12);
            return new String(plain, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean hasKey(Context ctx, String provider) {
        return prefs(ctx).contains(prefValue(provider));
    }

    public static void delete(Context ctx, String provider) {
        prefs(ctx).edit().remove(prefValue(provider)).apply();
        try {
            KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
            ks.load(null);
            if (ks.containsAlias(alias(provider))) ks.deleteEntry(alias(provider));
        } catch (Exception ignored) {}
    }

    // ---- Gemini shortcuts (original v1.0 API) ----
    public static void save(Context ctx, String apiKey) throws Exception {
        save(ctx, "gemini", apiKey);
    }

    public static String load(Context ctx) {
        return load(ctx, "gemini");
    }

    public static boolean hasKey(Context ctx) {
        return hasKey(ctx, "gemini");
    }

    public static void delete(Context ctx) {
        delete(ctx, "gemini");
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
