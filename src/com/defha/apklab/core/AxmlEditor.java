package com.defha.apklab.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Hand-written Android binary XML (AXML) editor, companion to
 * {@link AxmlParser}. Chunk-level model: the file is kept as a list of
 * raw chunks; only the string pool, the resource map and the element
 * chunks actually touched are rewritten, everything else is preserved
 * byte-for-byte. New strings are appended to the pool (old indices stay
 * stable, styles are preserved, same UTF-8/UTF-16 encoding is written
 * back) and the resource map is extended when new string indices pass
 * its end. Plain Java 8, no Android APIs.
 */
public final class AxmlEditor {
    private AxmlEditor() {}

    // ---- chunk types ----
    private static final int CHUNK_STRING_POOL = 0x0001;
    private static final int CHUNK_RESOURCE_MAP = 0x0180;
    private static final int CHUNK_START_NAMESPACE = 0x0100;
    private static final int CHUNK_END_NAMESPACE = 0x0101;
    private static final int CHUNK_START_ELEMENT = 0x0102;
    private static final int CHUNK_END_ELEMENT = 0x0103;

    // ---- typed value types (Res_value) ----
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

    private static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";

    // android.R.attr ids used when an attribute has to be created
    private static final int RES_NAME = 0x01010003;
    private static final int RES_LABEL = 0x01010001;
    private static final int RES_ALLOW_BACKUP = 0x01010280; // verified via aapt2
    private static final int RES_DEBUGGABLE = 0x0101000f;
    private static final int RES_MIN_SDK = 0x0101020c;
    private static final int RES_TARGET_SDK = 0x01010270; // verified via aapt2
    private static final int RES_VERSION_CODE = 0x0101021b;
    private static final int RES_VERSION_NAME = 0x0101021c;

    // ==================================================================
    // Public API
    // ==================================================================

    /** One attribute of one element, in document order. */
    public static final class Attr {
        public int ordinal;          // 0-based, across the whole document
        public String element;       // local element name, e.g. "application"
        public String namespaceUri;  // "" when the attribute has no namespace
        public String name;          // local attribute name
        public int type;             // Res_value dataType
        public String value;         // decoded like AxmlParser
        public boolean editable;
        public String typeName;      // Arabic human-readable type
    }

    /** Every attribute in the document, in document order. */
    public static List<Attr> listAttrs(byte[] axml) throws Exception {
        Doc doc = Doc.parse(axml);
        List<Attr> out = new ArrayList<Attr>();
        int ordinal = 0;
        for (int ci = 0; ci < doc.chunks.size(); ci++) {
            if (doc.chunkType(ci) != CHUNK_START_ELEMENT) continue;
            Elem el = doc.elem(ci);
            for (RawAttr ra : doc.attrs(el)) {
                Attr a = new Attr();
                a.ordinal = ordinal++;
                a.element = el.name;
                a.namespaceUri = ra.nsIdx >= 0 ? doc.str(ra.nsIdx) : "";
                a.name = doc.str(ra.nameIdx);
                a.type = ra.type;
                a.value = decodeValue(doc, ra);
                a.editable = isEditable(ra.type);
                a.typeName = typeName(ra.type);
                out.add(a);
            }
        }
        return out;
    }

    /**
     * Edit the attribute with the given ordinal (from {@link #listAttrs}).
     * newValue is parsed according to the attribute's existing type:
     * string as-is; int decimal or 0x-hex; bool true/false; color
     * #AARRGGBB or #RRGGBB; reference @7f010001 / @android:01010001
     * (and ?... for attribute references); float; dimension like 16dp
     * or 8.5sp; fraction like 50% or 50%p.
     */
    public static byte[] setAttr(byte[] axml, int ordinal, String newValue)
            throws Exception {
        if (newValue == null) throw new IOException("القيمة الجديدة فارغة");
        Doc doc = Doc.parse(axml);
        int count = 0;
        for (int ci = 0; ci < doc.chunks.size(); ci++) {
            if (doc.chunkType(ci) != CHUNK_START_ELEMENT) continue;
            Elem el = doc.elem(ci);
            List<RawAttr> attrs = doc.attrs(el);
            for (int i = 0; i < attrs.size(); i++) {
                if (count++ != ordinal) continue;
                RawAttr ra = attrs.get(i);
                if (!isEditable(ra.type)) {
                    throw new IOException("هذا النوع (" + typeName(ra.type)
                            + ") غير قابل للتحرير");
                }
                if (ra.type == TYPE_STRING) {
                    doc.modifyAttr(ci, i, TYPE_STRING, 0, newValue);
                } else {
                    ParsedValue pv = parseValue(ra.type, newValue);
                    // keep rawValue consistent when the file carries one
                    doc.modifyAttr(ci, i, ra.type, pv.data,
                            ra.rawIdx >= 0 ? pv.canonical : null);
                }
                return doc.rebuild();
            }
        }
        throw new IOException("لا توجد سمة برقم " + ordinal);
    }

    /** Summary of an AndroidManifest.xml. Empty string / 0 = absent. */
    public static final class ManifestInfo {
        public String packageName = "";
        public int versionCode;
        public String versionName = "";
        public int minSdk;
        public int targetSdk;
        public String label = "";       // plain text, or "@7f010001" reference
        public String icon = "";        // plain text, or "@7f010001" reference
        public boolean debuggable;
        public boolean allowBackup;
        public boolean hasDebuggable;   // attribute present at all
        public boolean hasAllowBackup;
        public List<String> permissions = new ArrayList<String>();
        public String mainActivity = ""; // fully qualified, "" if none found
    }

    public static ManifestInfo manifestInfo(byte[] manifest) throws Exception {
        Doc doc = Doc.parse(manifest);
        ManifestInfo info = new ManifestInfo();
        List<Frame> stack = new ArrayList<Frame>();
        for (int ci = 0; ci < doc.chunks.size(); ci++) {
            int t = doc.chunkType(ci);
            if (t == CHUNK_START_ELEMENT) {
                Elem el = doc.elem(ci);
                Frame f = new Frame();
                f.name = el.name;
                f.attrs = doc.attrs(el);
                stack.add(f);
                if ("manifest".equals(el.name) && stack.size() == 1) {
                    info.packageName = attrString(doc, f, null, "package", 0);
                    info.versionCode = attrInt(doc, f, ANDROID_NS,
                            "versionCode", RES_VERSION_CODE);
                    info.versionName = attrString(doc, f, ANDROID_NS,
                            "versionName", RES_VERSION_NAME);
                } else if ("uses-sdk".equals(el.name)) {
                    info.minSdk = attrInt(doc, f, ANDROID_NS,
                            "minSdkVersion", RES_MIN_SDK);
                    info.targetSdk = attrInt(doc, f, ANDROID_NS,
                            "targetSdkVersion", RES_TARGET_SDK);
                } else if ("uses-permission".equals(el.name)) {
                    String p = attrString(doc, f, ANDROID_NS, "name", RES_NAME);
                    if (p.length() > 0) info.permissions.add(p);
                } else if ("application".equals(el.name)) {
                    info.label = attrString(doc, f, ANDROID_NS, "label", RES_LABEL);
                    info.icon = attrString(doc, f, ANDROID_NS, "icon", 0x01010002);
                    RawAttr dbg = findAttr(doc, f.attrs, ANDROID_NS,
                            "debuggable", RES_DEBUGGABLE);
                    info.hasDebuggable = dbg != null;
                    info.debuggable = dbg != null && boolValue(doc, dbg);
                    RawAttr bak = findAttr(doc, f.attrs, ANDROID_NS,
                            "allowBackup", RES_ALLOW_BACKUP);
                    info.hasAllowBackup = bak != null;
                    info.allowBackup = bak != null && boolValue(doc, bak);
                } else if ("action".equals(el.name) || "category".equals(el.name)) {
                    String v = attrString(doc, f, ANDROID_NS, "name", RES_NAME);
                    Frame parent = stack.size() >= 2
                            ? stack.get(stack.size() - 2) : null;
                    if (parent != null && "intent-filter".equals(parent.name)) {
                        if ("android.intent.action.MAIN".equals(v)) {
                            parent.hasMain = true;
                        }
                        if ("android.intent.category.LAUNCHER".equals(v)) {
                            parent.hasLauncher = true;
                        }
                    }
                }
            } else if (t == CHUNK_END_ELEMENT) {
                if (stack.isEmpty()) continue;
                Frame f = stack.remove(stack.size() - 1);
                if ("intent-filter".equals(f.name) && f.hasMain && f.hasLauncher
                        && !stack.isEmpty()) {
                    stack.get(stack.size() - 1).isMain = true;
                }
                if (("activity".equals(f.name) || "activity-alias".equals(f.name))
                        && f.isMain && info.mainActivity.length() == 0) {
                    String n = attrString(doc, f, ANDROID_NS, "name", RES_NAME);
                    info.mainActivity = qualify(info.packageName, n);
                }
            }
        }
        return info;
    }

    /**
     * Edit one manifest field: package, versionCode, versionName, minSdk,
     * targetSdk, label, debuggable, allowBackup. Missing attributes (and a
     * missing &lt;uses-sdk&gt; element) are created with the correct
     * android namespace and resource id. A label that is an @reference
     * cannot be edited here — it lives in resources.arsc.
     */
    public static byte[] setManifestField(byte[] manifest, String field,
                                          String value) throws Exception {
        if (field == null || value == null) {
            throw new IOException("الحقل أو القيمة فارغ");
        }
        String v = value.trim();
        Doc doc = Doc.parse(manifest);
        int root = doc.findElement("manifest");
        if (root < 0) throw new IOException("لا يوجد عنصر <manifest> في الملف");

        if ("package".equals(field)) {
            if (!v.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*")) {
                throw new IOException("اسم الحزمة غير صالح: " + value);
            }
            editOrAdd(doc, root, null, "package", 0, TYPE_STRING, 0, v);
        } else if ("versionCode".equals(field)) {
            int n = parseIntValue(v, "رمز الإصدار");
            editOrAdd(doc, root, ANDROID_NS, "versionCode", RES_VERSION_CODE,
                    TYPE_INT_DEC, n, String.valueOf(n));
        } else if ("versionName".equals(field)) {
            editOrAdd(doc, root, ANDROID_NS, "versionName", RES_VERSION_NAME,
                    TYPE_STRING, 0, value);
        } else if ("minSdk".equals(field) || "targetSdk".equals(field)) {
            boolean min = "minSdk".equals(field);
            int n = parseIntValue(v, min ? "أدنى SDK" : "SDK المستهدف");
            if (n <= 0) throw new IOException("قيمة SDK يجب أن تكون أكبر من صفر");
            String attrName = min ? "minSdkVersion" : "targetSdkVersion";
            int resId = min ? RES_MIN_SDK : RES_TARGET_SDK;
            int sdk = doc.findElement("uses-sdk");
            if (sdk >= 0) {
                editOrAdd(doc, sdk, ANDROID_NS, attrName, resId,
                        TYPE_INT_DEC, n, String.valueOf(n));
            } else {
                // create <uses-sdk .../> right after <manifest ...>
                List<AttrSpec> specs = new ArrayList<AttrSpec>();
                specs.add(new AttrSpec(ANDROID_NS, attrName, resId,
                        TYPE_INT_DEC, n, String.valueOf(n)));
                doc.insertElement(root + 1, "uses-sdk", specs);
            }
        } else if ("label".equals(field)) {
            int app = requireApplication(doc);
            RawAttr existing = findAttr(doc, doc.attrs(doc.elem(app)),
                    ANDROID_NS, "label", RES_LABEL);
            if (existing != null && existing.type != TYPE_STRING) {
                throw new IOException("اسم التطبيق الحالي مرجع ("
                        + decodeValue(doc, existing)
                        + ") وليس نصًا مباشرًا؛ عدّله من ملف resources.arsc"
                        + " أو من مورد النص الذي يشير إليه");
            }
            editOrAdd(doc, app, ANDROID_NS, "label", RES_LABEL,
                    TYPE_STRING, 0, value);
        } else if ("debuggable".equals(field) || "allowBackup".equals(field)) {
            boolean dbg = "debuggable".equals(field);
            boolean b = parseBoolValue(v);
            int app = requireApplication(doc);
            editOrAdd(doc, app, ANDROID_NS, field,
                    dbg ? RES_DEBUGGABLE : RES_ALLOW_BACKUP,
                    TYPE_INT_BOOLEAN, b ? -1 : 0, b ? "true" : "false");
        } else {
            throw new IOException("حقل غير معروف: " + field
                    + " (المسموح: package, versionCode, versionName, minSdk,"
                    + " targetSdk, label, debuggable, allowBackup)");
        }
        return doc.rebuild();
    }

    /**
     * Insert &lt;uses-permission android:name="..."/&gt; after
     * &lt;uses-sdk&gt; (or right after &lt;manifest&gt; when there is no
     * uses-sdk). Adding an already-present permission is a no-op that
     * returns equivalent bytes.
     */
    public static byte[] addPermission(byte[] manifest, String permission)
            throws Exception {
        String p = permission == null ? "" : permission.trim();
        if (!p.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*")) {
            throw new IOException("اسم الصلاحية غير صالح: " + permission);
        }
        Doc doc = Doc.parse(manifest);
        int root = doc.findElement("manifest");
        if (root < 0) throw new IOException("لا يوجد عنصر <manifest> في الملف");
        if (doc.findPermission(p) >= 0) return manifest.clone();

        int insertAt = root + 1;
        int sdk = doc.findElement("uses-sdk");
        if (sdk >= 0) insertAt = doc.matchingEnd(sdk) + 1;
        List<AttrSpec> specs = new ArrayList<AttrSpec>();
        specs.add(new AttrSpec(ANDROID_NS, "name", RES_NAME,
                TYPE_STRING, 0, p));
        doc.insertElement(insertAt, "uses-permission", specs);
        return doc.rebuild();
    }

    /** Remove a &lt;uses-permission&gt;; absent permission = no-op. */
    public static byte[] removePermission(byte[] manifest, String permission)
            throws Exception {
        String p = permission == null ? "" : permission.trim();
        Doc doc = Doc.parse(manifest);
        int at = doc.findPermission(p);
        if (at < 0) return manifest.clone();
        int end = doc.matchingEnd(at);
        for (int i = end; i >= at; i--) doc.chunks.remove(i);
        return doc.rebuild();
    }

    // ==================================================================
    // Manifest helpers
    // ==================================================================

    private static final class Frame {
        String name;
        List<RawAttr> attrs;
        boolean hasMain, hasLauncher, isMain;
    }

    private static int requireApplication(Doc doc) throws IOException {
        int app = doc.findElement("application");
        if (app < 0) throw new IOException("لا يوجد عنصر <application> في المانيفست");
        return app;
    }

    private static String qualify(String pkg, String name) {
        if (name == null || name.length() == 0) return "";
        if (name.startsWith(".")) return pkg + name;
        if (name.indexOf('.') < 0 && pkg.length() > 0) return pkg + "." + name;
        return name;
    }

    /** Find attribute by namespace URI + local name (resId as fallback). */
    private static RawAttr findAttr(Doc doc, List<RawAttr> attrs, String nsUri,
                                    String name, int resId) {
        for (RawAttr ra : attrs) {
            if (!name.equals(doc.str(ra.nameIdx))) continue;
            if (nsUri == null) {
                if (ra.nsIdx < 0) return ra;
            } else if (ra.nsIdx >= 0 && nsUri.equals(doc.str(ra.nsIdx))) {
                return ra;
            } else if (ra.nsIdx < 0 && resId != 0
                    && doc.resIdOf(ra.nameIdx) == resId) {
                return ra;
            }
        }
        return null;
    }

    private static String attrString(Doc doc, Frame f, String nsUri,
                                     String name, int resId) {
        RawAttr ra = findAttr(doc, f.attrs, nsUri, name, resId);
        return ra == null ? "" : decodeValue(doc, ra);
    }

    private static int attrInt(Doc doc, Frame f, String nsUri,
                               String name, int resId) {
        RawAttr ra = findAttr(doc, f.attrs, nsUri, name, resId);
        if (ra == null) return 0;
        if (ra.type == TYPE_INT_DEC || ra.type == TYPE_INT_HEX) return ra.data;
        try {
            return Integer.parseInt(decodeValue(doc, ra).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static boolean boolValue(Doc doc, RawAttr ra) {
        if (ra.type == TYPE_INT_BOOLEAN) return ra.data != 0;
        return "true".equalsIgnoreCase(decodeValue(doc, ra).trim());
    }

    /** Edit an existing attribute in place, or append it to the element. */
    private static void editOrAdd(Doc doc, int chunkIdx, String nsUri,
                                  String name, int resId, int type, int data,
                                  String rawText) throws IOException {
        Elem el = doc.elem(chunkIdx);
        List<RawAttr> attrs = doc.attrs(el);
        RawAttr existing = findAttr(doc, attrs, nsUri, name, resId);
        if (existing != null) {
            int idx = attrs.indexOf(existing);
            // keep the original type when it already matches the intent
            // (e.g. versionCode stored as hex stays hex)
            int useType = type;
            if (type == TYPE_INT_DEC && existing.type == TYPE_INT_HEX) {
                useType = TYPE_INT_HEX;
            }
            doc.modifyAttr(chunkIdx, idx, useType, data,
                    existing.rawIdx >= 0 || type == TYPE_STRING ? rawText : null);
        } else {
            doc.addAttr(chunkIdx,
                    new AttrSpec(nsUri, name, resId, type, data, rawText));
        }
    }

    // ==================================================================
    // Value decoding (mirrors AxmlParser) and parsing for edits
    // ==================================================================

    private static boolean isEditable(int type) {
        switch (type) {
            case TYPE_REFERENCE:
            case TYPE_ATTRIBUTE:
            case TYPE_STRING:
            case TYPE_FLOAT:
            case TYPE_DIMENSION:
            case TYPE_FRACTION:
            case TYPE_INT_DEC:
            case TYPE_INT_HEX:
            case TYPE_INT_BOOLEAN:
            case TYPE_INT_COLOR_ARGB8:
            case TYPE_INT_COLOR_RGB8:
            case TYPE_INT_COLOR_ARGB4:
            case TYPE_INT_COLOR_RGB4:
                return true;
            default:
                return false;
        }
    }

    private static String typeName(int type) {
        switch (type) {
            case TYPE_NULL: return "فارغ";
            case TYPE_REFERENCE: return "مرجع (@)";
            case TYPE_ATTRIBUTE: return "مرجع سمة (?)";
            case TYPE_STRING: return "نص";
            case TYPE_FLOAT: return "عدد عشري";
            case TYPE_DIMENSION: return "بُعد (dp/px…)";
            case TYPE_FRACTION: return "نسبة (%)";
            case TYPE_INT_DEC: return "عدد صحيح";
            case TYPE_INT_HEX: return "عدد ست عشري";
            case TYPE_INT_BOOLEAN: return "منطقي (true/false)";
            case TYPE_INT_COLOR_ARGB8:
            case TYPE_INT_COLOR_RGB8:
            case TYPE_INT_COLOR_ARGB4:
            case TYPE_INT_COLOR_RGB4:
                return "لون";
            default: return "نوع غير معروف (0x" + Integer.toHexString(type) + ")";
        }
    }

    private static String decodeValue(Doc doc, RawAttr ra) {
        // references always shown in canonical form, never via raw text
        if (ra.type == TYPE_REFERENCE) return "@" + hexId(ra.data);
        if (ra.type == TYPE_ATTRIBUTE) return "?" + hexId(ra.data);
        if (ra.rawIdx >= 0 && ra.rawIdx < doc.strings.size()) {
            String raw = doc.strings.get(ra.rawIdx);
            if (raw != null) return raw;
        }
        switch (ra.type) {
            case TYPE_STRING:
                return doc.str(ra.data);
            case TYPE_FLOAT:
                return String.valueOf(Float.intBitsToFloat(ra.data));
            case TYPE_INT_BOOLEAN:
                return ra.data != 0 ? "true" : "false";
            case TYPE_INT_HEX:
                return "0x" + Integer.toHexString(ra.data);
            case TYPE_INT_COLOR_ARGB8:
            case TYPE_INT_COLOR_RGB8:
            case TYPE_INT_COLOR_ARGB4:
            case TYPE_INT_COLOR_RGB4:
                return String.format("#%08x", ra.data);
            case TYPE_DIMENSION: {
                String[] units = {"px", "dp", "sp", "pt", "in", "mm"};
                int unit = ra.data & 0x0f;
                return trimFloat(complexToFloat(ra.data))
                        + (unit < units.length ? units[unit] : "");
            }
            case TYPE_FRACTION: {
                float v = complexToFloat(ra.data) * 100f;
                return trimFloat(v) + ((ra.data & 0x0f) == 1 ? "%p" : "%");
            }
            case TYPE_NULL:
                return "";
            case TYPE_INT_DEC:
            default:
                return String.valueOf(ra.data);
        }
    }

    private static String hexId(int data) {
        if ((data & 0xff000000) == 0x01000000) {
            return "android:" + String.format("%08x", data);
        }
        return String.format("%08x", data);
    }

    private static float complexToFloat(int complex) {
        int mantissa = complex & 0xffffff00;
        int radix = (complex >> 4) & 0x3;
        // note: 1 << 31 would overflow to a negative int; use literals
        float[] multipliers = {1.0f / 256f, 1.0f / 32768f,
                1.0f / 8388608f, 1.0f / 2147483648f};
        return mantissa * multipliers[radix];
    }

    /** Inverse of complexToFloat: pick the finest radix that still fits. */
    private static int floatToComplex(float value, int unit) {
        float[] factors = {1f, 128f, 32768f, 8388608f};
        for (int radix = 3; radix >= 0; radix--) {
            double mantissa = Math.round((double) value * factors[radix]);
            if (mantissa >= -(1 << 23) && mantissa < (1 << 23)) {
                return ((int) mantissa << 8) | (radix << 4) | (unit & 0x0f);
            }
        }
        // huge value: clamp at coarsest radix
        double mantissa = Math.round((double) value);
        if (mantissa >= (1 << 23)) mantissa = (1 << 23) - 1;
        if (mantissa < -(1 << 23)) mantissa = -(1 << 23);
        return ((int) mantissa << 8) | (unit & 0x0f);
    }

    private static String trimFloat(float v) {
        if (v == Math.round(v) && Math.abs(v) < 1e9f) {
            return String.valueOf(Math.round(v));
        }
        if (Math.abs(v) < 100000f) {
            // hide binary-float noise: 33.500004 -> "33.5"
            String s = String.format(java.util.Locale.US, "%.4f", v);
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
            return s;
        }
        return String.valueOf(v);
    }

    private static final class ParsedValue {
        int data;
        String canonical; // text form stored in rawValue
    }

    private static ParsedValue parsed(int data, String canonical) {
        ParsedValue p = new ParsedValue();
        p.data = data;
        p.canonical = canonical;
        return p;
    }

    private static ParsedValue parseValue(int type, String newValue)
            throws IOException {
        String v = newValue.trim();
        switch (type) {
            case TYPE_INT_DEC:
            case TYPE_INT_HEX: {
                int n = parseIntValue(v, "العدد");
                return parsed(n, type == TYPE_INT_HEX
                        ? "0x" + Integer.toHexString(n) : String.valueOf(n));
            }
            case TYPE_INT_BOOLEAN: {
                boolean b = parseBoolValue(v);
                return parsed(b ? -1 : 0, b ? "true" : "false");
            }
            case TYPE_INT_COLOR_ARGB8:
            case TYPE_INT_COLOR_RGB8:
            case TYPE_INT_COLOR_ARGB4:
            case TYPE_INT_COLOR_RGB4: {
                int c = parseColorValue(v);
                return parsed(c, String.format("#%08x", c));
            }
            case TYPE_REFERENCE:
            case TYPE_ATTRIBUTE: {
                int id = parseReferenceValue(v, type == TYPE_ATTRIBUTE);
                return parsed(id, (type == TYPE_ATTRIBUTE ? "?" : "@") + hexId(id));
            }
            case TYPE_FLOAT: {
                float f;
                try {
                    f = Float.parseFloat(v);
                } catch (NumberFormatException e) {
                    throw new IOException("قيمة عشرية غير صالحة: " + newValue);
                }
                return parsed(Float.floatToIntBits(f), String.valueOf(f));
            }
            case TYPE_DIMENSION: {
                return parseDimensionValue(v);
            }
            case TYPE_FRACTION: {
                return parseFractionValue(v);
            }
            default:
                throw new IOException("هذا النوع (" + typeName(type)
                        + ") غير قابل للتحرير");
        }
    }

    private static int parseIntValue(String v, String what) throws IOException {
        String s = v.trim();
        try {
            boolean neg = s.startsWith("-");
            String body = (neg || s.startsWith("+")) ? s.substring(1) : s;
            long n;
            if (body.startsWith("0x") || body.startsWith("0X")) {
                n = Long.parseLong(body.substring(2), 16);
            } else {
                n = Long.parseLong(body, 10);
            }
            if (neg) n = -n;
            if (n < Integer.MIN_VALUE || n > 0xffffffffL) {
                throw new NumberFormatException("out of range");
            }
            return (int) n;
        } catch (NumberFormatException e) {
            throw new IOException("قيمة " + what + " غير صالحة: " + v
                    + " (اكتب عددًا عشريًا أو 0x…) ");
        }
    }

    private static boolean parseBoolValue(String v) throws IOException {
        if ("true".equalsIgnoreCase(v) || "1".equals(v)) return true;
        if ("false".equalsIgnoreCase(v) || "0".equals(v)) return false;
        throw new IOException("قيمة منطقية غير صالحة: " + v
                + " (اكتب true أو false)");
    }

    private static int parseColorValue(String v) throws IOException {
        String s = v.startsWith("#") ? v.substring(1) : v;
        try {
            if (s.length() == 8) return (int) Long.parseLong(s, 16);
            if (s.length() == 6) return 0xff000000 | Integer.parseInt(s, 16);
            if (s.length() == 4) { // #ARGB
                int n = Integer.parseInt(s, 16);
                int a = (n >> 12) & 0xf, r = (n >> 8) & 0xf;
                int g = (n >> 4) & 0xf, b = n & 0xf;
                return ((a << 4 | a) << 24) | ((r << 4 | r) << 16)
                        | ((g << 4 | g) << 8) | (b << 4 | b);
            }
            if (s.length() == 3) { // #RGB
                int n = Integer.parseInt(s, 16);
                int r = (n >> 8) & 0xf, g = (n >> 4) & 0xf, b = n & 0xf;
                return 0xff000000 | ((r << 4 | r) << 16)
                        | ((g << 4 | g) << 8) | (b << 4 | b);
            }
        } catch (NumberFormatException e) {
            // fall through to error below
        }
        throw new IOException("لون غير صالح: " + v
                + " (اكتبه بصيغة #AARRGGBB أو #RRGGBB)");
    }

    private static int parseReferenceValue(String v, boolean attribute)
            throws IOException {
        String s = v.trim();
        if (s.startsWith("@") || s.startsWith("?")) s = s.substring(1);
        boolean android = false;
        if (s.startsWith("android:")) {
            android = true;
            s = s.substring("android:".length());
        }
        // tolerate a type/name tail like @string/app_name? No: ids only.
        try {
            if (s.length() == 0 || s.length() > 8) {
                throw new NumberFormatException("bad length");
            }
            long n = Long.parseLong(s, 16);
            if (android && (n >> 24) == 0) n |= 0x01000000L;
            return (int) n;
        } catch (NumberFormatException e) {
            throw new IOException("مرجع غير صالح: " + v + " (اكتبه بصيغة "
                    + (attribute ? "?7f010001 أو ?android:01010001"
                                 : "@7f010001 أو @android:01010001") + ")");
        }
    }

    private static ParsedValue parseDimensionValue(String v) throws IOException {
        String[] units = {"px", "dp", "sp", "pt", "in", "mm"};
        String s = v.trim().toLowerCase(java.util.Locale.US);
        int unit = 1; // bare number = dp
        String num = s;
        if (s.endsWith("dip")) {
            unit = 1;
            num = s.substring(0, s.length() - 3);
        } else {
            for (int i = 0; i < units.length; i++) {
                if (s.endsWith(units[i])) {
                    unit = i;
                    num = s.substring(0, s.length() - units[i].length());
                    break;
                }
            }
        }
        float f;
        try {
            f = Float.parseFloat(num.trim());
        } catch (NumberFormatException e) {
            throw new IOException("بُعد غير صالح: " + v
                    + " (اكتبه مثل 16dp أو 8.5sp أو 12px)");
        }
        return parsed(floatToComplex(f, unit), trimFloat(f) + units[unit]);
    }

    private static ParsedValue parseFractionValue(String v) throws IOException {
        String s = v.trim();
        int unit = 0;
        if (s.endsWith("%p")) {
            unit = 1;
            s = s.substring(0, s.length() - 2);
        } else if (s.endsWith("%")) {
            s = s.substring(0, s.length() - 1);
        }
        float pct;
        try {
            pct = Float.parseFloat(s.trim());
        } catch (NumberFormatException e) {
            throw new IOException("نسبة غير صالحة: " + v + " (اكتبها مثل 50%)");
        }
        return parsed(floatToComplex(pct / 100f, unit),
                trimFloat(pct) + (unit == 1 ? "%p" : "%"));
    }

    // ==================================================================
    // Chunk-level document model
    // ==================================================================

    private static final class RawAttr {
        int nsIdx, nameIdx, rawIdx, type, data;
    }

    private static final class Elem {
        int chunkIdx;
        String name;
        int attrStart, attrSize, attrCount;
        int attrsOff() { return 16 + attrStart; } // within the chunk
    }

    /** Attribute to create. For TYPE_STRING, rawText is the value itself. */
    private static final class AttrSpec {
        final String nsUri;   // null = no namespace
        final String name;
        final int resId;      // 0 = none
        final int type;
        final int data;
        final String rawText; // null = rawValue -1

        AttrSpec(String nsUri, String name, int resId, int type, int data,
                 String rawText) {
            this.nsUri = nsUri;
            this.name = name;
            this.resId = resId;
            this.type = type;
            this.data = data;
            this.rawText = rawText;
        }
    }

    private static final class Doc {
        final List<byte[]> chunks = new ArrayList<byte[]>();
        int poolIdx = -1;
        int mapIdx = -1;
        // string pool state
        final List<String> strings = new ArrayList<String>();
        boolean utf8;
        int poolFlags;
        int styleCount;
        int[] styleOffsets = new int[0];
        byte[] stylesData = new byte[0];
        boolean poolDirty;
        // resource map state
        int[] resIds = new int[0];
        boolean mapDirty;

        static Doc parse(byte[] d) throws IOException {
            if (d == null || d.length < 8 || u16(d, 0) != 0x0003
                    || u16(d, 2) != 8) {
                throw new IOException("ليس ملف XML ثنائيًا (AXML) صالحًا");
            }
            Doc doc = new Doc();
            int off = 8;
            while (off + 8 <= d.length) {
                int type = u16(d, off);
                int size = u32(d, off + 4);
                if (size < 8 || off + size > d.length) {
                    throw new IOException("ملف AXML تالف (حجم جزء غير صالح)");
                }
                byte[] chunk = new byte[size];
                System.arraycopy(d, off, chunk, 0, size);
                if (type == CHUNK_STRING_POOL && doc.poolIdx < 0) {
                    doc.poolIdx = doc.chunks.size();
                    doc.readPool(chunk);
                } else if (type == CHUNK_RESOURCE_MAP && doc.mapIdx < 0) {
                    doc.mapIdx = doc.chunks.size();
                    int headerSize = u16(chunk, 2);
                    int count = Math.max(0, (size - headerSize) / 4);
                    doc.resIds = new int[count];
                    for (int i = 0; i < count; i++) {
                        doc.resIds[i] = u32(chunk, headerSize + i * 4);
                    }
                }
                doc.chunks.add(chunk);
                off += size;
            }
            if (doc.poolIdx < 0) {
                throw new IOException("ملف AXML بلا تجمّع نصوص (string pool)");
            }
            return doc;
        }

        private void readPool(byte[] c) {
            int headerSize = u16(c, 2);
            int stringCount = u32(c, 8);
            styleCount = u32(c, 12);
            poolFlags = u32(c, 16);
            int stringsStart = u32(c, 20);
            int stylesStart = u32(c, 24);
            utf8 = (poolFlags & (1 << 8)) != 0;
            for (int i = 0; i < stringCount; i++) {
                int p = headerSize + i * 4;
                if (p + 4 > c.length) { strings.add(""); continue; }
                int pos = stringsStart + u32(c, p);
                strings.add(pos >= 0 && pos < c.length
                        ? (utf8 ? readUtf8(c, pos) : readUtf16(c, pos)) : "");
            }
            if (styleCount > 0) {
                styleOffsets = new int[styleCount];
                for (int i = 0; i < styleCount; i++) {
                    int p = headerSize + (stringCount + i) * 4;
                    styleOffsets[i] = p + 4 <= c.length ? u32(c, p) : 0;
                }
                if (stylesStart > 0 && stylesStart < c.length) {
                    stylesData = new byte[c.length - stylesStart];
                    System.arraycopy(c, stylesStart, stylesData, 0,
                            stylesData.length);
                }
            }
        }

        int chunkType(int ci) { return u16(chunks.get(ci), 0); }

        String str(int idx) {
            if (idx < 0 || idx >= strings.size() || strings.get(idx) == null) {
                return "";
            }
            return strings.get(idx);
        }

        int resIdOf(int stringIdx) {
            return stringIdx >= 0 && stringIdx < resIds.length
                    ? resIds[stringIdx] : 0;
        }

        /** Existing index, or append (old indices stay stable). */
        int ensureString(String s) throws IOException {
            int i = strings.indexOf(s);
            if (i >= 0) return i;
            if (utf8 && s.length() > 0x7fff) {
                throw new IOException("النص طويل جدًا لتجمّع UTF-8");
            }
            strings.add(s);
            poolDirty = true;
            return strings.size() - 1;
        }

        /** Make the resource map cover stringIdx and carry resId there. */
        void ensureResId(int stringIdx, int resId) {
            if (resId == 0) return;
            if (resIds.length <= stringIdx) {
                int[] grown = new int[stringIdx + 1];
                System.arraycopy(resIds, 0, grown, 0, resIds.length);
                resIds = grown;
                mapDirty = true;
            }
            if (resIds[stringIdx] == 0) {
                resIds[stringIdx] = resId;
                mapDirty = true;
            }
        }

        Elem elem(int ci) {
            byte[] c = chunks.get(ci);
            Elem el = new Elem();
            el.chunkIdx = ci;
            el.name = str(u32(c, 20));
            el.attrStart = u16(c, 24);
            el.attrSize = u16(c, 26);
            el.attrCount = u16(c, 28);
            return el;
        }

        List<RawAttr> attrs(Elem el) {
            byte[] c = chunks.get(el.chunkIdx);
            List<RawAttr> out = new ArrayList<RawAttr>();
            for (int i = 0; i < el.attrCount; i++) {
                int a = el.attrsOff() + i * el.attrSize;
                if (a + 20 > c.length) break;
                RawAttr ra = new RawAttr();
                ra.nsIdx = u32(c, a);
                ra.nameIdx = u32(c, a + 4);
                ra.rawIdx = u32(c, a + 8);
                ra.type = c[a + 15] & 0xff;
                ra.data = u32(c, a + 16);
                out.add(ra);
            }
            return out;
        }

        int findElement(String name) {
            for (int ci = 0; ci < chunks.size(); ci++) {
                if (chunkType(ci) == CHUNK_START_ELEMENT
                        && name.equals(elem(ci).name)) {
                    return ci;
                }
            }
            return -1;
        }

        /** Chunk index of the end element matching the start at startIdx. */
        int matchingEnd(int startIdx) throws IOException {
            int depth = 0;
            for (int ci = startIdx; ci < chunks.size(); ci++) {
                int t = chunkType(ci);
                if (t == CHUNK_START_ELEMENT) depth++;
                else if (t == CHUNK_END_ELEMENT) {
                    depth--;
                    if (depth == 0) return ci;
                }
            }
            throw new IOException("ملف AXML تالف (عنصر بلا نهاية)");
        }

        int findPermission(String permission) {
            for (int ci = 0; ci < chunks.size(); ci++) {
                if (chunkType(ci) != CHUNK_START_ELEMENT) continue;
                Elem el = elem(ci);
                if (!"uses-permission".equals(el.name)) continue;
                RawAttr ra = findAttr(this, attrs(el), ANDROID_NS, "name",
                        RES_NAME);
                if (ra != null && permission.equals(decodeValue(this, ra))) {
                    return ci;
                }
            }
            return -1;
        }

        /** Rewrite one attribute inside its element chunk. */
        void modifyAttr(int chunkIdx, int attrIndex, int type, int data,
                        String rawText) throws IOException {
            Elem el = elem(chunkIdx);
            byte[] c = chunks.get(chunkIdx).clone();
            int a = el.attrsOff() + attrIndex * el.attrSize;
            int rawIdx = rawText == null ? -1 : ensureString(rawText);
            if (type == TYPE_STRING) data = rawIdx;
            put32(c, a + 8, rawIdx);
            put16(c, a + 12, 8);      // typedValue size
            c[a + 14] = 0;            // res0
            c[a + 15] = (byte) type;
            put32(c, a + 16, data);
            chunks.set(chunkIdx, c);
        }

        /** Append a new attribute at the end of an element's attr list. */
        void addAttr(int chunkIdx, AttrSpec spec) throws IOException {
            if (spec.nsUri != null) ensureNamespace(spec.nsUri);
            // chunkIdx may have shifted if a namespace chunk was inserted
            chunkIdx = relocate(chunkIdx);
            Elem el = elem(chunkIdx);
            byte[] old = chunks.get(chunkIdx);
            int attrSize = Math.max(20, el.attrSize);
            int attrsEnd = el.attrsOff() + el.attrCount * el.attrSize;
            byte[] c = new byte[old.length + attrSize];
            System.arraycopy(old, 0, c, 0, attrsEnd);
            System.arraycopy(old, attrsEnd, c, attrsEnd + attrSize,
                    old.length - attrsEnd);
            writeAttr(c, attrsEnd, spec);
            put32(c, 4, c.length);
            put16(c, 28, el.attrCount + 1);
            chunks.set(chunkIdx, c);
        }

        // ensureNamespace inserts before the first element; elements after
        // it shift by one. Track the shift via a marker on the chunk list.
        private int nsShift;
        private int relocate(int chunkIdx) {
            int r = chunkIdx + nsShift;
            nsShift = 0;
            return r;
        }

        /** Insert a start+end element pair at chunk position pos. */
        void insertElement(int pos, String name, List<AttrSpec> specs)
                throws IOException {
            for (AttrSpec s : specs) {
                if (s.nsUri != null) ensureNamespace(s.nsUri);
            }
            pos += nsShift;
            nsShift = 0;
            int nameIdx = ensureString(name);
            byte[] start = new byte[36 + specs.size() * 20];
            put16(start, 0, CHUNK_START_ELEMENT);
            put16(start, 2, 16);
            put32(start, 4, start.length);
            put32(start, 8, 0);        // line number
            put32(start, 12, -1);      // comment
            put32(start, 16, -1);      // element ns
            put32(start, 20, nameIdx);
            put16(start, 24, 20);      // attributeStart
            put16(start, 26, 20);      // attributeSize
            put16(start, 28, specs.size());
            put16(start, 30, 0xffff);  // idIndex
            put16(start, 32, 0xffff);  // classIndex
            put16(start, 34, 0xffff);  // styleIndex
            for (int i = 0; i < specs.size(); i++) {
                writeAttr(start, 36 + i * 20, specs.get(i));
            }
            byte[] end = new byte[24];
            put16(end, 0, CHUNK_END_ELEMENT);
            put16(end, 2, 16);
            put32(end, 4, end.length);
            put32(end, 8, 0);
            put32(end, 12, -1);
            put32(end, 16, -1);
            put32(end, 20, nameIdx);
            chunks.add(pos, start);
            chunks.add(pos + 1, end);
        }

        private void writeAttr(byte[] c, int a, AttrSpec spec)
                throws IOException {
            int nsIdx = spec.nsUri == null ? -1 : ensureString(spec.nsUri);
            int nameIdx = ensureString(spec.name);
            ensureResId(nameIdx, spec.resId);
            int rawIdx = spec.rawText == null ? -1 : ensureString(spec.rawText);
            int data = spec.type == TYPE_STRING ? rawIdx : spec.data;
            put32(c, a, nsIdx);
            put32(c, a + 4, nameIdx);
            put32(c, a + 8, rawIdx);
            put16(c, a + 12, 8);
            c[a + 14] = 0;
            c[a + 15] = (byte) spec.type;
            put32(c, a + 16, data);
        }

        /** Add a start/end namespace pair if the URI is not declared. */
        void ensureNamespace(String uri) throws IOException {
            for (int ci = 0; ci < chunks.size(); ci++) {
                if (chunkType(ci) == CHUNK_START_NAMESPACE
                        && uri.equals(str(u32(chunks.get(ci), 20)))) {
                    return;
                }
            }
            int prefixIdx = ensureString(
                    ANDROID_NS.equals(uri) ? "android" : "ns");
            int uriIdx = ensureString(uri);
            byte[] start = namespaceChunk(CHUNK_START_NAMESPACE, prefixIdx, uriIdx);
            byte[] end = namespaceChunk(CHUNK_END_NAMESPACE, prefixIdx, uriIdx);
            int firstElem = -1;
            for (int ci = 0; ci < chunks.size(); ci++) {
                if (chunkType(ci) == CHUNK_START_ELEMENT) { firstElem = ci; break; }
            }
            if (firstElem < 0) firstElem = chunks.size();
            chunks.add(firstElem, start);
            chunks.add(end); // outermost namespace closes last
            nsShift++;
            if (poolIdx >= firstElem) poolIdx++;
            if (mapIdx >= firstElem) mapIdx++;
        }

        private byte[] namespaceChunk(int type, int prefixIdx, int uriIdx) {
            byte[] c = new byte[24];
            put16(c, 0, type);
            put16(c, 2, 16);
            put32(c, 4, c.length);
            put32(c, 8, 0);
            put32(c, 12, -1);
            put32(c, 16, prefixIdx);
            put32(c, 20, uriIdx);
            return c;
        }

        /** Assemble the file, rewriting pool / resource map if dirty. */
        byte[] rebuild() throws IOException {
            if (poolDirty && mapIdx >= 0 && resIds.length < strings.size()) {
                // resource map must cover every string index
                int[] grown = new int[strings.size()];
                System.arraycopy(resIds, 0, grown, 0, resIds.length);
                resIds = grown;
                mapDirty = true;
            }
            if (poolDirty) chunks.set(poolIdx, buildPool());
            if (mapDirty) {
                byte[] map = buildResourceMap();
                if (mapIdx >= 0) {
                    chunks.set(mapIdx, map);
                } else {
                    chunks.add(poolIdx + 1, map);
                    mapIdx = poolIdx + 1;
                }
            }
            int total = 8;
            for (byte[] c : chunks) total += c.length;
            byte[] out = new byte[total];
            put16(out, 0, 0x0003);
            put16(out, 2, 8);
            put32(out, 4, total);
            int off = 8;
            for (byte[] c : chunks) {
                System.arraycopy(c, 0, out, off, c.length);
                off += c.length;
            }
            return out;
        }

        private byte[] buildResourceMap() {
            byte[] c = new byte[8 + resIds.length * 4];
            put16(c, 0, CHUNK_RESOURCE_MAP);
            put16(c, 2, 8);
            put32(c, 4, c.length);
            for (int i = 0; i < resIds.length; i++) {
                put32(c, 8 + i * 4, resIds[i]);
            }
            return c;
        }

        private byte[] buildPool() throws IOException {
            int n = strings.size();
            byte[][] encoded = new byte[n][];
            int dataLen = 0;
            int[] offsets = new int[n];
            for (int i = 0; i < n; i++) {
                encoded[i] = utf8 ? encodeUtf8(strings.get(i))
                                  : encodeUtf16(strings.get(i));
                offsets[i] = dataLen;
                dataLen += align4(encoded[i].length);
            }
            int headerSize = 28;
            int stringsStart = headerSize + 4 * (n + styleCount);
            int stylesStart = styleCount > 0 ? stringsStart + dataLen : 0;
            int size = align4((styleCount > 0
                    ? stylesStart + stylesData.length
                    : stringsStart + dataLen));
            byte[] c = new byte[size];
            put16(c, 0, CHUNK_STRING_POOL);
            put16(c, 2, headerSize);
            put32(c, 4, size);
            put32(c, 8, n);
            put32(c, 12, styleCount);
            // appended strings break sort order: clear the SORTED flag
            put32(c, 16, poolFlags & ~1);
            put32(c, 20, stringsStart);
            put32(c, 24, stylesStart);
            for (int i = 0; i < n; i++) {
                put32(c, headerSize + i * 4, offsets[i]);
            }
            for (int i = 0; i < styleCount; i++) {
                put32(c, headerSize + (n + i) * 4,
                        i < styleOffsets.length ? styleOffsets[i] : 0);
            }
            for (int i = 0; i < n; i++) {
                System.arraycopy(encoded[i], 0, c,
                        stringsStart + offsets[i], encoded[i].length);
            }
            if (styleCount > 0 && stylesData.length > 0) {
                System.arraycopy(stylesData, 0, c, stylesStart,
                        Math.min(stylesData.length, size - stylesStart));
            }
            return c;
        }
    }

    // ==================================================================
    // String pool codecs
    // ==================================================================

    private static String readUtf8(byte[] d, int pos) {
        int p = pos;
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

    private static byte[] encodeUtf8(String s) throws IOException {
        byte[] body = s.getBytes("UTF-8");
        if (s.length() > 0x7fff || body.length > 0x7fff) {
            throw new IOException("النص طويل جدًا لتجمّع UTF-8");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeUtf8Length(out, s.length());   // UTF-16 length first
        writeUtf8Length(out, body.length);  // then UTF-8 byte length
        out.write(body, 0, body.length);
        out.write(0);
        return out.toByteArray();
    }

    private static void writeUtf8Length(ByteArrayOutputStream out, int len) {
        if (len < 0x80) {
            out.write(len);
        } else {
            out.write(0x80 | (len >> 8));
            out.write(len & 0xff);
        }
    }

    private static byte[] encodeUtf16(String s) {
        int len = s.length();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (len < 0x8000) {
            write16(out, len);
        } else {
            write16(out, 0x8000 | (len >> 16));
            write16(out, len & 0xffff);
        }
        for (int i = 0; i < len; i++) write16(out, s.charAt(i));
        write16(out, 0);
        return out.toByteArray();
    }

    private static void write16(ByteArrayOutputStream out, int v) {
        out.write(v & 0xff);
        out.write((v >> 8) & 0xff);
    }

    // ==================================================================
    // Little-endian helpers
    // ==================================================================

    private static int align4(int n) { return (n + 3) & ~3; }

    private static int u16(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8);
    }

    private static int u32(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8)
                | ((d[off + 2] & 0xff) << 16) | ((d[off + 3] & 0xff) << 24);
    }

    private static void put16(byte[] d, int off, int v) {
        d[off] = (byte) v;
        d[off + 1] = (byte) (v >> 8);
    }

    private static void put32(byte[] d, int off, int v) {
        d[off] = (byte) v;
        d[off + 1] = (byte) (v >> 8);
        d[off + 2] = (byte) (v >> 16);
        d[off + 3] = (byte) (v >> 24);
    }
}
