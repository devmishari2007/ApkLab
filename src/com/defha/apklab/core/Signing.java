package com.defha.apklab.core;

import com.android.apksig.ApkSigner;
import java.io.File;
import java.io.RandomAccessFile;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * APK signing via the official apksig library (Apache-2.0, bundled),
 * producing v1 + v2 + v3 signatures. Also detects which signature
 * schemes a picked APK carries.
 */
public final class Signing {
    private Signing() {}

    public static void sign(File input, File output, PrivateKey key, X509Certificate cert)
            throws Exception {
        List<X509Certificate> certs = new ArrayList<X509Certificate>();
        certs.add(cert);
        ApkSigner.SignerConfig config = new ApkSigner.SignerConfig.Builder("APK Lab", key, certs)
                .build();
        ApkSigner signer = new ApkSigner.Builder(Arrays.asList(config))
                .setInputApk(input)
                .setOutputApk(output)
                .setV1SigningEnabled(true)
                .setV2SigningEnabled(true)
                .setV3SigningEnabled(true)
                .setV4SigningEnabled(false)
                // Force v1 generation too, so output installs on older Android as well
                .setMinSdkVersion(21)
                .build();
        signer.sign();
    }

    public static final class Schemes {
        public boolean v1;
        public boolean v2;
        public boolean v3;
        public String describe() {
            List<String> parts = new ArrayList<String>();
            if (v1) parts.add("v1");
            if (v2) parts.add("v2");
            if (v3) parts.add("v3");
            return parts.isEmpty() ? "بدون توقيع" : join(parts);
        }
        private static String join(List<String> p) {
            StringBuilder sb = new StringBuilder();
            for (String s : p) { if (sb.length() > 0) sb.append(" + "); sb.append(s); }
            return sb.toString();
        }
    }

    public static Schemes detectSchemes(File apk) {
        Schemes s = new Schemes();
        try {
            List<ZipTools.EntryInfo> entries = ZipTools.list(apk);
            for (ZipTools.EntryInfo e : entries) {
                String up = e.name.toUpperCase(java.util.Locale.US);
                if (up.startsWith("META-INF/") && (up.endsWith(".SF"))) s.v1 = true;
            }
        } catch (Exception ignored) {}
        try {
            RandomAccessFile raf = new RandomAccessFile(apk, "r");
            try {
                long len = raf.length();
                // find EOCD (no comment assumption with scan)
                long eocdPos = -1;
                int scan = (int) Math.min(len, 65557);
                byte[] tail = new byte[scan];
                raf.seek(len - scan);
                raf.readFully(tail);
                for (int i = scan - 22; i >= 0; i--) {
                    if (tail[i] == 0x50 && tail[i + 1] == 0x4b && tail[i + 2] == 0x05 && tail[i + 3] == 0x06) {
                        eocdPos = len - scan + i;
                        break;
                    }
                }
                if (eocdPos < 0) return s;
                raf.seek(eocdPos + 16);
                long cdOffset = readIntLE(raf) & 0xffffffffL;
                if (cdOffset < 32) return s;
                // signing block footer: size(8) + magic(16) right before CD
                raf.seek(cdOffset - 16);
                byte[] magic = new byte[16];
                raf.readFully(magic);
                if (!"APK Sig Block 42".equals(new String(magic, "US-ASCII"))) return s;
                raf.seek(cdOffset - 24);
                long blockSize = readLongLE(raf);
                long blockStart = cdOffset - blockSize - 8;
                long pos = blockStart + 8;
                long pairsEnd = cdOffset - 24;
                while (pos + 12 <= pairsEnd) {
                    raf.seek(pos);
                    long pairLen = readLongLE(raf);
                    int id = readIntLE(raf);
                    if (id == 0x7109871a) s.v2 = true;
                    if (id == 0xf05368c0 || id == 0x1b93ad61) s.v3 = true;
                    if (pairLen <= 0) break;
                    pos += 8 + pairLen;
                }
            } finally {
                raf.close();
            }
        } catch (Exception ignored) {}
        return s;
    }

    private static int readIntLE(RandomAccessFile raf) throws Exception {
        int b0 = raf.read();
        int b1 = raf.read();
        int b2 = raf.read();
        int b3 = raf.read();
        return b0 | (b1 << 8) | (b2 << 16) | (b3 << 24);
    }

    private static long readLongLE(RandomAccessFile raf) throws Exception {
        long v = 0;
        for (int i = 0; i < 8; i++) v |= ((long) raf.read()) << (8 * i);
        return v;
    }
}
