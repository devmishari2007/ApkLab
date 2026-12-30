package com.defha.apklab.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Creates RSA key pairs and self-signed X.509 certificates without
 * Bouncy Castle (manual DER encoding), stored in a PKCS12 keystore.
 */
public final class CertGen {
    private CertGen() {}

    public static final class Created {
        public KeyPair keyPair;
        public X509Certificate certificate;
    }

    public static Created createKeyAndCert(String commonName) throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048, new SecureRandom());
        KeyPair kp = gen.generateKeyPair();
        X509Certificate cert = selfSigned(kp, commonName);
        Created c = new Created();
        c.keyPair = kp;
        c.certificate = cert;
        return c;
    }

    /** Creates (or overwrites) a PKCS12 keystore file with one key entry. */
    public static void createKeystore(File file, String alias, String commonName,
                                      char[] storePass, char[] keyPass) throws Exception {
        Created c = createKeyAndCert(commonName);
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, storePass);
        ks.setKeyEntry(alias, c.keyPair.getPrivate(), keyPass,
                new Certificate[]{c.certificate});
        OutputStream out = new FileOutputStream(file);
        try {
            ks.store(out, storePass);
        } finally {
            out.close();
        }
    }

    public static KeyStore loadKeystore(File file, char[] storePass) throws Exception {
        byte[] head = new byte[4];
        FileInputStream in = new FileInputStream(file);
        int n = in.read(head);
        in.close();
        if (n == 4 && (head[0] & 0xff) == 0xfe && (head[1] & 0xff) == 0xed
                && (head[2] & 0xff) == 0xfe && (head[3] & 0xff) == 0xed) {
            throw new Exception("هذا مخزن JKS، وأندرويد لا يدعمه. حوّله إلى PKCS12 (.p12) على الحاسوب ثم استورده");
        }
        KeyStore ks = KeyStore.getInstance("PKCS12");
        FileInputStream fis = new FileInputStream(file);
        try {
            ks.load(fis, storePass);
        } finally {
            fis.close();
        }
        return ks;
    }

    public static PrivateKey getPrivateKey(KeyStore ks, String alias, char[] keyPass) throws Exception {
        java.security.Key k = ks.getKey(alias, keyPass);
        if (!(k instanceof PrivateKey)) {
            throw new Exception("لا يوجد مفتاح خاص بالاسم المستعار: " + alias);
        }
        return (PrivateKey) k;
    }

    public static X509Certificate getCertificate(KeyStore ks, String alias) throws Exception {
        Certificate[] chain = ks.getCertificateChain(alias);
        if (chain == null || chain.length == 0) {
            Certificate c = ks.getCertificate(alias);
            if (c instanceof X509Certificate) return (X509Certificate) c;
            throw new Exception("لا توجد شهادة بالاسم المستعار: " + alias);
        }
        return (X509Certificate) chain[0];
    }

    // ---------- X.509 self-signed certificate (DER) ----------
    private static X509Certificate selfSigned(KeyPair kp, String cn) throws Exception {
        byte[] algId = seq(concat(oid(1, 2, 840, 113549, 1, 1, 11), tlv(0x05, new byte[0])));
        byte[] name = distinguishedName(cn);
        long now = System.currentTimeMillis();
        Date notBefore = new Date(now - 24L * 3600 * 1000);
        Date notAfter = new Date(now + 25L * 365 * 24 * 3600 * 1000);
        byte[] validity = seq(concat(generalizedTime(notBefore), generalizedTime(notAfter)));
        byte[] serial = integer(new BigInteger(63, new SecureRandom()).add(BigInteger.ONE));
        byte[] version = tlv(0xa0, integer(BigInteger.valueOf(2)));
        // Extensions: basicConstraints CA:false, keyUsage digitalSignature
        byte[] basicConstraints = seq(concat(
                oid(2, 5, 29, 19),
                tlv(0x04, seq(new byte[0]))));
        byte[] keyUsage = seq(concat(
                oid(2, 5, 29, 15),
                tlv(0x01, new byte[]{(byte) 0xff}),
                tlv(0x04, bitString(new byte[]{(byte) 0x80}, 7))));
        byte[] extensions = tlv(0xa3, seq(concat(basicConstraints, keyUsage)));
        byte[] tbs = seq(concat(version, serial, algId, name, validity, name,
                kp.getPublic().getEncoded(), extensions));
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(kp.getPrivate());
        sig.update(tbs);
        byte[] signature = sig.sign();
        byte[] certDer = seq(concat(tbs, algId, bitString(signature, 0)));
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        return (X509Certificate) cf.generateCertificate(new ByteArrayInputStream(certDer));
    }

    private static byte[] distinguishedName(String cn) throws Exception {
        String safeCn = (cn == null || cn.trim().length() == 0) ? "APK Lab" : cn.trim();
        byte[] cnRdn = tlv(0x31, seq(concat(oid(2, 5, 4, 3), utf8(safeCn))));
        byte[] oRdn = tlv(0x31, seq(concat(oid(2, 5, 4, 10), utf8("APK Lab"))));
        return seq(concat(cnRdn, oRdn));
    }

    // ---------- minimal DER writer ----------
    private static byte[] concat(byte[]... parts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) out.write(p);
        return out.toByteArray();
    }

    private static byte[] tlv(int tag, byte[] content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(tag);
        writeLength(out, content.length);
        out.write(content);
        return out.toByteArray();
    }

    private static void writeLength(ByteArrayOutputStream out, int len) {
        if (len < 128) {
            out.write(len);
        } else {
            int bytes = 0;
            int tmp = len;
            while (tmp > 0) { bytes++; tmp >>= 8; }
            out.write(0x80 | bytes);
            for (int i = bytes - 1; i >= 0; i--) out.write((len >> (8 * i)) & 0xff);
        }
    }

    private static byte[] seq(byte[] content) throws IOException {
        return tlv(0x30, content);
    }

    private static byte[] integer(BigInteger v) throws IOException {
        return tlv(0x02, v.toByteArray());
    }

    private static byte[] utf8(String s) throws Exception {
        return tlv(0x0c, s.getBytes("UTF-8"));
    }

    private static byte[] bitString(byte[] data, int unusedBits) throws IOException {
        byte[] content = new byte[data.length + 1];
        content[0] = (byte) unusedBits;
        System.arraycopy(data, 0, content, 1, data.length);
        return tlv(0x03, content);
    }

    private static byte[] generalizedTime(Date d) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return tlv(0x18, f.format(d).getBytes("US-ASCII"));
    }

    private static byte[] oid(int... arcs) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(arcs[0] * 40 + arcs[1]);
        for (int i = 2; i < arcs.length; i++) {
            int v = arcs[i];
            if (v == 0) { body.write(0); continue; }
            int[] stack = new int[5];
            int sp = 0;
            while (v > 0) { stack[sp++] = v & 0x7f; v >>= 7; }
            for (int j = sp - 1; j >= 0; j--) {
                body.write(stack[j] | (j > 0 ? 0x80 : 0));
            }
        }
        return tlv(0x06, body.toByteArray());
    }
}
