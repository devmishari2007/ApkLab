package com.defha.apklab.core;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Minimal DEX string/type table parser (no external dependencies). */
public final class DexParser {
    private DexParser() {}

    public static final class Result {
        public final List<String> classes = new ArrayList<String>();
        public final List<String> strings = new ArrayList<String>();
        public int dexCount;
    }

    public static Result parseApk(File apk) throws IOException {
        Result r = new Result();
        Set<String> classSet = new LinkedHashSet<String>();
        Set<String> stringSet = new LinkedHashSet<String>();
        ZipFile zf = new ZipFile(apk);
        try {
            java.util.Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                if (n.matches("classes[0-9]*\\.dex")) {
                    byte[] data = readAll(zf.getInputStream(e));
                    parseDex(data, classSet, stringSet);
                    r.dexCount++;
                }
            }
        } finally {
            zf.close();
        }
        r.classes.addAll(classSet);
        r.strings.addAll(stringSet);
        java.util.Collections.sort(r.classes);
        return r;
    }

    /** Parse one dex file's string/type tables. */
    public static Result parseDexBytes(byte[] data) throws IOException {
        Result r = new Result();
        Set<String> classSet = new LinkedHashSet<String>();
        Set<String> stringSet = new LinkedHashSet<String>();
        parseDex(data, classSet, stringSet);
        r.classes.addAll(classSet);
        r.strings.addAll(stringSet);
        r.dexCount = 1;
        return r;
    }

    public static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return out.toByteArray();
    }

    private static int u32(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8)
                | ((d[off + 2] & 0xff) << 16) | ((d[off + 3] & 0xff) << 24);
    }

    private static void parseDex(byte[] d, Set<String> classes, Set<String> strings) throws IOException {
        if (d.length < 0x70 || d[0] != 'd' || d[1] != 'e' || d[2] != 'x') {
            throw new IOException("ملف DEX غير صالح");
        }
        int stringIdsSize = u32(d, 0x38);
        int stringIdsOff = u32(d, 0x3c);
        int typeIdsSize = u32(d, 0x40);
        int typeIdsOff = u32(d, 0x44);
        String[] strs = new String[stringIdsSize];
        for (int i = 0; i < stringIdsSize; i++) {
            int off = u32(d, stringIdsOff + i * 4);
            strs[i] = readMutf8(d, off);
            if (strs[i].length() > 0) strings.add(strs[i]);
        }
        for (int i = 0; i < typeIdsSize; i++) {
            int descIdx = u32(d, typeIdsOff + i * 4);
            if (descIdx >= 0 && descIdx < strs.length) {
                String desc = strs[descIdx];
                if (desc.startsWith("L") && desc.endsWith(";")) {
                    classes.add(desc.substring(1, desc.length() - 1).replace('/', '.'));
                } else if (desc.startsWith("[")) {
                    classes.add(desc);
                }
            }
        }
    }

    /** Reads a DEX string_data_item: ULEB128 utf16 length, then MUTF-8 bytes. */
    private static String readMutf8(byte[] d, int off) {
        int p = off;
        // skip ULEB128
        while (p < d.length && (d[p] & 0x80) != 0) p++;
        p++;
        StringBuilder sb = new StringBuilder();
        while (p < d.length) {
            int b = d[p] & 0xff;
            if (b == 0) break;
            if (b < 0x80) {
                sb.append((char) b);
                p += 1;
            } else if ((b & 0xe0) == 0xc0 && p + 1 < d.length) {
                int c = ((b & 0x1f) << 6) | (d[p + 1] & 0x3f);
                sb.append((char) c);
                p += 2;
            } else if ((b & 0xf0) == 0xe0 && p + 2 < d.length) {
                int c = ((b & 0x0f) << 12) | ((d[p + 1] & 0x3f) << 6) | (d[p + 2] & 0x3f);
                sb.append((char) c);
                p += 3;
            } else {
                sb.append('�');
                p += 1;
            }
        }
        return sb.toString();
    }
}
