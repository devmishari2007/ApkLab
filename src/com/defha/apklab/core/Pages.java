package com.defha.apklab.core;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.instruction.formats.Instruction21c;
import org.jf.dexlib2.iface.instruction.formats.Instruction31i;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.iface.reference.TypeReference;

/**
 * «الصفحات» engine (v1.7): detects app screens (activities, fragments,
 * dialogs, bottom sheets, Compose screens, orphan layouts), maps them to
 * layout files, decodes layout AXML into a node tree, resolves texts /
 * colors / drawables through resources.arsc, and builds a pure-Java
 * preview model the Activity renders as real Views (Android-Studio-like
 * approximation). Plain Java 8, no Android APIs.
 */
public final class Pages {
    private Pages() {}

    public static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";

    // ================= AXML node tree =================
    public static final class Attr {
        public String ns = "";
        public String name = "";
        public String value = "";   // decoded like AxmlParser
        public int type;            // Res_value dataType
        public int data;            // raw Res_value data
        public int ordinal;         // matches AxmlEditor.listAttrs ordinal
        public boolean editable;
    }

    public static final class Node {
        public String name = "";
        public final List<Attr> attrs = new ArrayList<Attr>();
        public final List<Node> children = new ArrayList<Node>();
        public Attr attr(String name) {
            for (Attr a : attrs) if (a.name.equals(name)) return a;
            return null;
        }
        public String attrValue(String name) {
            Attr a = attr(name);
            return a != null ? a.value : null;
        }
        public int countAll() {
            int n = 1;
            for (Node c : children) n += c.countAll();
            return n;
        }
    }

    /** Parse binary XML into an element tree; null when not AXML. */
    public static Node parseTree(byte[] d) {
        if (!AxmlParser.looksLikeAxml(d)) return null;
        List<String> strings = new ArrayList<String>();
        Node root = null;
        List<Node> stack = new ArrayList<Node>();
        int ordinal = 0;
        int off = 8;
        while (off + 8 <= d.length) {
            int type = u16(d, off);
            int headerSize = u16(d, off + 2);
            int chunkSize = u32(d, off + 4);
            if (chunkSize < 8 || off + chunkSize > d.length + 8) break;
            if (type == 0x0001) {
                strings = AxmlParser.parseStringPool(d, off);
            } else if (type == 0x0102) { // start element
                int nameIdx = u32(d, off + 20);
                int attrStart = u16(d, off + 24);
                int attrSize = u16(d, off + 26);
                int attrCount = u16(d, off + 28);
                Node node = new Node();
                node.name = str(strings, nameIdx);
                int attrsOff = off + 16 + attrStart;
                for (int i = 0; i < attrCount; i++) {
                    int a = attrsOff + i * attrSize;
                    if (a + 20 > d.length) break;
                    Attr at = new Attr();
                    int aNs = u32(d, a);
                    at.ns = aNs >= 0 ? str(strings, aNs) : "";
                    at.name = str(strings, u32(d, a + 4));
                    int aRaw = u32(d, a + 8);
                    at.type = d[a + 15] & 0xff;
                    at.data = u32(d, a + 16);
                    at.ordinal = ordinal++;
                    at.value = attrValue(strings, aRaw, at.type, at.data);
                    at.editable = at.type == 0x03 || at.type == 0x10
                            || at.type == 0x11 || at.type == 0x12
                            || at.type == 0x01 || at.type == 0x02
                            || at.type == 0x04 || at.type == 0x05
                            || at.type == 0x06
                            || (at.type >= 0x1c && at.type <= 0x1f);
                    node.attrs.add(at);
                }
                if (stack.isEmpty()) {
                    if (root == null) root = node;
                } else {
                    stack.get(stack.size() - 1).children.add(node);
                }
                stack.add(node);
            } else if (type == 0x0103) { // end element
                if (!stack.isEmpty()) stack.remove(stack.size() - 1);
            }
            if (chunkSize <= 0) break;
            off += chunkSize;
        }
        return root;
    }

    private static String attrValue(List<String> strings, int rawIdx,
                                    int type, int data) {
        if (rawIdx >= 0 && rawIdx < strings.size()
                && strings.get(rawIdx) != null && type == 0x03) {
            return strings.get(rawIdx);
        }
        switch (type) {
            case 0x03: return str(strings, data);
            case 0x01: return "@" + hexId(data);
            case 0x02: return "?" + hexId(data);
            case 0x04: return String.valueOf(Float.intBitsToFloat(data));
            case 0x12: return data != 0 ? "true" : "false";
            case 0x11: return "0x" + Integer.toHexString(data);
            case 0x1c: case 0x1d: case 0x1e: case 0x1f:
                return String.format(Locale.US, "#%08x", data);
            case 0x05: {
                String[] units = {"px", "dp", "sp", "pt", "in", "mm"};
                int unit = data & 0x0f;
                return trimFloat(complexToFloat(data))
                        + (unit < units.length ? units[unit] : "");
            }
            case 0x06: {
                float v = complexToFloat(data) * 100f;
                return trimFloat(v) + ((data & 0x0f) == 1 ? "%p" : "%");
            }
            case 0x00: return "";
            default: return String.valueOf(data);
        }
    }

    private static String hexId(int data) {
        if ((data & 0xff000000) == 0x01000000) {
            return "android:" + String.format(Locale.US, "%08x", data);
        }
        return String.format(Locale.US, "%08x", data);
    }

    public static float complexToFloat(int complex) {
        int mantissa = complex & 0xffffff00;
        int radix = (complex >> 4) & 0x3;
        float[] mult = {1.0f / 256f, 1.0f / 32768f,
                1.0f / 8388608f, 1.0f / 2147483648f};
        return mantissa * mult[radix];
    }

    private static String trimFloat(float v) {
        if (v == Math.round(v)) return String.valueOf(Math.round(v));
        return String.valueOf(v);
    }

    private static String str(List<String> strings, int idx) {
        if (idx < 0 || idx >= strings.size() || strings.get(idx) == null) {
            return "";
        }
        return strings.get(idx);
    }

    private static int u16(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8);
    }

    private static int u32(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8)
                | ((d[off + 2] & 0xff) << 16) | ((d[off + 3] & 0xff) << 24);
    }

    // ================= resource resolver =================
    public static final class Resolver {
        public final Map<Integer, ArscEditor.Entry> byId =
                new HashMap<Integer, ArscEditor.Entry>();
        public final Map<String, ArscEditor.Entry> byTypeKey =
                new HashMap<String, ArscEditor.Entry>();
        public final List<ArscEditor.Entry> all =
                new ArrayList<ArscEditor.Entry>();

        public Resolver(List<ArscEditor.Entry> entries) {
            if (entries == null) return;
            all.addAll(entries);
            for (ArscEditor.Entry e : entries) {
                int id = parseResId(e.resourceId);
                boolean def = e.config == null || e.config.length() == 0
                        || "default".equals(e.config);
                if (!byId.containsKey(id) || def) byId.put(id, e);
                String tk = e.typeName + "/" + e.key;
                if (!byTypeKey.containsKey(tk) || def) byTypeKey.put(tk, e);
            }
        }

        public ArscEditor.Entry byId(int id) { return byId.get(id); }

        public ArscEditor.Entry byTypeKey(String type, String key) {
            return byTypeKey.get(type + "/" + key);
        }

        /** Follow reference chains (max 5) to a final entry. */
        public ArscEditor.Entry resolve(ArscEditor.Entry e) {
            int guard = 0;
            while (e != null && e.valueType == 0x01 && guard++ < 5) {
                int ref = parseRefValue(e.value);
                if (ref == 0) break;
                ArscEditor.Entry next = byId.get(ref);
                if (next == null || next == e) break;
                e = next;
            }
            return e;
        }

        /** Human text for an attribute: literal, or resolved @string. */
        public String resolveText(Attr a) {
            if (a == null) return "";
            if (a.type == 0x01) {
                ArscEditor.Entry e = resolve(byId.get(a.data));
                if (e != null && e.value != null) return e.value;
                return a.value;
            }
            return a.value != null ? a.value : "";
        }

        /** ARGB color for an attribute, or null. Follows @color refs. */
        public Integer resolveColor(Attr a) {
            if (a == null) return null;
            if (a.type >= 0x1c && a.type <= 0x1f) return normalizeColor(a);
            if (a.type == 0x01) {
                ArscEditor.Entry e = resolve(byId.get(a.data));
                if (e != null) return parseColorValue(e.value);
            }
            if (a.type == 0x03) return parseColorValue(a.value);
            return null;
        }

        /** Drawable/mipmap entry path for a reference attr, or null. */
        public String resolveDrawablePath(Attr a) {
            if (a == null || a.type != 0x01) return null;
            ArscEditor.Entry e = resolve(byId.get(a.data));
            if (e == null || e.value == null) return null;
            String v = e.value.trim();
            return v.startsWith("res/") ? v : null;
        }

        public String refName(Attr a) {
            if (a == null) return "";
            if (a.type == 0x01) {
                ArscEditor.Entry e = byId.get(a.data);
                if (e != null) return "@" + e.typeName + "/" + e.key;
            }
            return a.value != null ? a.value : "";
        }
    }

    public static int parseResId(String s) {
        if (s == null) return 0;
        try {
            String t = s.trim().toLowerCase(Locale.US);
            if (t.startsWith("0x")) t = t.substring(2);
            return (int) Long.parseLong(t, 16);
        } catch (Exception e) {
            return 0;
        }
    }

    public static int parseRefValue(String v) {
        if (v == null) return 0;
        String t = v.trim();
        if (t.startsWith("@")) t = t.substring(1);
        if (t.startsWith("android:")) t = t.substring(8);
        return parseResId(t);
    }

    public static Integer parseColorValue(String v) {
        if (v == null) return null;
        String t = v.trim();
        if (!t.startsWith("#")) return null;
        try {
            long n = Long.parseLong(t.substring(1), 16);
            int len = t.length() - 1;
            if (len == 3) { // #RGB
                int r = (int) ((n >> 8) & 0xf), g = (int) ((n >> 4) & 0xf),
                        b = (int) (n & 0xf);
                return 0xff000000 | (r * 17 << 16) | (g * 17 << 8) | b * 17;
            }
            if (len == 4) { // #ARGB
                int a = (int) ((n >> 12) & 0xf), r = (int) ((n >> 8) & 0xf),
                        g = (int) ((n >> 4) & 0xf), b = (int) (n & 0xf);
                return (a * 17 << 24) | (r * 17 << 16) | (g * 17 << 8) | b * 17;
            }
            if (len == 6) return (int) (0xff000000L | n);
            if (len == 8) return (int) n;
        } catch (Exception ignored) {}
        return null;
    }

    private static Integer normalizeColor(Attr a) {
        int d = a.data;
        switch (a.type) {
            case 0x1c: return d;
            case 0x1d: return 0xff000000 | (d & 0xffffff);
            case 0x1e: {
                int al = (d >> 12) & 0xf, r = (d >> 8) & 0xf,
                        g = (d >> 4) & 0xf, b = d & 0xf;
                return (al * 17 << 24) | (r * 17 << 16) | (g * 17 << 8) | b * 17;
            }
            case 0x1f: {
                int r = (d >> 8) & 0xf, g = (d >> 4) & 0xf, b = d & 0xf;
                return 0xff000000 | (r * 17 << 16) | (g * 17 << 8) | b * 17;
            }
            default: return null;
        }
    }

    // ================= dex scan: layout refs + compose =================
    public static final class DexScan {
        /** class fqcn -> layout resource ids it inflates/sets. */
        public final Map<String, List<Integer>> layoutRefsByClass =
                new HashMap<String, List<Integer>>();
        public final Set<String> composeClasses = new HashSet<String>();
        public final Set<String> fragmentClasses = new HashSet<String>();
    }

    /**
     * Scan all dex files: for each class, collect int constants matching
     * known layout ids when the class also calls setContentView/inflate;
     * flag Compose usage (androidx.compose references) and Fragment
     * superclasses. Best-effort; never throws.
     */
    public static DexScan scanDex(File apk, Set<Integer> layoutIds) {
        DexScan scan = new DexScan();
        ZipFile zf = null;
        try {
            zf = new ZipFile(apk);
            java.util.Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry ze = en.nextElement();
                String n = ze.getName();
                if (!n.matches("classes[0-9]*\\.dex")) continue;
                byte[] dex = DexParser.readAll(zf.getInputStream(ze));
                scanDexBytes(dex, layoutIds, scan);
            }
        } catch (Exception ignored) {
        } finally {
            if (zf != null) try { zf.close(); } catch (Exception ignored) {}
        }
        return scan;
    }

    static void scanDexBytes(byte[] dex, Set<Integer> layoutIds, DexScan scan) {
        try {
            DexBackedDexFile file = new DexBackedDexFile(null, dex);
            for (ClassDef cd : file.getClasses()) {
                String cls = DexIndex.classNameOf(cd.getType());
                String sup = cd.getSuperclass() != null
                        ? DexIndex.classNameOf(cd.getSuperclass()) : "";
                if (sup.contains("Fragment") || sup.contains("BottomSheet")) {
                    scan.fragmentClasses.add(cls);
                }
                boolean inflates = false;
                boolean compose = sup.contains("ComponentActivity");
                List<Integer> consts = new ArrayList<Integer>();
                for (Method m : cd.getMethods()) {
                    MethodImplementation impl = m.getImplementation();
                    if (impl == null) continue;
                    for (Instruction ins : impl.getInstructions()) {
                        if (ins instanceof Instruction31i) {
                            int v = ((Instruction31i) ins).getNarrowLiteral();
                            if (layoutIds != null && layoutIds.contains(v)
                                    && !consts.contains(v)) {
                                consts.add(v);
                            }
                        } else if (ins instanceof ReferenceInstruction) {
                            Object ref = ((ReferenceInstruction) ins)
                                    .getReference();
                            if (ref instanceof MethodReference) {
                                MethodReference mr = (MethodReference) ref;
                                String name = mr.getName();
                                if ("setContentView".equals(name)
                                        || "inflate".equals(name)) {
                                    inflates = true;
                                }
                                if (mr.getDefiningClass() != null
                                        && mr.getDefiningClass()
                                                .contains("androidx/compose")) {
                                    compose = true;
                                }
                            } else if (ref instanceof TypeReference) {
                                String t = ((TypeReference) ref).getType();
                                if (t != null && t.contains("androidx/compose")) {
                                    compose = true;
                                }
                            } else if (ins instanceof Instruction21c) {
                                // const-class etc: ignore
                            }
                        }
                    }
                }
                if (compose) scan.composeClasses.add(cls);
                if (inflates && !consts.isEmpty()) {
                    List<Integer> cur = scan.layoutRefsByClass.get(cls);
                    if (cur == null) {
                        cur = new ArrayList<Integer>();
                        scan.layoutRefsByClass.put(cls, cur);
                    }
                    for (Integer v : consts) {
                        if (!cur.contains(v)) cur.add(v);
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    // ================= page detection =================
    public static final class Page {
        public String kind = "";       // activity/fragment/dialog/bottomsheet/compose/layout
        public String kindLabel = "";  // Arabic
        public String title = "";
        public String className = "";  // fqcn or ""
        public String layoutEntry = ""; // res/layout*/x.xml or ""
        public String layoutName = "";
        public final List<String> layoutEntries = new ArrayList<String>();
        public boolean launcher;
        public boolean exported;
        public boolean compose;
        public int textCount;
        public int imageCount;
        public int buttonCount;
        public int viewCount;
        public String subtitle() {
            StringBuilder sb = new StringBuilder(kindLabel);
            if (launcher) sb.append(" • رئيسية");
            if (exported) sb.append(" • مُصدّرة");
            if (compose) sb.append(" • Compose");
            if (layoutName.length() > 0) {
                sb.append(" • ").append(layoutName).append(".xml");
            }
            if (viewCount > 0) {
                sb.append(" • ").append(viewCount).append(" عنصرًا، ")
                        .append(textCount).append(" نص، ")
                        .append(imageCount).append(" صورة، ")
                        .append(buttonCount).append(" زر");
            }
            return sb.toString();
        }
    }

    public static final class DetectInput {
        public Node manifest;                       // parsed manifest tree
        public String packageName = "";
        public Resolver resolver;
        public List<String> entryNames = new ArrayList<String>();
        public List<DexIndex.ClassInfo> classes =
                new ArrayList<DexIndex.ClassInfo>();
        public DexScan scan = new DexScan();
        /** layout entry -> decoded tree (may be partial). */
        public Map<String, Node> layoutTrees = new HashMap<String, Node>();
    }

    /** Layout entry names: res/layout[-qual]/name.xml */
    public static boolean isLayoutEntry(String name) {
        return name != null && name.startsWith("res/layout")
                && name.endsWith(".xml") && name.indexOf('/', 4) > 0;
    }

    public static String layoutNameOfEntry(String entry) {
        int slash = entry.lastIndexOf('/');
        String f = slash >= 0 ? entry.substring(slash + 1) : entry;
        return f.endsWith(".xml") ? f.substring(0, f.length() - 4) : f;
    }

    public static List<Page> detectPages(DetectInput in) {
        List<Page> pages = new ArrayList<Page>();
        Resolver res = in.resolver != null ? in.resolver
                : new Resolver(null);
        // layout name -> entries (prefer unqualified res/layout/)
        Map<String, List<String>> layoutsByName =
                new LinkedHashMap<String, List<String>>();
        for (String e : in.entryNames) {
            if (!isLayoutEntry(e)) continue;
            String ln = layoutNameOfEntry(e);
            List<String> list = layoutsByName.get(ln);
            if (list == null) {
                list = new ArrayList<String>();
                layoutsByName.put(ln, list);
            }
            if (e.startsWith("res/layout/")) list.add(0, e);
            else list.add(e);
        }
        // layout resId -> name
        Map<Integer, String> layoutIdToName = new HashMap<Integer, String>();
        for (ArscEditor.Entry e : res.all) {
            if ("layout".equals(e.typeName)) {
                layoutIdToName.put(parseResId(e.resourceId), e.key);
            }
        }
        Set<String> usedLayouts = new HashSet<String>();
        Set<String> pageClasses = new HashSet<String>();

        // ---- activities from manifest ----
        List<Node> activities = new ArrayList<Node>();
        String appLabel = "";
        if (in.manifest != null) {
            for (Node c : in.manifest.children) {
                if ("application".equals(c.name)) {
                    Attr label = c.attr("label");
                    if (label != null) appLabel = res.resolveText(label);
                    for (Node a : c.children) {
                        if ("activity".equals(a.name)
                                || "activity-alias".equals(a.name)) {
                            activities.add(a);
                        }
                    }
                }
            }
        }
        for (Node a : activities) {
            Page p = new Page();
            p.kind = "activity";
            p.kindLabel = "نشاط";
            String name = a.attrValue("name");
            String target = a.attrValue("targetActivity");
            p.className = qualify(in.packageName,
                    target != null && target.length() > 0 ? target : name);
            Attr label = a.attr("label");
            p.title = label != null ? res.resolveText(label) : "";
            if (p.title.length() == 0 || p.title.startsWith("@")) {
                p.title = simpleName(p.className);
            }
            Attr exp = a.attr("exported");
            p.exported = exp != null && "true".equals(exp.value);
            p.launcher = hasLauncherFilter(a);
            if (p.launcher && appLabel.length() > 0
                    && !appLabel.startsWith("@")) {
                // keep activity label; app label shown in report
            }
            p.compose = in.scan.composeClasses.contains(p.className);
            if (p.compose) { p.kind = "compose"; p.kindLabel = "شاشة Compose"; }
            mapLayouts(p, in, layoutsByName, layoutIdToName, usedLayouts);
            fillCounts(p, in);
            pages.add(p);
            pageClasses.add(p.className);
        }

        // ---- fragments / dialogs / bottom sheets from classes ----
        List<DexIndex.ClassInfo> frags = new ArrayList<DexIndex.ClassInfo>();
        for (DexIndex.ClassInfo ci : in.classes) {
            if (!ci.defined || pageClasses.contains(ci.name)) continue;
            String sup = ci.superclass != null ? ci.superclass : "";
            String simple = ci.simpleName();
            boolean isFrag = sup.contains("Fragment")
                    || in.scan.fragmentClasses.contains(ci.name)
                    || simple.endsWith("Fragment");
            boolean isDialog = sup.contains("Dialog")
                    || simple.endsWith("DialogFragment")
                    || simple.endsWith("Dialog");
            boolean isSheet = sup.contains("BottomSheet")
                    || simple.endsWith("BottomSheet");
            if (!isFrag && !isDialog && !isSheet) continue;
            // skip pure library classes unless they inflate a layout
            boolean appClass = in.packageName.length() == 0
                    || ci.name.startsWith(in.packageName);
            boolean inflates = in.scan.layoutRefsByClass.containsKey(ci.name);
            if (!appClass && !inflates) continue;
            frags.add(ci);
        }
        frags.sort((x, y) -> x.name.compareTo(y.name));
        for (DexIndex.ClassInfo ci : frags) {
            if (pages.size() >= 400) break;
            Page p = new Page();
            String sup = ci.superclass != null ? ci.superclass : "";
            String simple = ci.simpleName();
            if (sup.contains("BottomSheet") || simple.endsWith("BottomSheet")) {
                p.kind = "bottomsheet"; p.kindLabel = "لوحة سفلية";
            } else if (sup.contains("Dialog") || simple.endsWith("Dialog")
                    || simple.endsWith("DialogFragment")) {
                p.kind = "dialog"; p.kindLabel = "حوار";
            } else {
                p.kind = "fragment"; p.kindLabel = "جزء (Fragment)";
            }
            p.className = ci.name;
            p.title = simple;
            p.compose = in.scan.composeClasses.contains(ci.name);
            mapLayouts(p, in, layoutsByName, layoutIdToName, usedLayouts);
            fillCounts(p, in);
            pages.add(p);
            pageClasses.add(ci.name);
        }

        // ---- compose-only screens (not activity/fragment) ----
        for (String cls : in.scan.composeClasses) {
            if (pageClasses.contains(cls) || pages.size() >= 400) continue;
            if (in.packageName.length() > 0
                    && !cls.startsWith(in.packageName)) continue;
            Page p = new Page();
            p.kind = "compose";
            p.kindLabel = "شاشة Compose";
            p.className = cls;
            p.title = simpleName(cls);
            p.compose = true;
            pages.add(p);
            pageClasses.add(cls);
        }

        // ---- orphan layouts ----
        List<String> orphanNames = new ArrayList<String>(layoutsByName.keySet());
        java.util.Collections.sort(orphanNames);
        for (String ln : orphanNames) {
            if (usedLayouts.contains(ln) || pages.size() >= 600) continue;
            Page p = new Page();
            p.kind = "layout";
            p.kindLabel = "تخطيط";
            p.title = ln;
            p.layoutName = ln;
            p.layoutEntries.addAll(layoutsByName.get(ln));
            p.layoutEntry = p.layoutEntries.get(0);
            fillCounts(p, in);
            pages.add(p);
        }

        // launcher first, then activities, fragments, compose, layouts
        pages.sort((x, y) -> {
            if (x.launcher != y.launcher) return x.launcher ? -1 : 1;
            int kx = kindRank(x.kind), ky = kindRank(y.kind);
            if (kx != ky) return kx - ky;
            return x.title.compareToIgnoreCase(y.title);
        });
        return pages;
    }

    private static int kindRank(String kind) {
        if ("activity".equals(kind)) return 0;
        if ("compose".equals(kind)) return 1;
        if ("fragment".equals(kind)) return 2;
        if ("dialog".equals(kind)) return 3;
        if ("bottomsheet".equals(kind)) return 4;
        return 5;
    }

    private static boolean hasLauncherFilter(Node activity) {
        for (Node f : activity.children) {
            if (!"intent-filter".equals(f.name)) continue;
            boolean main = false, launcher = false;
            for (Node c : f.children) {
                String v = c.attrValue("name");
                if ("android.intent.action.MAIN".equals(v)) main = true;
                if ("android.intent.category.LAUNCHER".equals(v)) {
                    launcher = true;
                }
            }
            if (main && launcher) return true;
        }
        return false;
    }

    private static void mapLayouts(Page p, DetectInput in,
            Map<String, List<String>> layoutsByName,
            Map<Integer, String> layoutIdToName, Set<String> usedLayouts) {
        List<String> names = new ArrayList<String>();
        List<Integer> refs = in.scan.layoutRefsByClass.get(p.className);
        if (refs != null) {
            for (Integer id : refs) {
                String ln = layoutIdToName.get(id);
                if (ln != null && !names.contains(ln)) names.add(ln);
            }
        }
        if (names.isEmpty() && p.className.length() > 0) {
            // naming conventions: MainActivity -> activity_main / main
            String simple = simpleName(p.className);
            String base = simple;
            for (String suffix : new String[]{"Activity", "Fragment",
                    "Dialog", "BottomSheet", "Screen"}) {
                if (base.endsWith(suffix) && base.length() > suffix.length()) {
                    base = base.substring(0, base.length() - suffix.length());
                    break;
                }
            }
            String snake = toSnake(base);
            String[] candidates = {
                    "activity_" + snake, "fragment_" + snake,
                    "dialog_" + snake, "bottom_sheet_" + snake,
                    snake, "layout_" + snake, "screen_" + snake,
                    "page_" + snake};
            for (String c : candidates) {
                if (layoutsByName.containsKey(c)) { names.add(c); break; }
            }
        }
        for (String ln : names) {
            List<String> entries = layoutsByName.get(ln);
            if (entries == null || entries.isEmpty()) continue;
            if (p.layoutName.length() == 0) {
                p.layoutName = ln;
                p.layoutEntry = entries.get(0);
            }
            for (String e : entries) {
                if (!p.layoutEntries.contains(e)) p.layoutEntries.add(e);
            }
            usedLayouts.add(ln);
        }
    }

    private static void fillCounts(Page p, DetectInput in) {
        Node tree = p.layoutEntry.length() > 0
                ? in.layoutTrees.get(p.layoutEntry) : null;
        if (tree == null) return;
        int[] counts = new int[4]; // views, texts, images, buttons
        countViews(tree, counts);
        p.viewCount = counts[0];
        p.textCount = counts[1];
        p.imageCount = counts[2];
        p.buttonCount = counts[3];
    }

    private static void countViews(Node n, int[] counts) {
        counts[0]++;
        String simple = simpleName(n.name);
        if (simple.contains("TextView") || simple.equals("EditText")
                || n.attr("text") != null) counts[1]++;
        if (simple.contains("ImageView") || n.attr("src") != null) counts[2]++;
        if (simple.contains("Button") || simple.contains("Chip")) counts[3]++;
        for (Node c : n.children) countViews(c, counts);
    }

    public static String qualify(String pkg, String name) {
        if (name == null) return "";
        if (name.startsWith(".")) return pkg + name;
        if (name.indexOf('.') < 0 && pkg.length() > 0) return pkg + "." + name;
        return name;
    }

    public static String simpleName(String fqcn) {
        if (fqcn == null) return "";
        int dot = fqcn.lastIndexOf('.');
        int slash = fqcn.lastIndexOf('/');
        int cut = Math.max(dot, slash);
        return cut >= 0 ? fqcn.substring(cut + 1) : fqcn;
    }

    public static String toSnake(String camel) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char c = camel.charAt(i);
            if (Character.isUpperCase(c) && i > 0) sb.append('_');
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    // ================= preview model =================
    public static final class PNode {
        public String type = "";        // simple view class name
        public String fullType = "";
        public Node node;               // source layout node
        public String text = "";
        public String hint = "";
        public String idName = "";
        public Integer textColor;
        public Integer bgColor;
        public String bgDrawablePath;   // res/... or null
        public String srcDrawablePath;
        public String bgRefName = "";
        public String srcRefName = "";
        public float textSizeSp = 14f;
        public boolean bold;
        public int widthMode = -2;      // -1 match, -2 wrap, else dp
        public int heightMode = -2;
        public float widthDp;
        public float heightDp;
        public float weight;
        public int orientation = 1;     // LinearLayout: 0 horiz, 1 vert
        public int gravity;             // raw android gravity bits
        public int layoutGravity;
        public int visibility;          // 0 visible, 4 invisible, 8 gone
        public float paddingDp;
        public float[] padDp = new float[4];    // l,t,r,b (-1 unset)
        public float[] marginDp = new float[4];
        public boolean placeholder;     // custom/recycler/etc labeled box
        public String placeholderLabel = "";
        public final List<PNode> children = new ArrayList<PNode>();
        PNode() {
            for (int i = 0; i < 4; i++) { padDp[i] = -1; marginDp[i] = 0; }
        }
    }

    private static final Set<String> CONTAINERS = new HashSet<String>(
            java.util.Arrays.asList("LinearLayout", "RelativeLayout",
                    "FrameLayout", "ScrollView", "HorizontalScrollView",
                    "ConstraintLayout", "CoordinatorLayout", "GridLayout",
                    "TableLayout", "TableRow", "ViewGroup", "merge",
                    "DrawerLayout", "AppBarLayout", "CollapsingToolbarLayout",
                    "NestedScrollView", "CardView", "MaterialCardView",
                    "SwipeRefreshLayout", "ViewPager", "ViewPager2",
                    "TabLayout", "BottomNavigationView", "NavigationView"));
    private static final Set<String> PLACEHOLDERS = new HashSet<String>(
            java.util.Arrays.asList("RecyclerView", "ListView", "GridView",
                    "WebView", "MapView", "SurfaceView", "TextureView",
                    "VideoView", "CalendarView", "DatePicker", "TimePicker",
                    "SeekBar", "RatingBar", "Spinner", "ViewStub",
                    "include", "fragment"));

    public static PNode buildPreview(Node node, Resolver res) {
        if (node == null) return null;
        PNode p = new PNode();
        p.fullType = node.name;
        p.type = simpleName(node.name);
        p.node = node;
        Attr text = node.attr("text");
        if (text != null) p.text = res.resolveText(text);
        Attr hint = node.attr("hint");
        if (hint != null) p.hint = res.resolveText(hint);
        Attr id = node.attr("id");
        if (id != null) {
            ArscEditor.Entry e = id.type == 0x01 ? res.byId(id.data) : null;
            p.idName = e != null ? e.key : id.value;
        }
        p.textColor = res.resolveColor(node.attr("textColor"));
        Attr bg = node.attr("background");
        if (bg != null) {
            p.bgColor = res.resolveColor(bg);
            p.bgDrawablePath = res.resolveDrawablePath(bg);
            p.bgRefName = res.refName(bg);
        }
        Attr src = node.attr("src");
        if (src == null) src = node.attr("srcCompat");
        if (src != null) {
            p.srcDrawablePath = res.resolveDrawablePath(src);
            p.srcRefName = res.refName(src);
            if (p.srcDrawablePath == null) {
                Integer c = res.resolveColor(src);
                if (c != null && p.bgColor == null) p.bgColor = c;
            }
        }
        Attr ts = node.attr("textSize");
        if (ts != null) {
            float v = dimensionDp(ts, res);
            if (v > 0) p.textSizeSp = v;
        }
        Attr style = node.attr("textStyle");
        if (style != null && (style.value.contains("bold")
                || "1".equals(style.value) || "3".equals(style.value))) {
            p.bold = true;
        }
        int[] w = dimensionMode(node.attr("layout_width"), res);
        p.widthMode = w[0]; p.widthDp = w[1];
        int[] h = dimensionMode(node.attr("layout_height"), res);
        p.heightMode = h[0]; p.heightDp = h[1];
        Attr weight = node.attr("layout_weight");
        if (weight != null) {
            try { p.weight = Float.parseFloat(weight.value); }
            catch (Exception ignored) {}
        }
        Attr orient = node.attr("orientation");
        if (orient != null) {
            p.orientation = "horizontal".equals(orient.value)
                    || "0".equals(orient.value) ? 0 : 1;
        }
        p.gravity = intAttr(node.attr("gravity"));
        p.layoutGravity = intAttr(node.attr("layout_gravity"));
        Attr vis = node.attr("visibility");
        if (vis != null) {
            if ("gone".equals(vis.value) || "2".equals(vis.value)) {
                p.visibility = 8;
            } else if ("invisible".equals(vis.value)
                    || "1".equals(vis.value)) {
                p.visibility = 4;
            }
        }
        p.paddingDp = Math.max(0, dimensionDp(node.attr("padding"), res));
        p.padDp[0] = dimensionDp(node.attr("paddingLeft"), res);
        if (p.padDp[0] < 0) p.padDp[0] = dimensionDp(node.attr("paddingStart"), res);
        p.padDp[1] = dimensionDp(node.attr("paddingTop"), res);
        p.padDp[2] = dimensionDp(node.attr("paddingRight"), res);
        if (p.padDp[2] < 0) p.padDp[2] = dimensionDp(node.attr("paddingEnd"), res);
        p.padDp[3] = dimensionDp(node.attr("paddingBottom"), res);
        float mAll = dimensionDp(node.attr("layout_margin"), res);
        String[] mNames = {"layout_marginLeft", "layout_marginTop",
                "layout_marginRight", "layout_marginBottom"};
        String[] mAlt = {"layout_marginStart", null,
                "layout_marginEnd", null};
        for (int i = 0; i < 4; i++) {
            float v = dimensionDp(node.attr(mNames[i]), res);
            if (v < 0 && mAlt[i] != null) {
                v = dimensionDp(node.attr(mAlt[i]), res);
            }
            p.marginDp[i] = v >= 0 ? v : Math.max(0, mAll);
        }
        p.placeholder = PLACEHOLDERS.contains(p.type)
                || (!CONTAINERS.contains(p.type) && !isKnownLeaf(p.type)
                        && node.name.contains("."));
        if (p.placeholder) {
            p.placeholderLabel = p.type
                    + (p.idName.length() > 0 ? "  @" + p.idName : "");
        }
        for (Node c : node.children) {
            PNode pc = buildPreview(c, res);
            if (pc != null) p.children.add(pc);
        }
        return p;
    }

    private static boolean isKnownLeaf(String t) {
        return t.contains("TextView") || t.contains("Button")
                || t.equals("EditText") || t.contains("ImageView")
                || t.equals("CheckBox") || t.equals("RadioButton")
                || t.equals("Switch") || t.contains("Switch")
                || t.equals("ProgressBar") || t.equals("Toolbar")
                || t.equals("View") || t.equals("Space")
                || t.contains("Chip") || t.contains("FloatingActionButton")
                || t.equals("ImageButton") || t.equals("ToggleButton")
                || t.contains("TextInputLayout")
                || t.contains("TextInputEditText");
    }

    private static int intAttr(Attr a) {
        if (a == null) return 0;
        try { return Integer.parseInt(a.value.trim()); }
        catch (Exception e) { return a.data; }
    }

    /** Dimension attr -> dp (approx; px/sp/pt converted), -1 if absent. */
    public static float dimensionDp(Attr a, Resolver res) {
        if (a == null) return -1;
        if (a.type == 0x05) {
            float v = complexToFloat(a.data);
            int unit = a.data & 0x0f;
            switch (unit) {
                case 0: return v / 2.625f;      // px -> dp approx xhdpi+
                case 1: case 2: return v;       // dp/sp
                case 3: return v * 160f / 72f;  // pt
                case 4: return v * 160f;        // in
                case 5: return v * 160f / 25.4f; // mm
                default: return v;
            }
        }
        if (a.type == 0x01 && res != null) {
            ArscEditor.Entry e = res.resolve(res.byId(a.data));
            if (e != null && e.value != null) {
                return parseDimensionText(e.value);
            }
        }
        if (a.type == 0x03) return parseDimensionText(a.value);
        if (a.type == 0x10) return a.data;
        return -1;
    }

    public static float parseDimensionText(String v) {
        if (v == null) return -1;
        String t = v.trim().toLowerCase(Locale.US);
        try {
            if (t.endsWith("dp") || t.endsWith("dip") || t.endsWith("sp")) {
                return Float.parseFloat(t.substring(0, t.length() - 2));
            }
            if (t.endsWith("px")) {
                return Float.parseFloat(t.substring(0, t.length() - 2)) / 2.625f;
            }
            return Float.parseFloat(t);
        } catch (Exception e) {
            return -1;
        }
    }

    /** {mode, dp}: mode -1 match_parent, -2 wrap_content, 0 exact dp. */
    private static int[] dimensionMode(Attr a, Resolver res) {
        if (a == null) return new int[]{-2, 0};
        if (a.type == 0x10) {
            if (a.data == -1) return new int[]{-1, 0};
            if (a.data == -2) return new int[]{-2, 0};
            return new int[]{0, a.data};
        }
        float dp = dimensionDp(a, res);
        if (dp >= 0) return new int[]{0, Math.round(dp)};
        String v = a.value != null ? a.value : "";
        if (v.contains("match_parent") || v.contains("fill_parent")) {
            return new int[]{-1, 0};
        }
        return new int[]{-2, 0};
    }

    // ================= layout -> approx XML text =================
    public static String nodeToXml(Node node, Resolver res) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        nodeToXml(node, res, 0, sb, true);
        return sb.toString();
    }

    private static void nodeToXml(Node n, Resolver res, int depth,
                                  StringBuilder sb, boolean root) {
        for (int i = 0; i < depth; i++) sb.append("    ");
        sb.append('<').append(n.name);
        if (root) {
            sb.append("\n    xmlns:android=\"").append(ANDROID_NS).append('"');
            sb.append("\n    xmlns:app=\"http://schemas.android.com/apk/res-auto\"");
        }
        for (Attr a : n.attrs) {
            sb.append("\n");
            for (int i = 0; i < depth + 1; i++) sb.append("    ");
            String prefix = ANDROID_NS.equals(a.ns) ? "android:"
                    : (a.ns != null && a.ns.contains("res-auto") ? "app:" : "");
            sb.append(prefix).append(a.name).append("=\"")
                    .append(escapeXml(xmlAttrValue(a, res))).append('"');
        }
        if (n.children.isEmpty()) {
            sb.append(" />\n");
            return;
        }
        sb.append(">\n");
        for (Node c : n.children) nodeToXml(c, res, depth + 1, sb, false);
        for (int i = 0; i < depth; i++) sb.append("    ");
        sb.append("</").append(n.name).append(">\n");
    }

    private static String xmlAttrValue(Attr a, Resolver res) {
        if (a.type == 0x01 && res != null) {
            ArscEditor.Entry e = res.byId(a.data);
            if (e != null && e.key.length() > 0) {
                return "@" + e.typeName + "/" + e.key;
            }
            return "@" + String.format(Locale.US, "%08x", a.data);
        }
        if (a.type == 0x02) {
            return "?" + String.format(Locale.US, "%08x", a.data);
        }
        if ("layout_width".equals(a.name) || "layout_height".equals(a.name)) {
            if (a.data == -1 && a.type == 0x10) return "match_parent";
            if (a.data == -2 && a.type == 0x10) return "wrap_content";
        }
        if ("visibility".equals(a.name) && a.type == 0x10) {
            return a.data == 1 ? "invisible" : a.data == 2 ? "gone" : "visible";
        }
        if ("orientation".equals(a.name) && a.type == 0x10) {
            return a.data == 0 ? "horizontal" : "vertical";
        }
        return a.value != null ? a.value : "";
    }

    public static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;")
                .replace("'", "\\'");
    }

    /** Collect image/text/color usages from a layout tree for detail UI. */
    public static final class Usage {
        public final List<Attr> textAttrs = new ArrayList<Attr>();
        public final List<Attr> imageAttrs = new ArrayList<Attr>();
        public final List<Attr> colorAttrs = new ArrayList<Attr>();
        public final List<Node> nodes = new ArrayList<Node>();
    }

    public static Usage collectUsage(Node root) {
        Usage u = new Usage();
        collectUsage(root, u);
        return u;
    }

    private static void collectUsage(Node n, Usage u) {
        if (n == null) return;
        u.nodes.add(n);
        for (Attr a : n.attrs) {
            if ("text".equals(a.name) || "hint".equals(a.name)
                    || "title".equals(a.name) || "contentDescription".equals(a.name)) {
                u.textAttrs.add(a);
            } else if ("src".equals(a.name) || "srcCompat".equals(a.name)
                    || "background".equals(a.name) || "icon".equals(a.name)) {
                if (a.type == 0x01) u.imageAttrs.add(a);
                else if (a.type >= 0x1c && a.type <= 0x1f) u.colorAttrs.add(a);
            } else if (a.name.toLowerCase(Locale.US).contains("color")) {
                u.colorAttrs.add(a);
            }
        }
        for (Node c : n.children) collectUsage(c, u);
    }
}
