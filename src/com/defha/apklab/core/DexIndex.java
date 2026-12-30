package com.defha.apklab.core;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Full hand-written DEX index: class_defs + class_data (fields and
 * direct/virtual methods), method_ids, proto_ids, field_ids, type_ids
 * across every classes*.dex in an APK. Pure Java, unit-testable.
 */
public final class DexIndex {
    private DexIndex() {}

    // access flags
    public static final int ACC_PUBLIC = 0x0001;
    public static final int ACC_PRIVATE = 0x0002;
    public static final int ACC_PROTECTED = 0x0004;
    public static final int ACC_STATIC = 0x0008;
    public static final int ACC_FINAL = 0x0010;
    public static final int ACC_SYNCHRONIZED = 0x0020;
    public static final int ACC_VOLATILE = 0x0040;
    public static final int ACC_BRIDGE = 0x0040;
    public static final int ACC_TRANSIENT = 0x0080;
    public static final int ACC_VARARGS = 0x0080;
    public static final int ACC_NATIVE = 0x0100;
    public static final int ACC_INTERFACE = 0x0200;
    public static final int ACC_ABSTRACT = 0x0400;
    public static final int ACC_STRICT = 0x0800;
    public static final int ACC_SYNTHETIC = 0x1000;
    public static final int ACC_ANNOTATION = 0x2000;
    public static final int ACC_ENUM = 0x4000;
    public static final int ACC_CONSTRUCTOR = 0x10000;
    public static final int ACC_DECLARED_SYNCHRONIZED = 0x20000;

    public static final class FieldInfo {
        public String name;
        public String type;       // readable type, e.g. java.lang.String
        public String typeDesc;   // raw descriptor, e.g. Ljava/lang/String;
        public int accessFlags;
        public boolean isStatic;

        public String signature() {
            return type + " " + name;
        }
    }

    public static final class MethodInfo {
        public String name;
        public String returnType;
        public String returnDesc;
        public final List<String> paramTypes = new ArrayList<String>();
        public final List<String> paramDescs = new ArrayList<String>();
        public int accessFlags;
        public boolean direct;    // direct (static/private/constructor) vs virtual
        public boolean hasCode;

        public boolean isConstructor() {
            return "<init>".equals(name);
        }

        public boolean isStaticInit() {
            return "<clinit>".equals(name);
        }

        public String signature() {
            StringBuilder sb = new StringBuilder();
            sb.append(returnType).append(' ').append(name).append('(');
            for (int i = 0; i < paramTypes.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(paramTypes.get(i));
            }
            sb.append(')');
            return sb.toString();
        }
    }

    public static final class ClassInfo {
        public String name;              // com.example.MainActivity
        public String descriptor;        // Lcom/example/MainActivity;
        public String superclass;        // readable or null
        public final List<String> interfaces = new ArrayList<String>();
        public int accessFlags;
        public boolean defined;          // has a class_def in this APK
        public final List<FieldInfo> fields = new ArrayList<FieldInfo>();
        public final List<MethodInfo> methods = new ArrayList<MethodInfo>();

        public String simpleName() {
            return DexIndex.simpleName(name);
        }

        public String packageName() {
            int dot = name == null ? -1 : name.lastIndexOf('.');
            return dot > 0 ? name.substring(0, dot) : "";
        }

        public List<MethodInfo> directMethods() {
            List<MethodInfo> out = new ArrayList<MethodInfo>();
            for (MethodInfo m : methods) if (m.direct) out.add(m);
            return out;
        }

        public List<MethodInfo> virtualMethods() {
            List<MethodInfo> out = new ArrayList<MethodInfo>();
            for (MethodInfo m : methods) if (!m.direct) out.add(m);
            return out;
        }
    }

    public static final class Index {
        /** Defined classes (class_defs), sorted by name. */
        public final List<ClassInfo> defined = new ArrayList<ClassInfo>();
        /** Every referenced class name (type_ids), sorted. */
        public final List<String> referenced = new ArrayList<String>();
        public final Map<String, ClassInfo> byName =
                new LinkedHashMap<String, ClassInfo>();
        public final List<String> strings = new ArrayList<String>();
        public int dexCount;
        public int totalMethods;
        public int totalFields;

        public ClassInfo get(String name) {
            return byName.get(name);
        }
    }

    public static Index parseApk(File apk) throws IOException {
        Index idx = new Index();
        Set<String> stringSet = new LinkedHashSet<String>();
        Set<String> referencedSet = new LinkedHashSet<String>();
        Map<String, ClassInfo> definedMap = new HashMap<String, ClassInfo>();
        ZipFile zf = new ZipFile(apk);
        try {
            List<ZipEntry> dexEntries = new ArrayList<ZipEntry>();
            java.util.Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.getName().matches("classes[0-9]*\\.dex")) dexEntries.add(e);
            }
            Collections.sort(dexEntries, new Comparator<ZipEntry>() {
                public int compare(ZipEntry a, ZipEntry b) {
                    return a.getName().compareTo(b.getName());
                }
            });
            for (ZipEntry e : dexEntries) {
                byte[] data = DexParser.readAll(zf.getInputStream(e));
                parseDex(data, idx, definedMap, referencedSet, stringSet);
                idx.dexCount++;
            }
        } finally {
            zf.close();
        }
        idx.strings.addAll(stringSet);
        idx.referenced.addAll(referencedSet);
        Collections.sort(idx.referenced);
        idx.defined.addAll(definedMap.values());
        Collections.sort(idx.defined, new Comparator<ClassInfo>() {
            public int compare(ClassInfo a, ClassInfo b) {
                return a.name.compareTo(b.name);
            }
        });
        for (ClassInfo c : idx.defined) idx.byName.put(c.name, c);
        // referenced-only classes get a stub so the UI can still explain them
        for (String name : idx.referenced) {
            if (!idx.byName.containsKey(name)) {
                ClassInfo stub = new ClassInfo();
                stub.name = name;
                stub.descriptor = "L" + name.replace('.', '/') + ";";
                stub.defined = false;
                idx.byName.put(name, stub);
            }
        }
        return idx;
    }

    // ---------------- DEX parsing ----------------
    private static int u16(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8);
    }

    private static int u32(byte[] d, int off) {
        return (d[off] & 0xff) | ((d[off + 1] & 0xff) << 8)
                | ((d[off + 2] & 0xff) << 16) | ((d[off + 3] & 0xff) << 24);
    }

    private static final class Cursor {
        int p;
        Cursor(int p) { this.p = p; }
        int uleb(byte[] d) {
            int result = 0;
            int shift = 0;
            while (p < d.length) {
                int b = d[p++] & 0xff;
                result |= (b & 0x7f) << shift;
                if ((b & 0x80) == 0) break;
                shift += 7;
            }
            return result;
        }
    }

    private static void parseDex(byte[] d, Index idx,
                                 Map<String, ClassInfo> definedMap,
                                 Set<String> referenced,
                                 Set<String> strings) throws IOException {
        if (d.length < 0x70 || d[0] != 'd' || d[1] != 'e' || d[2] != 'x') {
            throw new IOException("ملف DEX غير صالح");
        }
        int stringIdsSize = u32(d, 0x38), stringIdsOff = u32(d, 0x3c);
        int typeIdsSize = u32(d, 0x40), typeIdsOff = u32(d, 0x44);
        int protoIdsSize = u32(d, 0x48), protoIdsOff = u32(d, 0x4c);
        int fieldIdsSize = u32(d, 0x50), fieldIdsOff = u32(d, 0x54);
        int methodIdsSize = u32(d, 0x58), methodIdsOff = u32(d, 0x5c);
        int classDefsSize = u32(d, 0x60), classDefsOff = u32(d, 0x64);

        String[] strs = new String[stringIdsSize];
        for (int i = 0; i < stringIdsSize; i++) {
            strs[i] = readMutf8(d, u32(d, stringIdsOff + i * 4));
            if (strs[i].length() > 0) strings.add(strs[i]);
        }
        String[] types = new String[typeIdsSize]; // descriptors
        for (int i = 0; i < typeIdsSize; i++) {
            int descIdx = u32(d, typeIdsOff + i * 4);
            types[i] = descIdx >= 0 && descIdx < strs.length ? strs[descIdx] : "";
            String cls = classNameOf(types[i]);
            if (cls != null) referenced.add(cls);
        }
        // proto_ids: shorty, return type, params type_list
        String[] protoReturn = new String[protoIdsSize];
        List<List<String>> protoParams = new ArrayList<List<String>>(protoIdsSize);
        for (int i = 0; i < protoIdsSize; i++) {
            int off = protoIdsOff + i * 12;
            int retIdx = u32(d, off + 4);
            int paramsOff = u32(d, off + 8);
            protoReturn[i] = retIdx >= 0 && retIdx < types.length ? types[retIdx] : "V";
            protoParams.add(readTypeList(d, paramsOff, types));
        }
        // field_ids: class u16, type u16, name u32
        int[] fieldType = new int[fieldIdsSize];
        String[] fieldName = new String[fieldIdsSize];
        for (int i = 0; i < fieldIdsSize; i++) {
            int off = fieldIdsOff + i * 8;
            fieldType[i] = u16(d, off + 2);
            int nameIdx = u32(d, off + 4);
            fieldName[i] = nameIdx >= 0 && nameIdx < strs.length ? strs[nameIdx] : "?";
        }
        // method_ids: class u16, proto u16, name u32
        int[] methodProto = new int[methodIdsSize];
        String[] methodName = new String[methodIdsSize];
        for (int i = 0; i < methodIdsSize; i++) {
            int off = methodIdsOff + i * 8;
            methodProto[i] = u16(d, off + 2);
            int nameIdx = u32(d, off + 4);
            methodName[i] = nameIdx >= 0 && nameIdx < strs.length ? strs[nameIdx] : "?";
        }
        // class_defs: 8 x u32
        for (int i = 0; i < classDefsSize; i++) {
            int off = classDefsOff + i * 32;
            int classIdx = u32(d, off);
            int access = u32(d, off + 4);
            int superIdx = u32(d, off + 8);
            int interfacesOff = u32(d, off + 12);
            int classDataOff = u32(d, off + 24);
            if (classIdx < 0 || classIdx >= types.length) continue;
            String desc = types[classIdx];
            String name = classNameOf(desc);
            if (name == null) continue;
            ClassInfo ci = definedMap.get(name);
            if (ci == null) {
                ci = new ClassInfo();
                ci.name = name;
                ci.descriptor = desc;
                ci.defined = true;
                definedMap.put(name, ci);
            }
            ci.accessFlags = access;
            if (superIdx >= 0 && superIdx < types.length) {
                ci.superclass = readableType(types[superIdx]);
            }
            for (String iface : readTypeList(d, interfacesOff, types)) {
                String rn = readableType(iface);
                if (!ci.interfaces.contains(rn)) ci.interfaces.add(rn);
            }
            if (classDataOff > 0 && classDataOff < d.length) {
                parseClassData(d, classDataOff, ci, types, fieldType, fieldName,
                        methodProto, methodName, protoReturn, protoParams, idx);
            }
        }
    }

    private static void parseClassData(byte[] d, int off, ClassInfo ci,
                                       String[] types, int[] fieldType,
                                       String[] fieldName, int[] methodProto,
                                       String[] methodName, String[] protoReturn,
                                       List<List<String>> protoParams, Index idx) {
        Cursor c = new Cursor(off);
        int staticFields = c.uleb(d);
        int instanceFields = c.uleb(d);
        int directMethods = c.uleb(d);
        int virtualMethods = c.uleb(d);
        int fieldIdx = 0;
        for (int i = 0; i < staticFields + instanceFields; i++) {
            if (i == staticFields) fieldIdx = 0; // diffs restart per list
            fieldIdx += c.uleb(d);
            int access = c.uleb(d);
            if (fieldIdx < 0 || fieldIdx >= fieldName.length) continue;
            FieldInfo f = new FieldInfo();
            f.name = fieldName[fieldIdx];
            int t = fieldType[fieldIdx];
            f.typeDesc = t >= 0 && t < types.length ? types[t] : "?";
            f.type = readableType(f.typeDesc);
            f.accessFlags = access;
            f.isStatic = i < staticFields;
            ci.fields.add(f);
            idx.totalFields++;
        }
        int methodIdx = 0;
        for (int i = 0; i < directMethods + virtualMethods; i++) {
            if (i == directMethods) methodIdx = 0; // diffs restart per list
            methodIdx += c.uleb(d);
            int access = c.uleb(d);
            int codeOff = c.uleb(d);
            if (methodIdx < 0 || methodIdx >= methodName.length) continue;
            MethodInfo m = new MethodInfo();
            m.name = methodName[methodIdx];
            m.accessFlags = access;
            m.direct = i < directMethods;
            m.hasCode = codeOff > 0;
            int proto = methodProto[methodIdx];
            if (proto >= 0 && proto < protoReturn.length) {
                m.returnDesc = protoReturn[proto];
                for (String p : protoParams.get(proto)) {
                    m.paramDescs.add(p);
                    m.paramTypes.add(readableType(p));
                }
            } else {
                m.returnDesc = "V";
            }
            m.returnType = readableType(m.returnDesc);
            ci.methods.add(m);
            idx.totalMethods++;
        }
    }

    private static List<String> readTypeList(byte[] d, int off, String[] types) {
        List<String> out = new ArrayList<String>();
        if (off <= 0 || off + 4 > d.length) return out;
        int size = u32(d, off);
        for (int i = 0; i < size; i++) {
            int p = off + 4 + i * 2;
            if (p + 2 > d.length) break;
            int t = u16(d, p);
            out.add(t >= 0 && t < types.length ? types[t] : "?");
        }
        return out;
    }

    private static String readMutf8(byte[] d, int off) {
        int p = off;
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
                sb.append((char) (((b & 0x1f) << 6) | (d[p + 1] & 0x3f)));
                p += 2;
            } else if ((b & 0xf0) == 0xe0 && p + 2 < d.length) {
                sb.append((char) (((b & 0x0f) << 12) | ((d[p + 1] & 0x3f) << 6)
                        | (d[p + 2] & 0x3f)));
                p += 3;
            } else {
                sb.append('�');
                p += 1;
            }
        }
        return sb.toString();
    }

    // ---------------- type helpers ----------------
    /** Lcom/example/Foo; -> com.example.Foo ; arrays/primitives -> null. */
    public static String classNameOf(String descriptor) {
        if (descriptor == null) return null;
        if (descriptor.startsWith("L") && descriptor.endsWith(";")
                && descriptor.length() > 2) {
            return descriptor.substring(1, descriptor.length() - 1)
                    .replace('/', '.');
        }
        return null;
    }

    /** Descriptor -> readable Java type: I->int, [Ljava/lang/String;->java.lang.String[] */
    public static String readableType(String descriptor) {
        if (descriptor == null || descriptor.length() == 0) return "?";
        int dims = 0;
        int i = 0;
        while (i < descriptor.length() && descriptor.charAt(i) == '[') {
            dims++;
            i++;
        }
        String base;
        if (i >= descriptor.length()) {
            base = "?";
        } else {
            char c = descriptor.charAt(i);
            switch (c) {
                case 'V': base = "void"; break;
                case 'Z': base = "boolean"; break;
                case 'B': base = "byte"; break;
                case 'C': base = "char"; break;
                case 'S': base = "short"; break;
                case 'I': base = "int"; break;
                case 'J': base = "long"; break;
                case 'F': base = "float"; break;
                case 'D': base = "double"; break;
                case 'L': {
                    String cls = classNameOf(descriptor.substring(i));
                    base = cls != null ? cls : descriptor.substring(i);
                    break;
                }
                default: base = descriptor.substring(i);
            }
        }
        StringBuilder sb = new StringBuilder(base);
        for (int k = 0; k < dims; k++) sb.append("[]");
        return sb.toString();
    }

    public static String simpleName(String className) {
        if (className == null) return "";
        int dot = className.lastIndexOf('.');
        return dot >= 0 ? className.substring(dot + 1) : className;
    }

    /** Short readable type: java.lang.String -> String, int[] stays. */
    public static String shortType(String readable) {
        if (readable == null) return "?";
        String suffix = "";
        String base = readable;
        while (base.endsWith("[]")) {
            suffix += "[]";
            base = base.substring(0, base.length() - 2);
        }
        return simpleName(base) + suffix;
    }
}
