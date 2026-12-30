package com.defha.apklab.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Hand-written Android binary XML (AXML) decoder: string pool
 * (UTF-8/UTF-16), resource map, namespaces, start/end elements and
 * typed attribute values -> readable XML text. View-only.
 */
public final class AxmlParser {
    private AxmlParser() {}

    private static final int CHUNK_STRING_POOL = 0x0001;
    private static final int CHUNK_RESOURCE_MAP = 0x0180;
    private static final int CHUNK_START_NAMESPACE = 0x0100;
    private static final int CHUNK_END_NAMESPACE = 0x0101;
    private static final int CHUNK_START_ELEMENT = 0x0102;
    private static final int CHUNK_END_ELEMENT = 0x0103;
    private static final int CHUNK_CDATA = 0x0104;

    private static final int TYPE_NULL = 0x00;
    private static final int TYPE_REFERENCE = 0x01;
    private static final int TYPE_ATTRIBUTE = 0x02;
    private static final int TYPE_STRING = 0x03;
    private static final int TYPE_FLOAT = 0x04;
    private static final int TYPE_DIMENSION = 0x05;
    private static final int TYPE_FRACTION = 0x06;
    private static final int TYPE_INT_DEC = 0x10;
    private static final int TYPE_INT_HEX = 0x11;
    private static final int TYPE_INT_BOOLEAN = 0x12;
    private static final int TYPE_INT_COLOR_ARGB8 = 0x1c;
    private static final int TYPE_INT_COLOR_RGB8 = 0x1d;
    private static final int TYPE_INT_COLOR_ARGB4 = 0x1e;
    private static final int TYPE_INT_COLOR_RGB4 = 0x1f;

    public static boolean looksLikeAxml(byte[] d) {
        return d != null && d.length >= 8
                && u16(d, 0) == 0x0003           // RES_XML_TYPE
                && u16(d, 2) == 8;               // header size
    }

    private static int u16(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8);
    }

    private static int u32(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8)
                | ((d[off + 2] & 0xff) << 16) | ((d[off + 3] & 0xff) << 24);
    }

    public static String decode(byte[] d) throws IOException {
        if (!looksLikeAxml(d)) {
            throw new IOException("ليس ملف XML ثنائيًا (AXML) صالحًا");
        }
        List<String> strings = new ArrayList<String>();
        int[] resourceIds = new int[0];
        StringBuilder out = new StringBuilder();
        out.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        int depth = 0;
        List<String[]> namespaces = new ArrayList<String[]>(); // {prefix, uri}
        boolean pendingNs = false;

        int off = 8;
        while (off + 8 <= d.length) {
            int type = u16(d, off);
            int headerSize = u16(d, off + 2);
            int chunkSize = u32(d, off + 4);
            if (chunkSize < 8 || off + chunkSize > d.length + 8) break;
            switch (type) {
                case CHUNK_STRING_POOL:
                    strings = parseStringPool(d, off);
                    break;
                case CHUNK_RESOURCE_MAP: {
                    int count = (chunkSize - headerSize) / 4;
                    resourceIds = new int[Math.max(0, count)];
                    for (int i = 0; i < count; i++) {
                        resourceIds[i] = u32(d, off + headerSize + i * 4);
                    }
                    break;
                }
                case CHUNK_START_NAMESPACE: {
                    int prefixIdx = u32(d, off + 16);
                    int uriIdx = u32(d, off + 20);
                    namespaces.add(new String[]{
                            str(strings, prefixIdx), str(strings, uriIdx)});
                    pendingNs = true;
                    break;
                }
                case CHUNK_END_NAMESPACE:
                    if (!namespaces.isEmpty()) {
                        namespaces.remove(namespaces.size() - 1);
                    }
                    break;
                case CHUNK_START_ELEMENT: {
                    int nsIdx = u32(d, off + 16);
                    int nameIdx = u32(d, off + 20);
                    int attrStart = u16(d, off + 24);
                    int attrSize = u16(d, off + 26);
                    int attrCount = u16(d, off + 28);
                    indent(out, depth);
                    out.append('<').append(qualified(strings, namespaces, nsIdx, nameIdx));
                    if (pendingNs) {
                        for (String[] ns : namespaces) {
                            out.append("\n");
                            indent(out, depth + 1);
                            out.append("xmlns:").append(ns[0])
                                    .append("=\"").append(escape(ns[1])).append('"');
                        }
                        pendingNs = false;
                    }
                    int attrsOff = off + 16 + attrStart;
                    for (int i = 0; i < attrCount; i++) {
                        int a = attrsOff + i * attrSize;
                        if (a + 20 > d.length) break;
                        int aNs = u32(d, a);
                        int aName = u32(d, a + 4);
                        int aRaw = u32(d, a + 8);
                        int aType = (d[a + 15] & 0xff);
                        int aData = u32(d, a + 16);
                        out.append("\n");
                        indent(out, depth + 1);
                        out.append(qualified(strings, namespaces, aNs, aName))
                                .append("=\"")
                                .append(escape(attrValue(strings, aRaw, aType, aData)))
                                .append('"');
                    }
                    out.append(">\n");
                    depth++;
                    break;
                }
                case CHUNK_END_ELEMENT: {
                    int nsIdx = u32(d, off + 16);
                    int nameIdx = u32(d, off + 20);
                    depth = Math.max(0, depth - 1);
                    indent(out, depth);
                    out.append("</")
                            .append(qualified(strings, namespaces, nsIdx, nameIdx))
                            .append(">\n");
                    break;
                }
                case CHUNK_CDATA: {
                    int dataIdx = u32(d, off + 16);
                    String text = str(strings, dataIdx).trim();
                    if (text.length() > 0) {
                        indent(out, depth);
                        out.append(escape(text)).append('\n');
                    }
                    break;
                }
                default:
                    break;
            }
            if (chunkSize <= 0) break;
            off += chunkSize;
        }
        return out.toString();
    }

    private static void indent(StringBuilder sb, int depth) {
        for (int i = 0; i < depth; i++) sb.append("    ");
    }

    private static String str(List<String> strings, int idx) {
        if (idx < 0 || idx >= strings.size() || strings.get(idx) == null) return "";
        return strings.get(idx);
    }

    private static String qualified(List<String> strings,
                                    List<String[]> namespaces,
                                    int nsIdx, int nameIdx) {
        String name = str(strings, nameIdx);
        if (nsIdx < 0) return name;
        String uri = str(strings, nsIdx);
        for (String[] ns : namespaces) {
            if (ns[1].equals(uri) && ns[0].length() > 0) {
                return ns[0] + ":" + name;
            }
        }
        if (uri.equals("http://schemas.android.com/apk/res/android")) {
            return "android:" + name;
        }
        return name;
    }

    private static String attrValue(List<String> strings, int rawIdx,
                                    int type, int data) {
        if (rawIdx >= 0 && rawIdx < strings.size()) {
            String raw = strings.get(rawIdx);
            if (raw != null) return raw;
        }
        switch (type) {
            case TYPE_STRING:
                return str(strings, data);
            case TYPE_REFERENCE:
                return "@" + hexId(data);
            case TYPE_ATTRIBUTE:
                return "?" + hexId(data);
            case TYPE_FLOAT:
                return String.valueOf(Float.intBitsToFloat(data));
            case TYPE_INT_BOOLEAN:
                return data != 0 ? "true" : "false";
            case TYPE_INT_HEX:
                return "0x" + Integer.toHexString(data);
            case TYPE_INT_COLOR_ARGB8:
            case TYPE_INT_COLOR_RGB8:
            case TYPE_INT_COLOR_ARGB4:
            case TYPE_INT_COLOR_RGB4:
                return String.format("#%08x", data);
            case TYPE_DIMENSION: {
                String[] units = {"px", "dp", "sp", "pt", "in", "mm"};
                int unit = data & 0x0f;
                float value = complexToFloat(data);
                return trimFloat(value) + (unit < units.length ? units[unit] : "");
            }
            case TYPE_FRACTION: {
                float value = complexToFloat(data) * 100f;
                return trimFloat(value) + ((data & 0x0f) == 1 ? "%p" : "%");
            }
            case TYPE_NULL:
                return "";
            case TYPE_INT_DEC:
            default:
                return String.valueOf(data);
        }
    }

    private static String hexId(int data) {
        // well-known android resource ids get a readable hint
        if ((data & 0xff000000) == 0x01000000) {
            return "android:" + String.format("%08x", data);
        }
        return String.format("%08x", data);
    }

    private static float complexToFloat(int complex) {
        int mantissa = complex & 0xffffff00;
        int radix = (complex >> 4) & 0x3;
        float[] multipliers = {1.0f / 256f, 1.0f / 32768f,
                1.0f / 8388608f, 1.0f / 2147483648f};
        return mantissa * multipliers[radix];
    }

    private static String trimFloat(float v) {
        if (v == Math.round(v)) return String.valueOf(Math.round(v));
        return String.valueOf(v);
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    // ---------------- string pool ----------------
    static List<String> parseStringPool(byte[] d, int off) {
        List<String> out = new ArrayList<String>();
        int headerSize = u16(d, off + 2);
        int stringCount = u32(d, off + 8);
        // int styleCount = u32(d, off + 12);
        int flags = u32(d, off + 16);
        int stringsStart = u32(d, off + 20);
        boolean utf8 = (flags & (1 << 8)) != 0;
        int offsetsOff = off + headerSize;
        int dataOff = off + stringsStart;
        for (int i = 0; i < stringCount; i++) {
            int p = offsetsOff + i * 4;
            if (p + 4 > d.length) { out.add(""); continue; }
            int rel = u32(d, p);
            int pos = dataOff + rel;
            out.add(pos < d.length
                    ? (utf8 ? readUtf8(d, pos) : readUtf16(d, pos)) : "");
        }
        return out;
    }

    private static String readUtf8(byte[] d, int pos) {
        int p = pos;
        // utf16 length (1-2 bytes), then utf8 byte length (1-2 bytes)
        int first = d[p++] & 0xff;
        if ((first & 0x80) != 0) p++;
        int byteLen = d[p++] & 0xff;
        if ((byteLen & 0x80) != 0) {
            byteLen = ((byteLen & 0x7f) << 8) | (d[p++] & 0xff);
        }
        if (p + byteLen > d.length) byteLen = Math.max(0, d.length - p);
        try {
            return new String(d, p, byteLen, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private static String readUtf16(byte[] d, int pos) {
        int p = pos;
        int len = u16(d, p);
        p += 2;
        if ((len & 0x8000) != 0) {
            len = ((len & 0x7fff) << 16) | u16(d, p);
            p += 2;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len && p + 2 <= d.length; i++) {
            sb.append((char) u16(d, p));
            p += 2;
        }
        return sb.toString();
    }
}
