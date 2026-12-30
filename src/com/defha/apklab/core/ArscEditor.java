package com.defha.apklab.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hand-written Android resource table (resources.arsc) reader/editor.
 * Plain Java, no Android APIs.
 *
 * <p>Reading covers all packages, type chunks (dense / sparse /
 * 16-bit-offset entry tables), simple and compact entries, and complex
 * (bag/map) entries, which are summarised but not editable.
 *
 * <p>Editing is deliberately conservative and chunk-level:
 * <ul>
 *   <li>string values are appended to the global string pool (the pool
 *       chunk is rebuilt preserving its encoding, styles and every old
 *       string offset; only the SORTED flag is cleared, because the new
 *       string is appended unsorted). Later chunks shift, but every
 *       offset inside an arsc is relative to its own chunk, so they stay
 *       valid. The table header size is updated.</li>
 *   <li>color / bool / int / reference values are patched in place
 *       (colors are normalised to TYPE_INT_COLOR_ARGB8).</li>
 *   <li>everything else (complex bags, dimension/fraction/float,
 *       attribute/dynamic references, entries using feature flags,
 *       a missing global pool for a string edit, over-long strings)
 *       is refused with an Arabic IOException instead of guessing.</li>
 * </ul>
 * Every edit is verified by re-parsing the result before returning it.
 * The input array is never modified.
 */
public final class ArscEditor {
    private ArscEditor() {}

    public static final class Entry {
        public int ordinal;
        public int packageId;
        public String packageName;
        public int typeId;
        public String typeName;
        public int entryId;
        public String key;
        public String config;
        /** Res_value dataType; -1 for complex (bag/map) entries. */
        public int valueType;
        public String value;
        public boolean editable;
        public boolean complex;
        /** e.g. "0x7f0a0001" */
        public String resourceId;
    }

    // chunk types
    private static final int CHUNK_STRING_POOL = 0x0001;
    private static final int CHUNK_TABLE = 0x0002;
    private static final int CHUNK_PACKAGE = 0x0200;
    private static final int CHUNK_TYPE = 0x0201;
    private static final int CHUNK_TYPE_SPEC = 0x0202;

    // Res_value types
    private static final int TYPE_NULL = 0x00;
    private static final int TYPE_REFERENCE = 0x01;
    private static final int TYPE_ATTRIBUTE = 0x02;
    private static final int TYPE_STRING = 0x03;
    private static final int TYPE_FLOAT = 0x04;
    private static final int TYPE_DIMENSION = 0x05;
    private static final int TYPE_FRACTION = 0x06;
    private static final int TYPE_DYNAMIC_REFERENCE = 0x07;
    private static final int TYPE_DYNAMIC_ATTRIBUTE = 0x08;
    private static final int TYPE_INT_DEC = 0x10;
    private static final int TYPE_INT_HEX = 0x11;
    private static final int TYPE_INT_BOOLEAN = 0x12;
    private static final int TYPE_COLOR_ARGB8 = 0x1c;
    private static final int TYPE_COLOR_RGB8 = 0x1d;
    private static final int TYPE_COLOR_ARGB4 = 0x1e;
    private static final int TYPE_COLOR_RGB4 = 0x1f;

    private static final int ENTRY_FLAG_COMPLEX = 0x0001;
    private static final int ENTRY_FLAG_COMPACT = 0x0008;
    private static final int ENTRY_FLAG_USES_FEATURE_FLAGS = 0x0010;

    private static final int TYPE_FLAG_SPARSE = 0x01;
    private static final int TYPE_FLAG_OFFSET16 = 0x02;

    private static final int POOL_FLAG_SORTED = 0x0001;
    private static final int POOL_FLAG_UTF8 = 0x0100;

    // ------------------------------------------------------------------
    // public API
    // ------------------------------------------------------------------

    public static boolean looksLikeArsc(byte[] d) {
        if (d == null || d.length < 12) return false;
        if (u16(d, 0) != CHUNK_TABLE) return false;
        int headerSize = u16(d, 2);
        int size = u32(d, 4);
        int packageCount = u32(d, 8);
        return headerSize >= 12 && headerSize <= d.length
                && size >= headerSize && size <= d.length
                && packageCount >= 0 && packageCount < 1000;
    }

    public static List<Entry> listEntries(byte[] arsc) throws Exception {
        Parsed p = parse(arsc);
        List<Entry> out = new ArrayList<Entry>(p.raws.size());
        for (Raw r : p.raws) out.add(r.entry);
        return out;
    }

    public static Entry findByResourceId(byte[] arsc, int resId) throws Exception {
        Parsed p = parse(arsc);
        Raw best = null;
        int bestScore = Integer.MAX_VALUE;
        for (Raw r : p.raws) {
            if (r.resourceIdInt != resId) continue;
            int score = r.isDefault ? 0 : 1 + r.qualifierCount;
            if (score < bestScore) {
                bestScore = score;
                best = r;
                if (score == 0) break;
            }
        }
        return best == null ? null : best.entry;
    }

    /**
     * Returns a new arsc with the entry at {@code ordinal} (from
     * {@link #listEntries}) set to {@code newValue}. Accepted forms by
     * original type: string = raw text; color = #RGB/#ARGB/#RRGGBB/
     * #AARRGGBB; bool = true/false (or 1/0); int = decimal or 0x hex;
     * reference = @0x7f0a0001 (or 0x7f0a0001, or @null).
     */
    public static byte[] setEntryValue(byte[] arsc, int ordinal, String newValue)
            throws Exception {
        if (newValue == null) {
            throw new IOException("القيمة الجديدة فارغة (null)");
        }
        Parsed p = parse(arsc);
        if (ordinal < 0 || ordinal >= p.raws.size()) {
            throw new IOException("رقم العنصر خارج النطاق: " + ordinal
                    + " (عدد العناصر " + p.raws.size() + ")");
        }
        Raw raw = p.raws.get(ordinal);
        Entry e = raw.entry;
        if (e.complex) {
            throw new IOException("هذا العنصر معقّد (bag/map: ستايل أو مصفوفة أو "
                    + "جمع) وتحريره غير مدعوم: " + describe(e));
        }
        if (!e.editable) {
            throw new IOException("نوع قيمة هذا العنصر غير قابل للتحرير ("
                    + typeNameOf(e.valueType) + "): " + describe(e)
                    + " — القابل للتحرير: نص، لون، منطقي، عدد صحيح، مرجع");
        }

        byte[] out;
        int newType = e.valueType;
        int newData;
        String expected;
        if (e.valueType == TYPE_STRING) {
            if (newValue.indexOf('\0') >= 0) {
                throw new IOException("النص يحتوي حرف NUL ولا يمكن حفظه في مجمع النصوص");
            }
            if (p.poolOff < 0) {
                throw new IOException("لا يوجد مجمع نصوص عام (global string pool) "
                        + "في هذا الملف، فلا يمكن إضافة نص جديد");
            }
            byte[] newPool = rebuildPoolWithAppended(arsc, p, newValue);
            int delta = newPool.length - p.poolSize;
            out = new byte[arsc.length + delta];
            System.arraycopy(arsc, 0, out, 0, p.poolOff);
            System.arraycopy(newPool, 0, out, p.poolOff, newPool.length);
            int suffixOff = p.poolOff + p.poolSize;
            System.arraycopy(arsc, suffixOff, out, p.poolOff + newPool.length,
                    arsc.length - suffixOff);
            // table chunk size grows by the same delta
            put32(out, 4, u32(arsc, 4) + delta);
            newData = p.poolStringCount; // index of the appended string
            int dataOff = raw.dataOff >= suffixOff ? raw.dataOff + delta : raw.dataOff;
            put32(out, dataOff, newData);
            expected = newValue;
        } else {
            String v = newValue.trim();
            switch (e.valueType) {
                case TYPE_COLOR_ARGB8:
                case TYPE_COLOR_RGB8:
                case TYPE_COLOR_ARGB4:
                case TYPE_COLOR_RGB4:
                    newData = parseColor(v);
                    newType = TYPE_COLOR_ARGB8; // normalised, see class doc
                    break;
                case TYPE_INT_BOOLEAN:
                    newData = parseBool(v) ? 0xffffffff : 0;
                    break;
                case TYPE_INT_DEC:
                case TYPE_INT_HEX:
                    newData = parseIntValue(v);
                    break;
                case TYPE_REFERENCE:
                    newData = parseReference(v);
                    break;
                default:
                    throw new IOException("نوع قيمة غير قابل للتحرير: "
                            + typeNameOf(e.valueType));
            }
            out = new byte[arsc.length];
            System.arraycopy(arsc, 0, out, 0, arsc.length);
            put32(out, raw.dataOff, newData);
            if (newType != e.valueType) {
                out[raw.typeOff] = (byte) newType;
            }
            expected = decodeValue(newType, newData, p.globalStrings);
        }

        // verify: re-parse and confirm the same ordinal now reads back
        // as the requested value and the entry count is unchanged
        Parsed check = parse(out);
        if (check.raws.size() != p.raws.size()
                || !expected.equals(check.raws.get(ordinal).entry.value)) {
            throw new IOException("فشل التحقق الداخلي بعد التعديل، لم يتم إرجاع "
                    + "ملف قد يكون تالفًا: " + describe(e));
        }
        return out;
    }

    // ------------------------------------------------------------------
    // parsing
    // ------------------------------------------------------------------

    private static final class Raw {
        Entry entry;
        int resourceIdInt;
        int dataOff;   // absolute offset of the u32 value data
        int typeOff;   // absolute offset of the value-type byte
        boolean isDefault;
        int qualifierCount;
    }

    private static final class Parsed {
        final List<Raw> raws = new ArrayList<Raw>();
        List<String> globalStrings = new ArrayList<String>();
        int poolOff = -1;
        int poolSize;
        int poolHeaderSize;
        int poolStringCount;
        int poolStyleCount;
        int poolFlags;
        int poolStringsStart;
        int poolStylesStart;
    }

    private static Parsed parse(byte[] d) throws IOException {
        if (!looksLikeArsc(d)) {
            throw new IOException("ليس ملف resources.arsc صالحًا");
        }
        Parsed p = new Parsed();
        int tableHeader = u16(d, 2);
        int tableEnd = Math.min(u32(d, 4), d.length);

        // first pass over top-level chunks: global pool first (entries in
        // packages reference it), collecting package chunk offsets
        List<Integer> packages = new ArrayList<Integer>();
        int off = tableHeader;
        while (off + 8 <= tableEnd) {
            int type = u16(d, off);
            int headerSize = u16(d, off + 2);
            int size = u32(d, off + 4);
            if (headerSize < 8 || size < headerSize || off + size > tableEnd) {
                throw new IOException("بنية arsc تالفة: chunk غير صالح عند الإزاحة " + off);
            }
            if (type == CHUNK_STRING_POOL && p.poolOff < 0) {
                readPoolHeader(d, off, size, p);
                p.globalStrings = parsePoolStrings(d, off, size);
            } else if (type == CHUNK_PACKAGE) {
                packages.add(Integer.valueOf(off));
            }
            // unknown top-level chunks are skipped by size
            off += size;
        }
        for (int i = 0; i < packages.size(); i++) {
            parsePackage(d, packages.get(i).intValue(), p);
        }
        for (int i = 0; i < p.raws.size(); i++) {
            p.raws.get(i).entry.ordinal = i;
        }
        return p;
    }

    private static void readPoolHeader(byte[] d, int off, int size, Parsed p)
            throws IOException {
        if (size < 28 || u16(d, off + 2) < 28) {
            throw new IOException("بنية arsc تالفة: مجمع نصوص عام قصير جدًا");
        }
        p.poolOff = off;
        p.poolSize = size;
        p.poolHeaderSize = u16(d, off + 2);
        p.poolStringCount = u32(d, off + 8);
        p.poolStyleCount = u32(d, off + 12);
        p.poolFlags = u32(d, off + 16);
        p.poolStringsStart = u32(d, off + 20);
        p.poolStylesStart = u32(d, off + 24);
        validatePoolCounts(p.poolStringCount, p.poolStyleCount,
                p.poolHeaderSize, size);
    }

    private static void validatePoolCounts(int strings, int styles,
                                           int headerSize, int chunkSize)
            throws IOException {
        if (strings < 0 || styles < 0 || strings > 4000000 || styles > 4000000
                || (long) headerSize + ((long) strings + styles) * 4L > chunkSize) {
            throw new IOException("بنية arsc تالفة: أعداد مجمع النصوص غير معقولة");
        }
    }

    private static List<String> parsePoolStrings(byte[] d, int off, int chunkSize)
            throws IOException {
        int headerSize = u16(d, off + 2);
        if (headerSize < 28 || chunkSize < 28) {
            throw new IOException("بنية arsc تالفة: مجمع نصوص قصير جدًا");
        }
        validatePoolCounts(u32(d, off + 8), u32(d, off + 12), headerSize, chunkSize);
        int stringsStart = u32(d, off + 20);
        if (stringsStart < headerSize || stringsStart > chunkSize) {
            throw new IOException("بنية arsc تالفة: بداية نصوص المجمع خارج الـ chunk");
        }
        try {
            return AxmlParser.parseStringPool(d, off);
        } catch (RuntimeException ex) {
            throw new IOException("بنية arsc تالفة: تعذّرت قراءة مجمع النصوص");
        }
    }

    private static void parsePackage(byte[] d, int pkgOff, Parsed p)
            throws IOException {
        int headerSize = u16(d, pkgOff + 2);
        int size = u32(d, pkgOff + 4);
        int pkgEnd = pkgOff + size;
        if (headerSize < 284 || pkgEnd > d.length) {
            throw new IOException("بنية arsc تالفة: ترويسة حزمة (package) غير صالحة");
        }
        int packageId = u32(d, pkgOff + 8);
        String packageName = readUtf16Name(d, pkgOff + 12, 128);
        int typeStringsOff = u32(d, pkgOff + 268);
        int keyStringsOff = u32(d, pkgOff + 276);
        int typeIdOffset = headerSize >= 288 ? u32(d, pkgOff + 284) : 0;

        List<String> typeNames = poolAt(d, pkgOff, pkgEnd, typeStringsOff);
        List<String> keyNames = poolAt(d, pkgOff, pkgEnd, keyStringsOff);

        int off = pkgOff + headerSize;
        while (off + 8 <= pkgEnd) {
            int type = u16(d, off);
            int chunkHeader = u16(d, off + 2);
            int chunkSize = u32(d, off + 4);
            if (chunkHeader < 8 || chunkSize < chunkHeader || off + chunkSize > pkgEnd) {
                throw new IOException("بنية arsc تالفة: chunk داخل الحزمة غير صالح "
                        + "عند الإزاحة " + off);
            }
            if (type == CHUNK_TYPE) {
                parseTypeChunk(d, off, chunkSize, packageId, packageName,
                        typeIdOffset, typeNames, keyNames, p);
            }
            // typeSpec / string pools / library / overlayable / unknown: skip
            off += chunkSize;
        }
    }

    private static List<String> poolAt(byte[] d, int pkgOff, int pkgEnd, int relOff)
            throws IOException {
        if (relOff <= 0) return new ArrayList<String>();
        int off = pkgOff + relOff;
        if (off + 8 > pkgEnd || u16(d, off) != CHUNK_STRING_POOL) {
            throw new IOException("بنية arsc تالفة: مجمع أسماء الأنواع/المفاتيح مفقود");
        }
        int size = u32(d, off + 4);
        if (size < 28 || off + size > pkgEnd) {
            throw new IOException("بنية arsc تالفة: حجم مجمع أسماء غير صالح");
        }
        return parsePoolStrings(d, off, size);
    }

    private static void parseTypeChunk(byte[] d, int off, int chunkSize,
                                       int packageId, String packageName,
                                       int typeIdOffset,
                                       List<String> typeNames,
                                       List<String> keyNames, Parsed p)
            throws IOException {
        int headerSize = u16(d, off + 2);
        if (headerSize < 20) {
            throw new IOException("بنية arsc تالفة: ترويسة نوع (type) قصيرة جدًا");
        }
        int rawTypeId = d[off + 8] & 0xff;
        int typeFlags = d[off + 9] & 0xff;
        int entryCount = u32(d, off + 12);
        int entriesStart = u32(d, off + 16);
        if (entryCount < 0 || entryCount > 1000000
                || entriesStart < headerSize || entriesStart > chunkSize) {
            throw new IOException("بنية arsc تالفة: أعداد/إزاحات نوع غير معقولة");
        }
        ConfigInfo cfg = configSummary(d, off + 20,
                Math.min(headerSize - 20, chunkSize - 20));

        boolean sparse = (typeFlags & TYPE_FLAG_SPARSE) != 0;
        boolean offset16 = (typeFlags & TYPE_FLAG_OFFSET16) != 0;
        int offsetsOff = off + headerSize;
        int offsetBytes = sparse || offset16 ? entryCount * 4 : entryCount * 4;
        if (offset16 && !sparse) offsetBytes = entryCount * 2;
        if (offsetsOff + offsetBytes > off + chunkSize) {
            throw new IOException("بنية arsc تالفة: جدول إزاحات العناصر يتجاوز الـ chunk");
        }

        // collect (entryId, relativeOffset) pairs, ascending by entryId
        List<int[]> present = new ArrayList<int[]>();
        for (int i = 0; i < entryCount; i++) {
            int entryId;
            int rel;
            if (sparse) {
                entryId = u16(d, offsetsOff + i * 4);
                rel = u16(d, offsetsOff + i * 4 + 2) * 4;
            } else if (offset16) {
                int v = u16(d, offsetsOff + i * 2);
                if (v == 0xffff) continue;
                entryId = i;
                rel = v * 4;
            } else {
                int v = u32(d, offsetsOff + i * 4);
                if (v == 0xffffffff) continue;
                entryId = i;
                rel = v;
            }
            present.add(new int[]{entryId, rel});
        }
        java.util.Collections.sort(present, new java.util.Comparator<int[]>() {
            public int compare(int[] a, int[] b) { return a[0] - b[0]; }
        });

        int chunkEnd = off + chunkSize;
        for (int[] pair : present) {
            int entryId = pair[0];
            int entryOff = off + entriesStart + pair[1];
            if (pair[1] < 0 || entryOff + 8 > chunkEnd) {
                throw new IOException("بنية arsc تالفة: عنصر خارج حدود نوعه");
            }
            p.raws.add(readEntry(d, entryOff, chunkEnd, packageId, packageName,
                    rawTypeId + typeIdOffset, rawTypeId, entryId,
                    typeNames, keyNames, cfg, p));
        }
    }

    private static Raw readEntry(byte[] d, int entryOff, int chunkEnd,
                                 int packageId, String packageName,
                                 int typeId, int rawTypeId, int entryId,
                                 List<String> typeNames, List<String> keyNames,
                                 ConfigInfo cfg, Parsed p) throws IOException {
        int flags = u16(d, entryOff + 2);
        boolean compact = (flags & ENTRY_FLAG_COMPACT) != 0;
        boolean complex = (flags & ENTRY_FLAG_COMPLEX) != 0;

        Entry e = new Entry();
        e.packageId = packageId;
        e.packageName = packageName;
        e.typeId = typeId;
        e.typeName = rawTypeId >= 1 && rawTypeId - 1 < typeNames.size()
                ? typeNames.get(rawTypeId - 1) : "";
        e.entryId = entryId;
        e.config = cfg.summary;
        e.complex = complex;
        int resId = (packageId << 24) | ((typeId & 0xff) << 16) | (entryId & 0xffff);
        e.resourceId = String.format(Locale.US, "0x%08x", resId);

        Raw raw = new Raw();
        raw.entry = e;
        raw.resourceIdInt = resId;
        raw.isDefault = cfg.isDefault;
        raw.qualifierCount = cfg.qualifierCount;

        int keyIdx;
        if (compact && !complex) {
            // {uint16 key, uint16 flags|dataType<<8, uint32 data}
            keyIdx = u16(d, entryOff);
            e.valueType = (flags >> 8) & 0xff;
            int data = u32(d, entryOff + 4);
            e.value = decodeValue(e.valueType, data, p.globalStrings);
            raw.dataOff = entryOff + 4;
            raw.typeOff = entryOff + 3;
        } else {
            int entrySize = u16(d, entryOff);
            keyIdx = u32(d, entryOff + 4);
            if (complex) {
                if (entryOff + 16 > chunkEnd) {
                    throw new IOException("بنية arsc تالفة: عنصر معقّد مقطوع");
                }
                e.valueType = -1;
                e.value = complexSummary(d, entryOff, entrySize, chunkEnd, p);
                e.editable = false;
            } else {
                int valueOff = entryOff + entrySize;
                if (entrySize < 8 || valueOff + 8 > chunkEnd) {
                    throw new IOException("بنية arsc تالفة: قيمة عنصر مقطوعة");
                }
                e.valueType = d[valueOff + 3] & 0xff;
                int data = u32(d, valueOff + 4);
                e.value = decodeValue(e.valueType, data, p.globalStrings);
                raw.dataOff = valueOff + 4;
                raw.typeOff = valueOff + 3;
            }
        }
        e.key = keyIdx >= 0 && keyIdx < keyNames.size() ? keyNames.get(keyIdx) : "";
        if (!complex) {
            e.editable = isEditableType(e.valueType)
                    && (flags & ENTRY_FLAG_USES_FEATURE_FLAGS) == 0
                    && (e.valueType != TYPE_STRING || p.poolOff >= 0);
        }
        return raw;
    }

    private static boolean isEditableType(int t) {
        return t == TYPE_STRING || t == TYPE_REFERENCE
                || t == TYPE_INT_DEC || t == TYPE_INT_HEX
                || t == TYPE_INT_BOOLEAN
                || (t >= TYPE_COLOR_ARGB8 && t <= TYPE_COLOR_RGB4);
    }

    private static String complexSummary(byte[] d, int entryOff, int entrySize,
                                         int chunkEnd, Parsed p) {
        int parent = u32(d, entryOff + 8);
        int count = u32(d, entryOff + 12);
        StringBuilder sb = new StringBuilder();
        sb.append("معقّد (bag/map)");
        if (parent != 0) {
            sb.append("، أب ").append(String.format(Locale.US, "@0x%08x", parent));
        }
        sb.append("، ").append(count).append(" عنصر");
        int mapsOff = entryOff + Math.max(entrySize, 16);
        int shown = 0;
        for (int i = 0; i < count && shown < 4; i++) {
            int m = mapsOff + i * 12;
            if (m + 12 > chunkEnd) break;
            int name = u32(d, m);
            int vt = d[m + 7] & 0xff;
            int data = u32(d, m + 8);
            String v = decodeValue(vt, data, p.globalStrings);
            if (v.length() > 40) v = v.substring(0, 40) + "…";
            sb.append(shown == 0 ? ": " : "، ");
            sb.append(String.format(Locale.US, "@0x%08x", name))
                    .append('=').append(v);
            shown++;
        }
        if (count > shown) sb.append("، …");
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // value decoding / encoding
    // ------------------------------------------------------------------

    private static String decodeValue(int type, int data, List<String> global) {
        switch (type) {
            case TYPE_NULL:
                return "@null";
            case TYPE_REFERENCE:
            case TYPE_DYNAMIC_REFERENCE:
                return String.format(Locale.US, "@0x%08x", data);
            case TYPE_ATTRIBUTE:
            case TYPE_DYNAMIC_ATTRIBUTE:
                return String.format(Locale.US, "?0x%08x", data);
            case TYPE_STRING:
                return data >= 0 && data < global.size() && global.get(data) != null
                        ? global.get(data) : "";
            case TYPE_FLOAT:
                return String.valueOf(Float.intBitsToFloat(data));
            case TYPE_DIMENSION: {
                String[] units = {"px", "dp", "sp", "pt", "in", "mm"};
                int unit = data & 0x0f;
                return trimFloat(complexToFloat(data))
                        + (unit < units.length ? units[unit] : "");
            }
            case TYPE_FRACTION: {
                float v = complexToFloat(data) * 100f;
                return trimFloat(v) + ((data & 0x0f) == 1 ? "%p" : "%");
            }
            case TYPE_INT_BOOLEAN:
                return data != 0 ? "true" : "false";
            case TYPE_INT_HEX:
                return "0x" + Integer.toHexString(data);
            case TYPE_COLOR_ARGB8:
                return String.format(Locale.US, "#%08X", data);
            case TYPE_COLOR_RGB8:
                return String.format(Locale.US, "#FF%06X", data & 0xffffff);
            case TYPE_COLOR_ARGB4: {
                int a = (data >> 12) & 0xf, r = (data >> 8) & 0xf;
                int g = (data >> 4) & 0xf, b = data & 0xf;
                return String.format(Locale.US, "#%02X%02X%02X%02X",
                        a * 17, r * 17, g * 17, b * 17);
            }
            case TYPE_COLOR_RGB4: {
                int r = (data >> 8) & 0xf, g = (data >> 4) & 0xf, b = data & 0xf;
                return String.format(Locale.US, "#FF%02X%02X%02X",
                        r * 17, g * 17, b * 17);
            }
            case TYPE_INT_DEC:
                return String.valueOf(data);
            default:
                return String.format(Locale.US, "0x%08x", data);
        }
    }

    private static float complexToFloat(int complex) {
        int mantissa = complex & 0xffffff00;
        int radix = (complex >> 4) & 0x3;
        float[] multipliers = {1.0f / (1 << 8), 1.0f / (1 << 15),
                1.0f / (1 << 23), 1.0f / (1 << 31)};
        return mantissa * multipliers[radix];
    }

    private static String trimFloat(float v) {
        if (v == Math.round(v)) return String.valueOf(Math.round(v));
        return String.valueOf(v);
    }

    private static String typeNameOf(int t) {
        switch (t) {
            case -1: return "معقّد (bag/map)";
            case TYPE_NULL: return "null";
            case TYPE_REFERENCE: return "مرجع";
            case TYPE_ATTRIBUTE: return "سمة (?attr)";
            case TYPE_STRING: return "نص";
            case TYPE_FLOAT: return "عدد عشري";
            case TYPE_DIMENSION: return "بُعد (dimension)";
            case TYPE_FRACTION: return "نسبة (fraction)";
            case TYPE_DYNAMIC_REFERENCE: return "مرجع ديناميكي";
            case TYPE_DYNAMIC_ATTRIBUTE: return "سمة ديناميكية";
            case TYPE_INT_DEC: return "عدد صحيح";
            case TYPE_INT_HEX: return "عدد سداسي عشري";
            case TYPE_INT_BOOLEAN: return "منطقي";
            default:
                if (t >= TYPE_COLOR_ARGB8 && t <= TYPE_COLOR_RGB4) return "لون";
                return "نوع " + t;
        }
    }

    private static String describe(Entry e) {
        return e.resourceId + " " + e.typeName + "/" + e.key
                + " (" + e.config + ")";
    }

    private static int parseColor(String v) throws IOException {
        String s = v;
        if (s.startsWith("#")) s = s.substring(1);
        else if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        long n;
        try {
            if (s.length() == 0) throw new NumberFormatException();
            n = Long.parseLong(s, 16);
        } catch (NumberFormatException ex) {
            throw new IOException("قيمة لون غير صالحة: «" + v
                    + "» — الصيغ المقبولة #RGB أو #ARGB أو #RRGGBB أو #AARRGGBB");
        }
        switch (s.length()) {
            case 3: { // RGB
                int r = (int) (n >> 8) & 0xf, g = (int) (n >> 4) & 0xf, b = (int) n & 0xf;
                return 0xff000000 | (r * 17 << 16) | (g * 17 << 8) | b * 17;
            }
            case 4: { // ARGB
                int a = (int) (n >> 12) & 0xf, r = (int) (n >> 8) & 0xf;
                int g = (int) (n >> 4) & 0xf, b = (int) n & 0xf;
                return (a * 17 << 24) | (r * 17 << 16) | (g * 17 << 8) | b * 17;
            }
            case 6:
                return 0xff000000 | (int) n;
            case 8:
                return (int) n;
            default:
                throw new IOException("قيمة لون غير صالحة: «" + v
                        + "» — الصيغ المقبولة #RGB أو #ARGB أو #RRGGBB أو #AARRGGBB");
        }
    }

    private static boolean parseBool(String v) throws IOException {
        String s = v.toLowerCase(Locale.US);
        if (s.equals("true") || s.equals("1") || s.equals("نعم")) return true;
        if (s.equals("false") || s.equals("0") || s.equals("لا")) return false;
        throw new IOException("قيمة منطقية غير صالحة: «" + v + "» — اكتب true أو false");
    }

    private static int parseIntValue(String v) throws IOException {
        String s = v.replace("_", "");
        try {
            boolean neg = s.startsWith("-");
            String body = neg || s.startsWith("+") ? s.substring(1) : s;
            long n;
            if (body.startsWith("0x") || body.startsWith("0X")) {
                n = Long.parseLong(body.substring(2), 16);
            } else {
                n = Long.parseLong(body, 10);
            }
            if (neg) n = -n;
            if (n < Integer.MIN_VALUE || n > 0xffffffffL) {
                throw new NumberFormatException();
            }
            return (int) n;
        } catch (NumberFormatException ex) {
            throw new IOException("قيمة عدد صحيح غير صالحة: «" + v
                    + "» — اكتب عددًا عشريًا مثل 42 أو سداسيًا مثل 0x2a");
        }
    }

    private static int parseReference(String v) throws IOException {
        String s = v;
        if (s.equals("@null") || s.equals("null")) return 0;
        if (s.startsWith("@")) s = s.substring(1);
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        try {
            if (s.length() == 0 || s.length() > 8) throw new NumberFormatException();
            return (int) Long.parseLong(s, 16);
        } catch (NumberFormatException ex) {
            throw new IOException("قيمة مرجع غير صالحة: «" + v
                    + "» — اكتب مرجعًا مثل @0x7f0a0001");
        }
    }

    // ------------------------------------------------------------------
    // global string pool rebuild (append one string, preserve the rest)
    // ------------------------------------------------------------------

    private static byte[] rebuildPoolWithAppended(byte[] d, Parsed p, String value)
            throws IOException {
        int off = p.poolOff;
        int offsetsBytes = (p.poolStringCount + p.poolStyleCount) * 4;
        int gapOff = p.poolHeaderSize + offsetsBytes;
        if (p.poolStringsStart < gapOff || p.poolStringsStart > p.poolSize) {
            throw new IOException("بنية مجمع النصوص غير مدعومة للتحرير "
                    + "(بداية النصوص غير متوقعة)");
        }
        boolean hasStyles = p.poolStylesStart > p.poolStringsStart
                && p.poolStylesStart <= p.poolSize;
        if (p.poolStyleCount > 0 && !hasStyles) {
            throw new IOException("بنية مجمع النصوص غير مدعومة للتحرير "
                    + "(مواضع الستايلات غير صالحة)");
        }
        int stringDataEnd = hasStyles ? p.poolStylesStart : p.poolSize;
        int oldStringDataLen = stringDataEnd - p.poolStringsStart;
        int gapLen = p.poolStringsStart - gapOff;

        byte[] encoded = encodePoolString(value, (p.poolFlags & POOL_FLAG_UTF8) != 0);

        int newStringsStart = p.poolHeaderSize
                + (p.poolStringCount + 1 + p.poolStyleCount) * 4 + gapLen;
        int newStringDataLen = oldStringDataLen + encoded.length;
        int pad = (4 - ((newStringsStart + newStringDataLen) & 3)) & 3;
        int newStylesStart = hasStyles ? newStringsStart + newStringDataLen + pad : 0;
        int stylesLen = hasStyles ? p.poolSize - p.poolStylesStart : 0;
        int newPoolSize = hasStyles ? newStylesStart + stylesLen
                : newStringsStart + newStringDataLen + pad;

        byte[] pool = new byte[newPoolSize];
        // header (preserved verbatim, then patched fields)
        System.arraycopy(d, off, pool, 0, p.poolHeaderSize);
        put32(pool, 4, newPoolSize);
        put32(pool, 8, p.poolStringCount + 1);
        // appended string is not in sorted order: drop the SORTED flag
        // (index-based lookups are unaffected, binary search just turns off)
        put32(pool, 16, p.poolFlags & ~POOL_FLAG_SORTED);
        put32(pool, 20, newStringsStart);
        put32(pool, 24, newStylesStart);
        // string offsets: old ones unchanged (relative to stringsStart),
        // new one points just past the old string data
        int w = p.poolHeaderSize;
        System.arraycopy(d, off + p.poolHeaderSize, pool, w, p.poolStringCount * 4);
        w += p.poolStringCount * 4;
        put32(pool, w, oldStringDataLen);
        w += 4;
        // style offsets unchanged (relative to stylesStart)
        System.arraycopy(d, off + p.poolHeaderSize + p.poolStringCount * 4,
                pool, w, p.poolStyleCount * 4);
        w += p.poolStyleCount * 4;
        // any gap bytes between offsets and string data, preserved
        System.arraycopy(d, off + gapOff, pool, w, gapLen);
        w += gapLen;
        // old string data verbatim, then the new string
        System.arraycopy(d, off + p.poolStringsStart, pool, w, oldStringDataLen);
        w += oldStringDataLen;
        System.arraycopy(encoded, 0, pool, w, encoded.length);
        w += encoded.length + pad; // pad bytes stay zero
        if (hasStyles) {
            System.arraycopy(d, off + p.poolStylesStart, pool, w, stylesLen);
        }
        return pool;
    }

    private static byte[] encodePoolString(String value, boolean utf8)
            throws IOException {
        if (utf8) {
            byte[] bytes;
            try {
                bytes = value.getBytes("UTF-8");
            } catch (Exception ex) {
                throw new IOException("تعذّر ترميز النص UTF-8");
            }
            int utf16Len = value.length();
            if (utf16Len >= 0x8000 || bytes.length >= 0x8000) {
                throw new IOException("النص طويل جدًا لمجمع نصوص UTF-8 "
                        + "(الحد 32767 حرفًا/بايتًا)");
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            writeUtf8Len(out, utf16Len);
            writeUtf8Len(out, bytes.length);
            out.write(bytes, 0, bytes.length);
            out.write(0);
            return out.toByteArray();
        } else {
            byte[] bytes;
            try {
                bytes = value.getBytes("UTF-16LE");
            } catch (Exception ex) {
                throw new IOException("تعذّر ترميز النص UTF-16");
            }
            int len = value.length();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            if (len < 0x8000) {
                out.write(len & 0xff);
                out.write((len >> 8) & 0xff);
            } else {
                int hi = 0x8000 | (len >> 16);
                out.write(hi & 0xff);
                out.write((hi >> 8) & 0xff);
                out.write(len & 0xff);
                out.write((len >> 8) & 0xff);
            }
            out.write(bytes, 0, bytes.length);
            out.write(0);
            out.write(0);
            return out.toByteArray();
        }
    }

    private static void writeUtf8Len(java.io.ByteArrayOutputStream out, int len) {
        if (len < 0x80) {
            out.write(len);
        } else {
            out.write(((len >> 8) & 0x7f) | 0x80);
            out.write(len & 0xff);
        }
    }

    // ------------------------------------------------------------------
    // ResTable_config -> qualifier summary
    // ------------------------------------------------------------------

    private static final class ConfigInfo {
        String summary;
        boolean isDefault;
        int qualifierCount;
    }

    private static ConfigInfo configSummary(byte[] d, int cfgOff, int avail) {
        ConfigInfo info = new ConfigInfo();
        List<String> parts = new ArrayList<String>();
        int cfgSize = avail >= 4 ? u32(d, cfgOff) : 0;
        int limit = cfgSize > 0 ? Math.min(cfgSize, avail) : avail;
        // field readers honour the declared config size (older tables
        // carry shorter configs)
        if (limit >= 8) {
            int mcc = u16(d, cfgOff + 4);
            int mnc = u16(d, cfgOff + 6);
            if (mcc != 0) parts.add(String.format(Locale.US, "mcc%03d", mcc));
            if (mnc != 0) parts.add(String.format(Locale.US, "mnc%03d", mnc));
        }
        if (limit >= 12) {
            String lang = unpackLangOrRegion(d, cfgOff + 8, 'a');
            String region = unpackLangOrRegion(d, cfgOff + 10, '0');
            String script = limit >= 40 ? asciiField(d, cfgOff + 36, 4) : "";
            String variant = limit >= 48 ? asciiField(d, cfgOff + 40, 8) : "";
            StringBuilder loc = new StringBuilder();
            if (lang.length() > 0) loc.append(lang);
            if (script.length() > 0) {
                if (loc.length() > 0) loc.append('-');
                loc.append(script);
            }
            if (region.length() > 0) {
                if (loc.length() > 0) loc.append('-');
                loc.append('r').append(region);
            }
            if (variant.length() > 0) {
                if (loc.length() > 0) loc.append('-');
                loc.append(variant);
            }
            if (loc.length() > 0) parts.add(loc.toString());
        }
        int screenLayout = limit >= 29 ? d[cfgOff + 28] & 0xff : 0;
        int layoutDir = screenLayout & 0xc0;
        if (layoutDir == 0x40) parts.add("ldltr");
        else if (layoutDir == 0x80) parts.add("ldrtl");
        if (limit >= 32) {
            int swdp = u16(d, cfgOff + 30);
            if (swdp != 0) parts.add("sw" + swdp + "dp");
        }
        if (limit >= 36) {
            int wdp = u16(d, cfgOff + 32);
            int hdp = u16(d, cfgOff + 34);
            if (wdp != 0) parts.add("w" + wdp + "dp");
            if (hdp != 0) parts.add("h" + hdp + "dp");
        }
        switch (screenLayout & 0x0f) {
            case 1: parts.add("small"); break;
            case 2: parts.add("normal"); break;
            case 3: parts.add("large"); break;
            case 4: parts.add("xlarge"); break;
            default: break;
        }
        int longFlag = screenLayout & 0x30;
        if (longFlag == 0x10) parts.add("notlong");
        else if (longFlag == 0x20) parts.add("long");
        if (limit >= 50) {
            int layout2 = d[cfgOff + 48] & 0xff;
            int round = layout2 & 0x03;
            if (round == 1) parts.add("notround");
            else if (round == 2) parts.add("round");
            int colorMode = d[cfgOff + 49] & 0xff;
            int wide = colorMode & 0x03;
            if (wide == 1) parts.add("nowidecg");
            else if (wide == 2) parts.add("widecg");
            int hdr = colorMode & 0x0c;
            if (hdr == 0x04) parts.add("lowdr");
            else if (hdr == 0x08) parts.add("highdr");
        }
        if (limit >= 13) {
            int orient = d[cfgOff + 12] & 0xff;
            if (orient == 1) parts.add("port");
            else if (orient == 2) parts.add("land");
            else if (orient == 3) parts.add("square");
        }
        if (limit >= 30) {
            int uiMode = d[cfgOff + 29] & 0xff;
            switch (uiMode & 0x0f) {
                case 2: parts.add("desk"); break;
                case 3: parts.add("car"); break;
                case 4: parts.add("television"); break;
                case 5: parts.add("appliance"); break;
                case 6: parts.add("watch"); break;
                case 7: parts.add("vrheadset"); break;
                default: break;
            }
            int night = uiMode & 0x30;
            if (night == 0x10) parts.add("notnight");
            else if (night == 0x20) parts.add("night");
        }
        if (limit >= 16) {
            int density = u16(d, cfgOff + 14);
            if (density != 0) parts.add(densityName(density));
        }
        if (limit >= 14) {
            int touch = d[cfgOff + 13] & 0xff;
            if (touch == 1) parts.add("notouch");
            else if (touch == 2) parts.add("stylus");
            else if (touch == 3) parts.add("finger");
        }
        if (limit >= 20) {
            int keyboard = d[cfgOff + 16] & 0xff;
            int navigation = d[cfgOff + 17] & 0xff;
            int inputFlags = d[cfgOff + 18] & 0xff;
            int keysHidden = inputFlags & 0x03;
            if (keysHidden == 1) parts.add("keysexposed");
            else if (keysHidden == 2) parts.add("keyshidden");
            else if (keysHidden == 3) parts.add("keyssoft");
            if (keyboard == 1) parts.add("nokeys");
            else if (keyboard == 2) parts.add("qwerty");
            else if (keyboard == 3) parts.add("12key");
            int navHidden = (inputFlags & 0x0c) >> 2;
            if (navHidden == 1) parts.add("navexposed");
            else if (navHidden == 2) parts.add("navhidden");
            if (navigation == 1) parts.add("nonav");
            else if (navigation == 2) parts.add("dpad");
            else if (navigation == 3) parts.add("trackball");
            else if (navigation == 4) parts.add("wheel");
        }
        if (limit >= 24) {
            int sw = u16(d, cfgOff + 20);
            int sh = u16(d, cfgOff + 22);
            if (sw != 0 || sh != 0) parts.add(sw + "x" + sh);
        }
        if (limit >= 28) {
            int sdk = u16(d, cfgOff + 24);
            int minor = u16(d, cfgOff + 26);
            if (sdk != 0) {
                parts.add(minor != 0 ? "v" + sdk + "." + minor : "v" + sdk);
            }
        }
        info.isDefault = parts.isEmpty();
        info.qualifierCount = parts.size();
        if (info.isDefault) {
            info.summary = "افتراضي";
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) sb.append('-');
                sb.append(parts.get(i));
            }
            info.summary = sb.toString();
        }
        return info;
    }

    private static String densityName(int density) {
        switch (density) {
            case 120: return "ldpi";
            case 160: return "mdpi";
            case 213: return "tvdpi";
            case 240: return "hdpi";
            case 320: return "xhdpi";
            case 480: return "xxhdpi";
            case 640: return "xxxhdpi";
            case 0xfffe: return "nodpi";
            case 0xffff: return "anydpi";
            default: return density + "dpi";
        }
    }

    /** Two ASCII chars, or a packed 3-char code when the high bit is set. */
    private static String unpackLangOrRegion(byte[] d, int off, char base) {
        int b0 = d[off] & 0xff;
        int b1 = d[off + 1] & 0xff;
        if (b0 == 0 && b1 == 0) return "";
        if ((b0 & 0x80) != 0) {
            int first = b1 & 0x1f;
            int second = ((b0 & 0x03) << 3) | ((b1 >> 5) & 0x07);
            int third = (b0 >> 2) & 0x1f;
            return new String(new char[]{
                    (char) (base + first), (char) (base + second),
                    (char) (base + third)});
        }
        StringBuilder sb = new StringBuilder();
        if (b0 != 0) sb.append((char) b0);
        if (b1 != 0) sb.append((char) b1);
        return sb.toString();
    }

    private static String asciiField(byte[] d, int off, int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            int c = d[off + i] & 0xff;
            if (c == 0) break;
            if (c < 0x20 || c > 0x7e) return "";
            sb.append((char) c);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // byte helpers
    // ------------------------------------------------------------------

    private static String readUtf16Name(byte[] d, int off, int maxChars) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < maxChars; i++) {
            int c = u16(d, off + i * 2);
            if (c == 0) break;
            sb.append((char) c);
        }
        return sb.toString();
    }

    private static int u16(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8);
    }

    private static int u32(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8)
                | ((d[off + 2] & 0xff) << 16) | ((d[off + 3] & 0xff) << 24);
    }

    private static void put32(byte[] d, int off, int v) {
        d[off] = (byte) v;
        d[off + 1] = (byte) (v >> 8);
        d[off + 2] = (byte) (v >> 16);
        d[off + 3] = (byte) (v >> 24);
    }
}
