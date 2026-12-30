package com.defha.apklab.core;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * ZIP/APK entry listing and rebuild with one raw entry replaced.
 * The writer preserves STORED vs DEFLATED per entry and aligns STORED
 * entry data (4 bytes, 4096 for .so) so the result can be signed/installed.
 */
public final class ZipTools {
    private ZipTools() {}

    public static final class EntryInfo {
        public String name;
        public long size;
        public long compressedSize;
        public int method;
        public long crc;
    }

    public static List<EntryInfo> list(File apk) throws IOException {
        List<EntryInfo> out = new ArrayList<EntryInfo>();
        ZipFile zf = new ZipFile(apk);
        try {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                EntryInfo i = new EntryInfo();
                i.name = e.getName();
                i.size = e.getSize();
                i.compressedSize = e.getCompressedSize();
                i.method = e.getMethod();
                i.crc = e.getCrc();
                out.add(i);
            }
        } finally {
            zf.close();
        }
        return out;
    }

    public static boolean isSignatureFile(String name) {
        String up = name.toUpperCase(java.util.Locale.US);
        if (!up.startsWith("META-INF/")) return false;
        String base = up.substring("META-INF/".length());
        if (base.contains("/")) return false;
        return base.endsWith(".SF") || base.endsWith(".RSA") || base.endsWith(".DSA")
                || base.endsWith(".EC") || base.equals("MANIFEST.MF");
    }

    /**
     * Rebuilds the APK replacing one entry's raw bytes. Old v1 signature
     * files are dropped (output is unsigned and must be re-signed).
     */
    public static void rebuildWithReplacement(File input, String replaceName, byte[] replacement,
                                              File output) throws IOException {
        ZipFile zf = new ZipFile(input);
        try {
            List<OutEntry> entries = new ArrayList<OutEntry>();
            boolean found = false;
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                if (isSignatureFile(e.getName())) continue;
                OutEntry o = new OutEntry();
                o.name = e.getName();
                o.method = e.getMethod();
                o.time = e.getTime();
                if (e.getName().equals(replaceName)) {
                    o.data = replacement;
                    found = true;
                } else {
                    if (e.getSize() > 256L * 1024 * 1024) {
                        throw new IOException("الملف " + e.getName() + " أكبر من الحد المدعوم على الجوال");
                    }
                    o.data = DexParser.readAll(zf.getInputStream(e));
                }
                entries.add(o);
            }
            if (!found) throw new IOException("الملف المطلوب استبداله غير موجود: " + replaceName);
            writeZip(entries, output);
        } finally {
            zf.close();
        }
    }


    public static byte[] readEntry(File apk, String name) throws IOException {
        ZipFile zf = new ZipFile(apk);
        try {
            ZipEntry e = zf.getEntry(name);
            if (e == null) throw new IOException("الملف غير موجود داخل APK: " + name);
            if (e.getSize() > 256L * 1024 * 1024) {
                throw new IOException("الملف أكبر من الحد المدعوم على الجوال");
            }
            return DexParser.readAll(zf.getInputStream(e));
        } finally {
            zf.close();
        }
    }

    /**
     * Rebuild applying pending changes: replacements/additions (name->bytes),
     * deletions, renames (old->new). Signature files dropped; output unsigned.
     * New entries are DEFLATED except .so/media which stay STORED if the
     * original was STORED (replacements keep the original method).
     */
    public static void rebuildWithChanges(File input,
                                          java.util.Map<String, byte[]> replacements,
                                          java.util.Set<String> deletions,
                                          java.util.Map<String, String> renames,
                                          File output) throws IOException {
        ZipFile zf = new ZipFile(input);
        try {
            List<OutEntry> entries = new ArrayList<OutEntry>();
            java.util.Set<String> done = new java.util.HashSet<String>();
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                if (isSignatureFile(e.getName())) continue;
                if (deletions != null && deletions.contains(e.getName())) continue;
                OutEntry o = new OutEntry();
                o.name = renames != null && renames.containsKey(e.getName())
                        ? renames.get(e.getName()) : e.getName();
                o.method = e.getMethod();
                o.time = e.getTime();
                if (replacements != null && replacements.containsKey(e.getName())) {
                    o.data = replacements.get(e.getName());
                    done.add(e.getName());
                } else if (replacements != null && replacements.containsKey(o.name)
                        && !o.name.equals(e.getName())) {
                    o.data = replacements.get(o.name);
                    done.add(o.name);
                } else {
                    if (e.getSize() > 256L * 1024 * 1024) {
                        throw new IOException("الملف " + e.getName()
                                + " أكبر من الحد المدعوم على الجوال");
                    }
                    o.data = DexParser.readAll(zf.getInputStream(e));
                }
                entries.add(o);
            }
            if (replacements != null) {
                for (java.util.Map.Entry<String, byte[]> add
                        : replacements.entrySet()) {
                    if (done.contains(add.getKey())) continue;
                    if (deletions != null && deletions.contains(add.getKey())) continue;
                    OutEntry o = new OutEntry();
                    o.name = add.getKey();
                    o.method = ZipEntry.DEFLATED;
                    o.time = System.currentTimeMillis();
                    o.data = add.getValue();
                    entries.add(o);
                }
            }
            writeZip(entries, output);
        } finally {
            zf.close();
        }
    }

    private static final class OutEntry {
        String name;
        int method;
        long time;
        byte[] data;
        long crc;
        long compressedSize;
        long uncompressedSize;
        long localOffset;
        byte[] compressed;
    }

    private static void writeZip(List<OutEntry> entries, File output) throws IOException {
        OutputStream out = new BufferedOutputStream(new FileOutputStream(output));
        try {
            long offset = 0;
            for (OutEntry o : entries) {
                CRC32 crc = new CRC32();
                crc.update(o.data);
                o.crc = crc.getValue();
                if (o.method == ZipEntry.STORED) {
                    o.compressed = o.data;
                } else {
                    o.method = ZipEntry.DEFLATED;
                    Deflater def = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
                    def.setInput(o.data);
                    def.finish();
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[65536];
                    while (!def.finished()) {
                        int n = def.deflate(buf);
                        if (n > 0) bos.write(buf, 0, n);
                    }
                    def.end();
                    o.compressed = bos.toByteArray();
                }
                o.compressedSize = o.compressed.length;
                o.uncompressedSize = o.data.length;
                byte[] nameBytes = o.name.getBytes("UTF-8");
                int align = 0;
                if (o.method == ZipEntry.STORED) {
                    align = o.name.endsWith(".so") ? 4096 : 4;
                }
                int headerSize = 30 + nameBytes.length;
                int extraLen = 0;
                if (align > 0) {
                    long dataStart = offset + headerSize;
                    int pad = (int) ((align - (dataStart % align)) % align);
                    // extra field: 4-byte header + padding; ensure total extra = pad (or pad+align)
                    if (pad != 0) {
                        extraLen = pad < 4 ? pad + align : pad;
                    }
                }
                o.localOffset = offset;
                writeInt(out, 0x04034b50);
                writeShort(out, 20);            // version needed
                writeShort(out, 0x0800);        // UTF-8 flag
                writeShort(out, o.method);
                writeShort(out, dosTime(o.time));
                writeShort(out, dosDate(o.time));
                writeInt(out, (int) o.crc);
                writeInt(out, (int) o.compressedSize);
                writeInt(out, o.data.length);
                writeShort(out, nameBytes.length);
                writeShort(out, extraLen);
                out.write(nameBytes);
                if (extraLen > 0) {
                    writeShort(out, 0xd935);    // Android alignment extra field id
                    writeShort(out, extraLen - 4);
                    for (int i = 0; i < extraLen - 4; i++) out.write(0);
                }
                out.write(o.compressed);
                offset += headerSize + extraLen + o.compressed.length;
                o.compressed = null;
                o.data = null;
            }
            long cdStart = offset;
            for (OutEntry o : entries) {
                byte[] nameBytes = o.name.getBytes("UTF-8");
                writeInt(out, 0x02014b50);
                writeShort(out, 20);            // version made by
                writeShort(out, 20);            // version needed
                writeShort(out, 0x0800);
                writeShort(out, o.method);
                writeShort(out, dosTime(o.time));
                writeShort(out, dosDate(o.time));
                writeInt(out, (int) o.crc);
                writeInt(out, (int) o.compressedSize);
                // size was freed; recompute from crc pass is impossible, store before freeing
                writeInt(out, (int) o.uncompressedSize);
                writeShort(out, nameBytes.length);
                writeShort(out, 0);             // extra
                writeShort(out, 0);             // comment
                writeShort(out, 0);             // disk
                writeShort(out, 0);             // internal attrs
                writeInt(out, 0);               // external attrs
                writeInt(out, (int) o.localOffset);
                out.write(nameBytes);
                offset += 46 + nameBytes.length;
            }
            long cdSize = offset - cdStart;
            writeInt(out, 0x06054b50);
            writeShort(out, 0);
            writeShort(out, 0);
            writeShort(out, entries.size());
            writeShort(out, entries.size());
            writeInt(out, (int) cdSize);
            writeInt(out, (int) cdStart);
            writeShort(out, 0);
        } finally {
            out.close();
        }
    }

    private static int dosTime(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(millis <= 0 ? System.currentTimeMillis() : millis);
        return (c.get(java.util.Calendar.HOUR_OF_DAY) << 11)
                | (c.get(java.util.Calendar.MINUTE) << 5)
                | (c.get(java.util.Calendar.SECOND) / 2);
    }

    private static int dosDate(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(millis <= 0 ? System.currentTimeMillis() : millis);
        int year = Math.max(1980, c.get(java.util.Calendar.YEAR));
        return ((year - 1980) << 9)
                | ((c.get(java.util.Calendar.MONTH) + 1) << 5)
                | c.get(java.util.Calendar.DAY_OF_MONTH);
    }

    private static void writeShort(OutputStream out, int v) throws IOException {
        out.write(v & 0xff);
        out.write((v >> 8) & 0xff);
    }

    private static void writeInt(OutputStream out, int v) throws IOException {
        out.write(v & 0xff);
        out.write((v >> 8) & 0xff);
        out.write((v >> 16) & 0xff);
        out.write((v >> 24) & 0xff);
    }
}
