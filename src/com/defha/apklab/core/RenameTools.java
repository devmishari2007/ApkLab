package com.defha.apklab.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.base.reference.BaseFieldReference;
import org.jf.dexlib2.base.reference.BaseMethodReference;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.Annotation;
import org.jf.dexlib2.iface.AnnotationElement;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.DexFile;
import org.jf.dexlib2.iface.ExceptionHandler;
import org.jf.dexlib2.iface.Field;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.MethodParameter;
import org.jf.dexlib2.iface.TryBlock;
import org.jf.dexlib2.iface.debug.DebugItem;
import org.jf.dexlib2.iface.debug.EndLocal;
import org.jf.dexlib2.iface.debug.LocalInfo;
import org.jf.dexlib2.iface.debug.RestartLocal;
import org.jf.dexlib2.iface.debug.StartLocal;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.instruction.formats.Instruction21c;
import org.jf.dexlib2.iface.instruction.formats.Instruction35c;
import org.jf.dexlib2.iface.instruction.formats.Instruction3rc;
import org.jf.dexlib2.iface.reference.CallSiteReference;
import org.jf.dexlib2.iface.reference.FieldReference;
import org.jf.dexlib2.iface.reference.MethodHandleReference;
import org.jf.dexlib2.iface.reference.MethodProtoReference;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.iface.reference.Reference;
import org.jf.dexlib2.iface.reference.StringReference;
import org.jf.dexlib2.iface.reference.TypeReference;
import org.jf.dexlib2.iface.value.AnnotationEncodedValue;
import org.jf.dexlib2.iface.value.ArrayEncodedValue;
import org.jf.dexlib2.iface.value.EncodedValue;
import org.jf.dexlib2.iface.value.EnumEncodedValue;
import org.jf.dexlib2.iface.value.FieldEncodedValue;
import org.jf.dexlib2.iface.value.MethodEncodedValue;
import org.jf.dexlib2.iface.value.MethodHandleEncodedValue;
import org.jf.dexlib2.iface.value.MethodTypeEncodedValue;
import org.jf.dexlib2.iface.value.StringEncodedValue;
import org.jf.dexlib2.iface.value.TypeEncodedValue;
import org.jf.dexlib2.immutable.ImmutableAnnotation;
import org.jf.dexlib2.immutable.ImmutableAnnotationElement;
import org.jf.dexlib2.immutable.debug.ImmutableEndLocal;
import org.jf.dexlib2.immutable.debug.ImmutableRestartLocal;
import org.jf.dexlib2.immutable.debug.ImmutableStartLocal;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction21c;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction35c;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction3rc;
import org.jf.dexlib2.immutable.reference.ImmutableCallSiteReference;
import org.jf.dexlib2.immutable.reference.ImmutableFieldReference;
import org.jf.dexlib2.immutable.reference.ImmutableMethodHandleReference;
import org.jf.dexlib2.immutable.reference.ImmutableMethodProtoReference;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;
import org.jf.dexlib2.immutable.value.ImmutableArrayEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodHandleEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodTypeEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableStringEncodedValue;
import org.jf.dexlib2.rewriter.AnnotationRewriter;
import org.jf.dexlib2.rewriter.DebugItemRewriter;
import org.jf.dexlib2.rewriter.DexRewriter;
import org.jf.dexlib2.rewriter.EncodedValueRewriter;
import org.jf.dexlib2.rewriter.FieldReferenceRewriter;
import org.jf.dexlib2.rewriter.FieldRewriter;
import org.jf.dexlib2.rewriter.InstructionRewriter;
import org.jf.dexlib2.rewriter.MethodReferenceRewriter;
import org.jf.dexlib2.rewriter.MethodRewriter;
import org.jf.dexlib2.rewriter.Rewriter;
import org.jf.dexlib2.rewriter.RewriterModule;
import org.jf.dexlib2.rewriter.Rewriters;
import org.jf.dexlib2.rewriter.TypeRewriter;
import org.jf.dexlib2.writer.io.MemoryDataStore;
import org.jf.dexlib2.writer.pool.DexPool;

/**
 * Class / member / package renaming across a set of dex files, built on
 * dexlib2 2.5.2's {@link DexRewriter}. Plain Java 8, no Android APIs, so it
 * runs both on-device and in JVM tests. Style follows {@link SmaliTools}:
 * in-memory dex bytes in/out, Arabic {@link IOException} messages.
 *
 * <p>What a rename rewrites (all dexes passed in, as one set):
 * class definitions, superclasses, interfaces, field/method defining
 * classes and types, annotation types and values (including type / enum /
 * field / method / method-handle / method-type encoded values), instruction
 * references (type, field, method, method-handle, method-proto and
 * invoke-custom call sites — the last three are NOT handled by dexlib2's
 * stock rewriters and are patched here), try/catch exception types, debug
 * local types, generic {@code dalvik.annotation.Signature} strings and
 * debug local signatures, and the {@code name} element of
 * {@code dalvik.annotation.InnerClass} when an inner class's simple name
 * changes. Renaming a class also renames its inner classes
 * ({@code Outer$Inner} follows {@code Outer}), defined or merely referenced.
 *
 * <p>Known limits:
 * <ul>
 *   <li>Plain string values are never rewritten. A class/member name baked
 *       into a string (reflection via {@code Class.forName},
 *       {@code getMethod("...")}, resource names, ...) keeps the old name;
 *       such strings are reported in {@link Impact#stringWarnings}.</li>
 *   <li>{@code InnerClass} name matching is by simple name only (the
 *       annotation rewriter cannot see the owning class), so an unrelated
 *       inner class with the same simple name in a rewritten dex would get
 *       its {@code name} element changed too. Cosmetic metadata only.</li>
 *   <li>Source-file names ({@code .source}) are left as they are.</li>
 *   <li>Anything outside the given dexes (other dexes of the app, native
 *       code, resources, manifest, ProGuard/R8 mapping files) is not
 *       updated — pass every dex of the app for a consistent rename.</li>
 *   <li>dexlib2 2.5.2 understands dex versions up to 039; newer dexes are
 *       parsed with API 28 opcodes and rewritten as 039 (same as
 *       {@link SmaliTools}). Its {@code DexPool} also cannot write
 *       {@code const-method-handle} / {@code const-method-type} instructions
 *       at all (unrecognized reference types 6/4), so renaming inside a dex
 *       that contains one fails
 *       with an Arabic {@link IOException} instead of producing output;
 *       method handles inside call sites and encoded values are fine.</li>
 * </ul>
 *
 * <p>Dexes that contain nothing to change are returned as the exact same
 * {@code byte[]} reference that was passed in, so callers can skip
 * re-zipping them. Impact counts always come from a pre-scan of the
 * original dexes, never from counting inside {@code rewrite()} (dexlib2's
 * rewritten objects are lazy and {@code rewrite()} runs repeatedly).
 */
public final class RenameTools {
    private RenameTools() {}

    /** How much a rename would touch. Counts are occurrences, see class doc. */
    public static final class Impact {
        /** Class definitions renamed (class/package) or member definitions renamed. */
        public int definedCount;
        /** Type occurrences outside instructions and member references
         *  (superclass/interfaces, field &amp; method-def types, annotation
         *  types, type encoded values, exception types, debug local types,
         *  rewritten signature strings). Array types count once. */
        public int typeRefs;
        /** Method-reference occurrences that change (instructions, method
         *  encoded values, method handles, call sites). Definitions excluded. */
        public int methodRefs;
        /** Field-reference occurrences that change (instructions, enum/field
         *  encoded values, method handles). Definitions excluded. */
        public int fieldRefs;
        /** Instructions whose reference changes. */
        public int instructionRefs;
        /** Distinct string values mentioning the old name (reflection risk,
         *  NOT auto-updated), capped at 50. Signature-annotation strings are
         *  excluded because those are rewritten. */
        public List<String> stringWarnings = new ArrayList<String>();

        /** One-line Arabic summary for display. */
        public String summaryArabic() {
            StringBuilder sb = new StringBuilder();
            sb.append("تعريفات: ").append(definedCount)
              .append("، مراجع أنواع: ").append(typeRefs)
              .append("، مراجع دوال: ").append(methodRefs)
              .append("، مراجع حقول: ").append(fieldRefs)
              .append("، تعليمات: ").append(instructionRefs);
            if (!stringWarnings.isEmpty()) {
                sb.append("، تحذيرات نصوص (انعكاس محتمل لا يُحدَّث تلقائياً): ")
                  .append(stringWarnings.size());
            }
            return sb.toString();
        }
    }

    /** Outcome of a rename: rewritten dexes plus the pre-scan impact. */
    public static final class Result {
        /** Same size and order as the input list; an unchanged dex is the
         *  original {@code byte[]} reference itself. */
        public List<byte[]> dexes;
        public Impact impact;
    }

    private static final int MAX_WARNINGS = 50;
    private static final String SIGNATURE_ANNOTATION = "Ldalvik/annotation/Signature;";
    private static final String INNER_CLASS_ANNOTATION = "Ldalvik/annotation/InnerClass;";

    private static final Set<String> KEYWORDS = new HashSet<String>();
    static {
        String[] words = {
            "abstract", "assert", "boolean", "break", "byte", "case", "catch",
            "char", "class", "const", "continue", "default", "do", "double",
            "else", "enum", "extends", "final", "finally", "float", "for",
            "goto", "if", "implements", "import", "instanceof", "int",
            "interface", "long", "native", "new", "package", "private",
            "protected", "public", "return", "short", "static", "strictfp",
            "super", "switch", "synchronized", "this", "throw", "throws",
            "transient", "try", "void", "volatile", "while", "_",
            "true", "false", "null"
        };
        for (String w : words) KEYWORDS.add(w);
    }

    // ------------------------------------------------------------ name utils

    /**
     * {@code com.example.Main} (or {@code com/example/Main}) to
     * {@code Lcom/example/Main;}. An input that is already a descriptor is
     * returned as-is; inner-class {@code $} is kept. Null/empty input is
     * returned unchanged.
     */
    public static String toDescriptor(String dottedOrDescriptor) {
        if (dottedOrDescriptor == null) return null;
        String d = dottedOrDescriptor.trim();
        if (d.length() == 0) return dottedOrDescriptor;
        if (d.startsWith("[") || (d.startsWith("L") && d.endsWith(";"))) return d;
        if (d.indexOf('/') < 0) d = d.replace('.', '/');
        if (d.startsWith("L") && d.indexOf('/') >= 0) d = d.substring(1);
        if (d.endsWith(";")) d = d.substring(0, d.length() - 1);
        return "L" + d + ";";
    }

    /**
     * {@code Lcom/example/Main;} to {@code com.example.Main}. Array
     * descriptors become {@code com.example.Main[]} style. Anything that is
     * not a class descriptor is returned as-is.
     */
    public static String toDotted(String descriptor) {
        if (descriptor == null) return null;
        String d = descriptor.trim();
        int dims = 0;
        while (d.startsWith("[")) {
            dims++;
            d = d.substring(1);
        }
        if (!d.startsWith("L") || !d.endsWith(";") || d.length() < 3) {
            return descriptor;
        }
        StringBuilder sb = new StringBuilder(
                d.substring(1, d.length() - 1).replace('/', '.'));
        for (int i = 0; i < dims; i++) sb.append("[]");
        return sb.toString();
    }

    /**
     * Validate a dotted class (or package) name. Returns null if OK, else an
     * Arabic error message. Rules: one or more dot-separated segments, each
     * a valid Java identifier ({@code $} allowed, so inner classes like
     * {@code com.example.Outer$Inner} pass), no keywords, no empty segments,
     * sane length.
     */
    public static String validateClassName(String dotted) {
        if (dotted == null || dotted.trim().length() == 0) {
            return "الاسم فارغ — اكتب اسماً مثل com.example.Main";
        }
        String name = dotted.trim();
        if (name.indexOf('/') >= 0 || name.indexOf(';') >= 0
                || name.indexOf('[') >= 0 || name.indexOf(' ') >= 0) {
            return "اكتب الاسم بالنقاط فقط مثل com.example.Main (بدون / أو ;)";
        }
        if (name.length() > 512) return "الاسم طويل جداً (الحد 512 حرفاً)";
        String[] segments = name.split("\\.", -1);
        for (String segment : segments) {
            String error = validateIdentifier(segment, "جزء من الاسم");
            if (error != null) return error;
        }
        return null;
    }

    /**
     * Validate a new method/field name. Returns null if OK, else an Arabic
     * error message. Constructors ({@code <init>}/{@code <clinit>}) cannot be
     * renamed and are rejected, as are keywords and invalid characters.
     */
    public static String validateMemberName(String name, boolean method) {
        String what = method ? "اسم الدالة" : "اسم الحقل";
        if (name == null || name.trim().length() == 0) {
            return what + " فارغ";
        }
        String n = name.trim();
        if ("<init>".equals(n) || "<clinit>".equals(n)) {
            return "لا يمكن إعادة تسمية المنشئ " + n;
        }
        if (n.length() > 255) return what + " طويل جداً (الحد 255 حرفاً)";
        return validateIdentifier(n, what);
    }

    private static String validateIdentifier(String segment, String what) {
        if (segment.length() == 0) {
            return what + " فارغ — تأكد من عدم وجود نقطتين متتاليتين أو نقطة في البداية/النهاية";
        }
        if (segment.length() > 255) return what + " طويل جداً: " + segment;
        char first = segment.charAt(0);
        if (first >= '0' && first <= '9') {
            return what + " لا يمكن أن يبدأ برقم: " + segment;
        }
        if (!Character.isJavaIdentifierStart(first)) {
            return what + " يبدأ بحرف غير صالح: " + segment;
        }
        for (int i = 1; i < segment.length(); i++) {
            if (!Character.isJavaIdentifierPart(segment.charAt(i))) {
                return what + " يحتوي حرفاً غير صالح '" + segment.charAt(i)
                        + "': " + segment;
            }
        }
        if (KEYWORDS.contains(segment)) {
            return what + " كلمة محجوزة في جافا لا يمكن استخدامها: " + segment;
        }
        return null;
    }

    // ------------------------------------------------------------- class API

    /**
     * Count what renaming {@code oldDescriptor} would touch, without
     * changing anything. Inner classes of the old class are included (they
     * move with it), so {@code definedCount} may exceed 1. An undefined class
     * simply reports {@code definedCount == 0} with its reference counts.
     * {@code oldDescriptor} may be a descriptor, dotted or slash form.
     */
    public static Impact classImpact(List<byte[]> dexes, String oldDescriptor)
            throws Exception {
        DexSet set = new DexSet(dexes);
        Plan plan = classPlan(set, toDescriptor(oldDescriptor), null);
        return scan(set, plan, null);
    }

    /**
     * Rename a class (and its inner classes) in every given dex.
     *
     * @throws IOException Arabic message if the old class is not defined in
     *         any dex, the new name is already defined, the names are equal,
     *         or either name is invalid.
     */
    public static Result renameClass(List<byte[]> dexes, String oldDescriptor,
                                     String newDescriptor) throws Exception {
        String oldDesc = toDescriptor(oldDescriptor);
        String newDesc = toDescriptor(newDescriptor);
        String error = validateClassName(toDotted(newDesc));
        if (error != null) throw new IOException("الاسم الجديد غير صالح: " + error);
        error = validateClassName(toDotted(oldDesc));
        if (error != null) throw new IOException("الاسم القديم غير صالح: " + error);
        if (oldDesc.equals(newDesc)) {
            throw new IOException("الاسم الجديد مطابق للقديم: " + toDotted(oldDesc));
        }
        String oldInternal = internalName(oldDesc);
        String newInternal = internalName(newDesc);
        if (newInternal.startsWith(oldInternal + "$")
                || oldInternal.startsWith(newInternal + "$")) {
            throw new IOException("لا يمكن نقل كلاس إلى داخل نفسه أو العكس: "
                    + toDotted(oldDesc) + " ← " + toDotted(newDesc));
        }
        DexSet set = new DexSet(dexes);
        if (!set.defined.containsKey(oldDesc)) {
            throw new IOException("الكلاس غير معرَّف في أي dex من الممرَّرة: "
                    + toDotted(oldDesc));
        }
        Plan plan = classPlan(set, oldDesc, newDesc);
        for (String target : plan.classMap.values()) {
            if (set.defined.containsKey(target)) {
                throw new IOException("الاسم الجديد موجود أصلاً ككلاس معرَّف: "
                        + toDotted(target));
            }
        }
        return execute(set, plan);
    }

    /**
     * Rename every defined class in exactly {@code oldPackageDotted} to
     * {@code newPackageDotted}, keeping simple names (inner classes keep
     * their {@code $Inner} suffix). Subpackages are NOT moved: renaming
     * {@code com.example} leaves {@code com.example.sub.Foo} where it is.
     * References to classes that are not defined in the given dexes are not
     * renamed either, even if they sit in the old package.
     * {@code impact.definedCount} is the number of classes moved.
     *
     * @throws IOException Arabic message if no defined class is in the old
     *         package, a target name is already defined, or a package name
     *         is invalid / unchanged.
     */
    public static Result renamePackage(List<byte[]> dexes, String oldPackageDotted,
                                       String newPackageDotted) throws Exception {
        String error = validateClassName(oldPackageDotted);
        if (error != null) throw new IOException("اسم الحزمة القديمة غير صالح: " + error);
        error = validateClassName(newPackageDotted);
        if (error != null) throw new IOException("اسم الحزمة الجديدة غير صالح: " + error);
        String oldPkg = oldPackageDotted.trim();
        String newPkg = newPackageDotted.trim();
        if (oldPkg.equals(newPkg)) {
            throw new IOException("اسم الحزمة الجديدة مطابق للقديمة: " + oldPkg);
        }
        String oldPrefix = "L" + oldPkg.replace('.', '/') + "/";
        String newPrefix = "L" + newPkg.replace('.', '/') + "/";
        DexSet set = new DexSet(dexes);
        Plan plan = new Plan();
        for (String type : set.defined.keySet()) {
            if (!type.startsWith(oldPrefix)) continue;
            String rest = type.substring(oldPrefix.length(), type.length() - 1);
            if (rest.indexOf('/') >= 0) continue; // subpackage: not moved
            plan.classMap.put(type, newPrefix + rest + ";");
        }
        if (plan.classMap.isEmpty()) {
            throw new IOException("لا يوجد أي كلاس معرَّف في الحزمة: " + oldPkg);
        }
        for (String target : plan.classMap.values()) {
            if (set.defined.containsKey(target)
                    && !plan.classMap.containsKey(target)) {
                throw new IOException("الاسم الهدف موجود أصلاً ككلاس معرَّف: "
                        + toDotted(target));
            }
        }
        plan.warningForms.add(oldPkg + ".");
        plan.warningForms.add(oldPkg.replace('.', '/') + "/");
        plan.warningForms.add(oldPrefix);
        return execute(set, plan);
    }

    // ------------------------------------------------------------ member API

    /**
     * Count what renaming the method/field {@code name} of
     * {@code classDescriptor} would touch. Definitions in subclasses /
     * implementing classes that override it are included in
     * {@code definedCount}; references through a subclass are included too.
     * If the member is not defined in the class, references are counted by
     * name alone (preview for external members).
     */
    public static Impact memberImpact(List<byte[]> dexes, String classDescriptor,
                                      String name, boolean method) throws Exception {
        DexSet set = new DexSet(dexes);
        Plan plan = memberPlan(set, toDescriptor(classDescriptor), name, null, method);
        return scan(set, plan, null);
    }

    /**
     * Rename a method: every overload with {@code oldName} defined in
     * {@code classDescriptor}, the matching overrides in subclasses /
     * implementing classes present in the dexes (same name + prototype, so
     * dispatch keeps working), and every method reference whose defining
     * class is the class or one of those subclasses with a matching
     * prototype. References to an inherited overload that the class itself
     * does not define are left alone.
     *
     * @throws IOException Arabic message if {@code oldName} is
     *         {@code <init>}/{@code <clinit>}, the new name is invalid or
     *         unchanged, no such method is defined in the class, or the new
     *         name would collide with an existing method of the same
     *         prototype in the class or a subclass.
     */
    public static Result renameMethod(List<byte[]> dexes, String classDescriptor,
                                      String oldName, String newName) throws Exception {
        return renameMember(dexes, classDescriptor, oldName, newName, true);
    }

    /** Field counterpart of {@link #renameMethod}: definitions in the class
     *  plus same name+type fields hiding it in subclasses, and matching
     *  field references. Same error conditions. */
    public static Result renameField(List<byte[]> dexes, String classDescriptor,
                                     String oldName, String newName) throws Exception {
        return renameMember(dexes, classDescriptor, oldName, newName, false);
    }

    private static Result renameMember(List<byte[]> dexes, String classDescriptor,
                                       String oldName, String newName,
                                       boolean method) throws Exception {
        String what = method ? "الدالة" : "الحقل";
        if (oldName == null || oldName.length() == 0) {
            throw new IOException("اسم " + what + " القديم فارغ");
        }
        if ("<init>".equals(oldName) || "<clinit>".equals(oldName)) {
            throw new IOException("لا يمكن إعادة تسمية المنشئ " + oldName);
        }
        String error = validateMemberName(newName, method);
        if (error != null) throw new IOException("الاسم الجديد غير صالح: " + error);
        String newTrimmed = newName.trim();
        if (oldName.equals(newTrimmed)) {
            throw new IOException("الاسم الجديد مطابق للقديم: " + oldName);
        }
        String classDesc = toDescriptor(classDescriptor);
        DexSet set = new DexSet(dexes);
        Plan plan = memberPlan(set, classDesc, oldName, newTrimmed, method);
        if (plan.memberProtos.isEmpty()) {
            throw new IOException(what + " غير معرَّفة في الكلاس "
                    + toDotted(classDesc) + ": " + oldName);
        }
        // Collision: an existing member with the new name and a prototype
        // that is being renamed, in the class or any subclass, would clash.
        for (String cls : plan.memberClasses) {
            ClassDef def = set.defined.get(cls);
            if (def == null) continue;
            if (method) {
                for (Method m : def.getMethods()) {
                    if (newTrimmed.equals(m.getName())
                            && plan.memberProtos.contains(protoOf(m))) {
                        throw new IOException("يوجد أصلاً " + what + " بالاسم الجديد "
                                + "ونفس التوقيع في " + toDotted(cls) + ": " + newTrimmed);
                    }
                }
            } else {
                for (Field f : def.getFields()) {
                    if (newTrimmed.equals(f.getName())
                            && plan.memberProtos.contains(f.getType())) {
                        throw new IOException("يوجد أصلاً " + what + " بالاسم الجديد "
                                + "ونفس النوع في " + toDotted(cls) + ": " + newTrimmed);
                    }
                }
            }
        }
        return execute(set, plan);
    }

    /**
     * Distinct string values (const-string and string encoded values,
     * including annotation values and call-site arguments) containing the
     * dotted, slash or descriptor form of {@code dottedName}, capped at 50.
     * Unlike {@link Impact#stringWarnings} this includes
     * Signature-annotation strings; it is a plain finder.
     */
    public static List<String> findNameStrings(List<byte[]> dexes, String dottedName)
            throws Exception {
        List<String> forms = new ArrayList<String>();
        if (dottedName != null && dottedName.trim().length() > 0) {
            String dotted = toDotted(toDescriptor(dottedName));
            forms.add(dotted);
            forms.add(dotted.replace('.', '/'));
            forms.add(toDescriptor(dottedName));
        }
        Set<String> found = new LinkedHashSet<String>();
        if (!forms.isEmpty()) {
            DexSet set = new DexSet(dexes);
            for (DexBackedDexFile dexFile : set.parsed) {
                if (dexFile == null) continue;
                for (ClassDef classDef : dexFile.getClasses()) {
                    collectNameStrings(classDef, forms, found);
                    if (found.size() >= MAX_WARNINGS) break;
                }
                if (found.size() >= MAX_WARNINGS) break;
            }
        }
        return new ArrayList<String>(found);
    }

    // ------------------------------------------------------------------ plan

    /** One rename operation, fully resolved before scanning/rewriting. */
    private static final class Plan {
        /** Exact descriptor -> descriptor for class/package renames.
         *  For impact-only plans the value equals the key. */
        final Map<String, String> classMap = new LinkedHashMap<String, String>();
        /** Descriptor prefix of inner classes, e.g. "Lcom/x/Outer$"
         *  (class rename only; null for package/member renames). */
        String innerPrefixOld;
        String innerPrefixNew;
        /** String forms that trigger a reflection warning. */
        final List<String> warningForms = new ArrayList<String>();

        boolean member;
        boolean memberMethod;
        String memberOld;
        String memberNew;
        /** Prototypes (methods) or types (fields) defined in the target
         *  class under the old name; empty only for impact previews of
         *  members not defined in the given dexes. */
        final Set<String> memberProtos = new HashSet<String>();
        /** Target class + defined subclasses/implementers of it. */
        final Set<String> memberClasses = new HashSet<String>();

        boolean typeRenamed(String type) {
            if (type == null) return false;
            String t = type;
            while (t.startsWith("[")) t = t.substring(1);
            if (classMap.containsKey(t)) return true;
            return innerPrefixOld != null && t.startsWith(innerPrefixOld);
        }

        String rewriteType(String type) {
            String mapped = classMap.get(type);
            if (mapped != null) return mapped;
            if (innerPrefixOld != null && type.startsWith(innerPrefixOld)) {
                return innerPrefixNew + type.substring(innerPrefixOld.length());
            }
            return type;
        }

        boolean memberMatches(String definingClass, String name, String proto) {
            return member && memberOld.equals(name)
                    && memberClasses.contains(definingClass)
                    && (memberProtos.isEmpty() || memberProtos.contains(proto));
        }

        boolean methodRefChanged(MethodReference ref) {
            if (member) {
                return memberMethod
                        && memberMatches(ref.getDefiningClass(), ref.getName(),
                                         protoOf(ref));
            }
            if (typeRenamed(ref.getDefiningClass())
                    || typeRenamed(ref.getReturnType())) return true;
            for (CharSequence param : ref.getParameterTypes()) {
                if (typeRenamed(param.toString())) return true;
            }
            return false;
        }

        boolean fieldRefChanged(FieldReference ref) {
            if (member) {
                return !memberMethod
                        && memberMatches(ref.getDefiningClass(), ref.getName(),
                                         ref.getType());
            }
            return typeRenamed(ref.getDefiningClass())
                    || typeRenamed(ref.getType());
        }

        boolean protoChanged(MethodProtoReference proto) {
            if (typeRenamed(proto.getReturnType())) return true;
            for (CharSequence param : proto.getParameterTypes()) {
                if (typeRenamed(param.toString())) return true;
            }
            return false;
        }
    }

    private static Plan classPlan(DexSet set, String oldDesc, String newDesc) {
        Plan plan = new Plan();
        String target = newDesc != null ? newDesc : oldDesc;
        plan.classMap.put(oldDesc, target);
        String oldInner = "L" + internalName(oldDesc) + "$";
        String newInner = "L" + internalName(target) + "$";
        for (String type : set.defined.keySet()) {
            if (type.startsWith(oldInner)) {
                plan.classMap.put(type, newInner + type.substring(oldInner.length()));
            }
        }
        plan.innerPrefixOld = oldInner;
        plan.innerPrefixNew = newInner;
        String dotted = toDotted(oldDesc);
        plan.warningForms.add(dotted);
        plan.warningForms.add(dotted.replace('.', '/'));
        plan.warningForms.add(oldDesc);
        return plan;
    }

    private static Plan memberPlan(DexSet set, String classDesc, String oldName,
                                   String newName, boolean method) {
        Plan plan = new Plan();
        plan.member = true;
        plan.memberMethod = method;
        plan.memberOld = oldName;
        plan.memberNew = newName;
        plan.memberClasses.add(classDesc);
        plan.memberClasses.addAll(set.subclassesOf(classDesc));
        ClassDef def = set.defined.get(classDesc);
        if (def != null && oldName != null) {
            if (method) {
                for (Method m : def.getMethods()) {
                    if (oldName.equals(m.getName())) plan.memberProtos.add(protoOf(m));
                }
            } else {
                for (Field f : def.getFields()) {
                    if (oldName.equals(f.getName())) plan.memberProtos.add(f.getType());
                }
            }
        }
        return plan;
    }

    private static String internalName(String descriptor) {
        return descriptor.substring(1, descriptor.length() - 1);
    }

    private static String protoOf(MethodReference ref) {
        StringBuilder sb = new StringBuilder("(");
        for (CharSequence param : ref.getParameterTypes()) sb.append(param);
        return sb.append(')').append(ref.getReturnType()).toString();
    }

    private static String protoOf(MethodProtoReference proto) {
        StringBuilder sb = new StringBuilder("(");
        for (CharSequence param : proto.getParameterTypes()) sb.append(param);
        return sb.append(')').append(proto.getReturnType()).toString();
    }

    // --------------------------------------------------------------- dex set

    /** Parsed view of the input dex list (null/empty entries preserved). */
    private static final class DexSet {
        final List<byte[]> input;
        final List<DexBackedDexFile> parsed = new ArrayList<DexBackedDexFile>();
        /** Descriptor -> first definition seen, across all dexes. */
        final Map<String, ClassDef> defined = new LinkedHashMap<String, ClassDef>();

        DexSet(List<byte[]> dexes) throws IOException {
            input = dexes != null ? dexes : new ArrayList<byte[]>();
            for (byte[] dex : input) {
                if (dex == null || dex.length == 0) {
                    parsed.add(null);
                    continue;
                }
                DexBackedDexFile dexFile = loadDex(dex);
                parsed.add(dexFile);
                for (ClassDef classDef : dexFile.getClasses()) {
                    if (!defined.containsKey(classDef.getType())) {
                        defined.put(classDef.getType(), classDef);
                    }
                }
            }
        }

        /** Defined classes whose ancestor chain (superclasses + interfaces,
         *  transitively, within the given dexes) contains {@code target}. */
        Set<String> subclassesOf(String target) {
            Set<String> result = new HashSet<String>();
            for (String type : defined.keySet()) {
                if (!type.equals(target) && ancestorsContain(type, target)) {
                    result.add(type);
                }
            }
            return result;
        }

        private boolean ancestorsContain(String type, String target) {
            Set<String> seen = new HashSet<String>();
            List<String> queue = new ArrayList<String>();
            queue.add(type);
            while (!queue.isEmpty()) {
                String current = queue.remove(queue.size() - 1);
                if (!seen.add(current)) continue;
                ClassDef def = defined.get(current);
                if (def == null) continue;
                if (target.equals(def.getSuperclass())) return true;
                if (def.getSuperclass() != null) queue.add(def.getSuperclass());
                for (String iface : def.getInterfaces()) {
                    if (target.equals(iface)) return true;
                    queue.add(iface);
                }
            }
            return false;
        }
    }

    private static DexBackedDexFile loadDex(byte[] dex) throws IOException {
        int api = SmaliTools.apiLevel(dex);
        if (api == 0) {
            throw new IOException("بيانات dex غير صالحة (ترويسة مفقودة أو تالفة)");
        }
        try {
            return new DexBackedDexFile(Opcodes.forApi(api), dex);
        } catch (RuntimeException e) {
            throw new IOException("تعذّرت قراءة الـ dex: " + e.getMessage(), e);
        }
    }

    private static byte[] writeDex(DexFile dexFile) throws IOException {
        MemoryDataStore store = new MemoryDataStore();
        try {
            DexPool.writeTo(store, dexFile);
        } catch (RuntimeException e) {
            throw new IOException("تعذّرت كتابة الـ dex الجديد: " + e.getMessage(), e);
        }
        return store.getData();
    }

    /** Pre-scan for impact + touched dexes, then rewrite only the touched. */
    private static Result execute(DexSet set, Plan plan) throws IOException {
        boolean[] touched = new boolean[set.input.size()];
        Impact impact = scan(set, plan, touched);
        DexRewriter rewriter = new DexRewriter(new RenameModule(plan));
        List<byte[]> out = new ArrayList<byte[]>(set.input.size());
        for (int i = 0; i < set.input.size(); i++) {
            if (!touched[i] || set.parsed.get(i) == null) {
                out.add(set.input.get(i)); // original reference, untouched
            } else {
                DexFile rewritten =
                        rewriter.getDexFileRewriter().rewrite(set.parsed.get(i));
                out.add(writeDex(rewritten));
            }
        }
        Result result = new Result();
        result.dexes = out;
        result.impact = impact;
        return result;
    }

    // ------------------------------------------------------------------ scan

    /**
     * Walk every dex once, counting what {@code plan} would change and
     * (when {@code touched} is non-null) marking dexes that contain at
     * least one change. String warnings alone never mark a dex touched,
     * because strings are not rewritten.
     */
    private static Impact scan(DexSet set, Plan plan, boolean[] touched) {
        Impact impact = new Impact();
        Set<String> warnings = new LinkedHashSet<String>();
        for (int i = 0; i < set.parsed.size(); i++) {
            DexBackedDexFile dexFile = set.parsed.get(i);
            if (dexFile == null) continue;
            Scanner scanner = new Scanner(plan, impact, warnings);
            for (ClassDef classDef : dexFile.getClasses()) {
                scanner.classDef(classDef);
            }
            if (touched != null) touched[i] = scanner.touched;
        }
        impact.stringWarnings = new ArrayList<String>(warnings);
        return impact;
    }

    private static final class Scanner {
        private final Plan plan;
        private final Impact impact;
        private final Set<String> warnings;
        boolean touched;

        Scanner(Plan plan, Impact impact, Set<String> warnings) {
            this.plan = plan;
            this.impact = impact;
            this.warnings = warnings;
        }

        void classDef(ClassDef classDef) {
            if (plan.classMap.containsKey(classDef.getType())) {
                impact.definedCount++;
                touched = true;
            }
            typeOccurrence(classDef.getSuperclass());
            for (String iface : classDef.getInterfaces()) typeOccurrence(iface);
            annotations(classDef.getAnnotations());
            for (Field field : classDef.getFields()) {
                if (plan.member && !plan.memberMethod
                        && plan.memberMatches(field.getDefiningClass(),
                                              field.getName(), field.getType())) {
                    impact.definedCount++;
                    touched = true;
                }
                typeOccurrence(field.getType());
                encoded(field.getInitialValue(), false);
                annotations(field.getAnnotations());
            }
            for (Method method : classDef.getMethods()) {
                if (plan.member && plan.memberMethod
                        && plan.memberMatches(method.getDefiningClass(),
                                              method.getName(), protoOf(method))) {
                    impact.definedCount++;
                    touched = true;
                }
                typeOccurrence(method.getReturnType());
                for (MethodParameter param : method.getParameters()) {
                    typeOccurrence(param.getType());
                    signatureOccurrence(param.getSignature());
                    annotations(param.getAnnotations());
                }
                annotations(method.getAnnotations());
                MethodImplementation impl = method.getImplementation();
                if (impl == null) continue;
                for (Instruction insn : impl.getInstructions()) instruction(insn);
                for (TryBlock<? extends ExceptionHandler> tryBlock
                        : impl.getTryBlocks()) {
                    for (ExceptionHandler handler : tryBlock.getExceptionHandlers()) {
                        typeOccurrence(handler.getExceptionType());
                    }
                }
                for (DebugItem item : impl.getDebugItems()) {
                    if (item instanceof LocalInfo) {
                        LocalInfo local = (LocalInfo) item;
                        typeOccurrence(local.getType());
                        signatureOccurrence(local.getSignature());
                    }
                }
            }
        }

        private void typeOccurrence(String type) {
            if (plan.typeRenamed(type)) {
                impact.typeRefs++;
                touched = true;
            }
        }

        private void signatureOccurrence(String signature) {
            if (signature != null
                    && !rewriteSignature(signature, plan).equals(signature)) {
                impact.typeRefs++;
                touched = true;
            }
        }

        private void annotations(Set<? extends Annotation> annotations) {
            if (annotations == null) return;
            for (Annotation annotation : annotations) {
                typeOccurrence(annotation.getType());
                boolean signature = SIGNATURE_ANNOTATION.equals(annotation.getType());
                boolean innerClass =
                        INNER_CLASS_ANNOTATION.equals(annotation.getType());
                for (AnnotationElement element : annotation.getElements()) {
                    if (innerClass && "name".equals(element.getName())
                            && element.getValue() instanceof StringEncodedValue
                            && innerClassNameChanges(
                                    ((StringEncodedValue) element.getValue()).getValue(),
                                    plan) != null) {
                        touched = true;
                    }
                    encoded(element.getValue(), signature);
                }
            }
        }

        private void encoded(EncodedValue value, boolean suppressWarning) {
            if (value == null) return;
            if (value instanceof StringEncodedValue) {
                String s = ((StringEncodedValue) value).getValue();
                if (suppressWarning) {
                    signatureOccurrence(s);
                } else {
                    warningCheck(s);
                }
            } else if (value instanceof TypeEncodedValue) {
                typeOccurrence(((TypeEncodedValue) value).getValue());
            } else if (value instanceof EnumEncodedValue) {
                fieldRefOccurrence(((EnumEncodedValue) value).getValue());
            } else if (value instanceof FieldEncodedValue) {
                fieldRefOccurrence(((FieldEncodedValue) value).getValue());
            } else if (value instanceof MethodEncodedValue) {
                methodRefOccurrence(((MethodEncodedValue) value).getValue());
            } else if (value instanceof MethodHandleEncodedValue) {
                handleOccurrence(((MethodHandleEncodedValue) value).getValue());
            } else if (value instanceof MethodTypeEncodedValue) {
                protoOccurrence(((MethodTypeEncodedValue) value).getValue());
            } else if (value instanceof ArrayEncodedValue) {
                for (EncodedValue element
                        : ((ArrayEncodedValue) value).getValue()) {
                    encoded(element, suppressWarning);
                }
            } else if (value instanceof AnnotationEncodedValue) {
                AnnotationEncodedValue ann = (AnnotationEncodedValue) value;
                typeOccurrence(ann.getType());
                boolean signature = SIGNATURE_ANNOTATION.equals(ann.getType());
                for (AnnotationElement element : ann.getElements()) {
                    encoded(element.getValue(), signature);
                }
            }
        }

        private void protoOccurrence(MethodProtoReference proto) {
            typeOccurrence(proto.getReturnType());
            for (CharSequence param : proto.getParameterTypes()) {
                typeOccurrence(param.toString());
            }
        }

        private void methodRefOccurrence(MethodReference ref) {
            if (plan.methodRefChanged(ref)) {
                impact.methodRefs++;
                touched = true;
            }
        }

        private void fieldRefOccurrence(FieldReference ref) {
            if (plan.fieldRefChanged(ref)) {
                impact.fieldRefs++;
                touched = true;
            }
        }

        /** Counts the member reference inside a handle; true if it changes. */
        private boolean handleOccurrence(MethodHandleReference handle) {
            Reference member = handle.getMemberReference();
            if (member instanceof MethodReference) {
                boolean changed = plan.methodRefChanged((MethodReference) member);
                if (changed) {
                    impact.methodRefs++;
                    touched = true;
                }
                return changed;
            }
            if (member instanceof FieldReference) {
                boolean changed = plan.fieldRefChanged((FieldReference) member);
                if (changed) {
                    impact.fieldRefs++;
                    touched = true;
                }
                return changed;
            }
            return false;
        }

        private void instruction(Instruction insn) {
            if (!(insn instanceof ReferenceInstruction)) return;
            Reference ref = ((ReferenceInstruction) insn).getReference();
            if (ref instanceof TypeReference) {
                if (plan.typeRenamed(((TypeReference) ref).getType())) {
                    impact.instructionRefs++;
                    touched = true;
                }
            } else if (ref instanceof MethodReference) {
                if (plan.methodRefChanged((MethodReference) ref)) {
                    impact.methodRefs++;
                    impact.instructionRefs++;
                    touched = true;
                }
            } else if (ref instanceof FieldReference) {
                if (plan.fieldRefChanged((FieldReference) ref)) {
                    impact.fieldRefs++;
                    impact.instructionRefs++;
                    touched = true;
                }
            } else if (ref instanceof StringReference) {
                warningCheck(((StringReference) ref).getString());
            } else if (ref instanceof MethodHandleReference) {
                if (handleOccurrence((MethodHandleReference) ref)) {
                    impact.instructionRefs++;
                }
            } else if (ref instanceof MethodProtoReference) {
                MethodProtoReference proto = (MethodProtoReference) ref;
                if (plan.protoChanged(proto)) {
                    protoOccurrence(proto);
                    impact.instructionRefs++;
                }
            } else if (ref instanceof CallSiteReference) {
                CallSiteReference callSite = (CallSiteReference) ref;
                boolean changed = handleOccurrence(callSite.getMethodHandle());
                if (plan.protoChanged(callSite.getMethodProto())) {
                    protoOccurrence(callSite.getMethodProto());
                    changed = true;
                }
                if (callSiteNameChanges(callSite, plan)) {
                    impact.methodRefs++;
                    changed = true;
                }
                for (EncodedValue arg : callSite.getExtraArguments()) {
                    encoded(arg, false);
                }
                if (changed) {
                    impact.instructionRefs++;
                    touched = true;
                }
            }
        }

        private void warningCheck(String value) {
            if (value == null || warnings.size() >= MAX_WARNINGS
                    || warnings.contains(value)) {
                return;
            }
            if (plan.member) {
                if (containsAsWord(value, plan.memberOld)) warnings.add(value);
            } else {
                for (String form : plan.warningForms) {
                    if (value.contains(form)) {
                        warnings.add(value);
                        return;
                    }
                }
            }
        }
    }

    /** Occurrence of {@code word} not flanked by identifier characters,
     *  so {@code "foo"}, {@code x.foo()} and {@code ->foo} match but
     *  {@code foobar} does not. */
    private static boolean containsAsWord(String value, String word) {
        if (word == null || word.length() == 0) return false;
        int from = 0;
        while (true) {
            int at = value.indexOf(word, from);
            if (at < 0) return false;
            boolean beforeOk = at == 0
                    || !Character.isJavaIdentifierPart(value.charAt(at - 1));
            int after = at + word.length();
            boolean afterOk = after >= value.length()
                    || !Character.isJavaIdentifierPart(value.charAt(after));
            if (beforeOk && afterOk) return true;
            from = at + 1;
        }
    }

    private static boolean callSiteNameChanges(CallSiteReference callSite, Plan plan) {
        return plan.member && plan.memberMethod
                && plan.memberOld.equals(callSite.getMethodName())
                && (plan.memberProtos.isEmpty()
                    || plan.memberProtos.contains(protoOf(callSite.getMethodProto())));
    }

    /**
     * New simple name for an {@code InnerClass} annotation {@code name}
     * element, or null if it stays. Matched by simple name only (see the
     * known-limits note in the class doc).
     */
    private static String innerClassNameChanges(String simpleName, Plan plan) {
        if (simpleName == null || plan.member) return null;
        for (Map.Entry<String, String> entry : plan.classMap.entrySet()) {
            if (simpleName.equals(simpleNameOf(entry.getKey()))) {
                String newSimple = simpleNameOf(entry.getValue());
                if (!simpleName.equals(newSimple)) return newSimple;
            }
        }
        return null;
    }

    /** {@code Lcom/x/Outer$Inner;} to {@code Inner}; {@code Lcom/x/Foo;} to {@code Foo}. */
    private static String simpleNameOf(String descriptor) {
        String internal = internalName(descriptor);
        int slash = internal.lastIndexOf('/');
        String last = slash >= 0 ? internal.substring(slash + 1) : internal;
        int dollar = last.lastIndexOf('$');
        return dollar >= 0 ? last.substring(dollar + 1) : last;
    }

    /**
     * Rewrite class descriptors inside a generic signature string
     * ({@code Ljava/util/List<Lcom/x/Foo;>;}, {@code Lcom/x/Outer<TT;>.Inner;}
     * style). Single pass, longest match wins, and a match only counts when
     * the old internal name is followed by {@code ;}, {@code <}, {@code $}
     * or {@code .} — so {@code Lcom/x/FooBar;} is never touched when renaming
     * {@code com.x.Foo}, while {@code Lcom/x/Foo$Inner;} follows its outer.
     */
    private static String rewriteSignature(String signature, Plan plan) {
        if (plan.classMap.isEmpty()) return signature;
        List<Map.Entry<String, String>> entries =
                new ArrayList<Map.Entry<String, String>>(plan.classMap.entrySet());
        Collections.sort(entries, new Comparator<Map.Entry<String, String>>() {
            @Override public int compare(Map.Entry<String, String> a,
                                         Map.Entry<String, String> b) {
                return b.getKey().length() - a.getKey().length();
            }
        });
        StringBuilder out = new StringBuilder(signature.length());
        int i = 0;
        while (i < signature.length()) {
            char c = signature.charAt(i);
            boolean replaced = false;
            if (c == 'L') {
                for (Map.Entry<String, String> entry : entries) {
                    String oldInternal = internalName(entry.getKey());
                    int end = i + 1 + oldInternal.length();
                    if (end < signature.length()
                            && signature.startsWith(oldInternal, i + 1)) {
                        char follower = signature.charAt(end);
                        if (follower == ';' || follower == '<'
                                || follower == '$' || follower == '.') {
                            out.append('L').append(internalName(entry.getValue()));
                            i = end;
                            replaced = true;
                            break;
                        }
                    }
                }
            }
            if (!replaced) {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    // ------------------------------------------------------- findNameStrings

    private static void collectNameStrings(ClassDef classDef, List<String> forms,
                                           Set<String> found) {
        collectFromAnnotations(classDef.getAnnotations(), forms, found);
        for (Field field : classDef.getFields()) {
            collectFromEncoded(field.getInitialValue(), forms, found);
            collectFromAnnotations(field.getAnnotations(), forms, found);
        }
        for (Method method : classDef.getMethods()) {
            collectFromAnnotations(method.getAnnotations(), forms, found);
            for (MethodParameter param : method.getParameters()) {
                collectFromAnnotations(param.getAnnotations(), forms, found);
            }
            MethodImplementation impl = method.getImplementation();
            if (impl == null) continue;
            for (Instruction insn : impl.getInstructions()) {
                if (!(insn instanceof ReferenceInstruction)) continue;
                Reference ref = ((ReferenceInstruction) insn).getReference();
                if (ref instanceof StringReference) {
                    addIfMatches(((StringReference) ref).getString(), forms, found);
                } else if (ref instanceof CallSiteReference) {
                    for (EncodedValue arg
                            : ((CallSiteReference) ref).getExtraArguments()) {
                        collectFromEncoded(arg, forms, found);
                    }
                }
            }
        }
    }

    private static void collectFromAnnotations(Set<? extends Annotation> annotations,
                                               List<String> forms, Set<String> found) {
        if (annotations == null) return;
        for (Annotation annotation : annotations) {
            for (AnnotationElement element : annotation.getElements()) {
                collectFromEncoded(element.getValue(), forms, found);
            }
        }
    }

    private static void collectFromEncoded(EncodedValue value, List<String> forms,
                                           Set<String> found) {
        if (value == null || found.size() >= MAX_WARNINGS) return;
        if (value instanceof StringEncodedValue) {
            addIfMatches(((StringEncodedValue) value).getValue(), forms, found);
        } else if (value instanceof ArrayEncodedValue) {
            for (EncodedValue element : ((ArrayEncodedValue) value).getValue()) {
                collectFromEncoded(element, forms, found);
            }
        } else if (value instanceof AnnotationEncodedValue) {
            for (AnnotationElement element
                    : ((AnnotationEncodedValue) value).getElements()) {
                collectFromEncoded(element.getValue(), forms, found);
            }
        }
    }

    private static void addIfMatches(String value, List<String> forms,
                                     Set<String> found) {
        if (value == null || found.size() >= MAX_WARNINGS) return;
        for (String form : forms) {
            if (value.contains(form)) {
                found.add(value);
                return;
            }
        }
    }

    // -------------------------------------------------------------- rewriting

    /**
     * DexRewriter module for one plan. The stock dexlib2 rewriters already
     * route class-def types, superclasses, interfaces, member defining
     * classes/types, annotation types, type/field/method references,
     * exception-handler types and debug local types through the type /
     * field-reference / method-reference rewriters, so those are the main
     * hooks. The gaps patched here: member definition names, generic
     * signature strings, debug local signatures, InnerClass names, and
     * method-handle / method-proto / call-site references (stock
     * InstructionRewriter and EncodedValueRewriter return those unchanged).
     */
    private static final class RenameModule extends RewriterModule {
        private final Plan plan;

        RenameModule(Plan plan) {
            this.plan = plan;
        }

        @Override
        public Rewriter<String> getTypeRewriter(Rewriters rewriters) {
            return new TypeRewriter() {
                @Override
                protected String rewriteUnwrappedType(String type) {
                    return plan.rewriteType(type);
                }
            };
        }

        @Override
        public Rewriter<MethodReference> getMethodReferenceRewriter(
                final Rewriters rewriters) {
            final MethodReferenceRewriter delegate =
                    new MethodReferenceRewriter(rewriters);
            return new Rewriter<MethodReference>() {
                @Override public MethodReference rewrite(MethodReference ref) {
                    MethodReference rewritten = delegate.rewrite(ref);
                    if (plan.member && plan.memberMethod
                            && plan.memberMatches(ref.getDefiningClass(),
                                                  ref.getName(), protoOf(ref))) {
                        return new ImmutableMethodReference(
                                rewritten.getDefiningClass(), plan.memberNew,
                                rewritten.getParameterTypes(),
                                rewritten.getReturnType());
                    }
                    return rewritten;
                }
            };
        }

        @Override
        public Rewriter<FieldReference> getFieldReferenceRewriter(
                final Rewriters rewriters) {
            final FieldReferenceRewriter delegate =
                    new FieldReferenceRewriter(rewriters);
            return new Rewriter<FieldReference>() {
                @Override public FieldReference rewrite(FieldReference ref) {
                    FieldReference rewritten = delegate.rewrite(ref);
                    if (plan.member && !plan.memberMethod
                            && plan.memberMatches(ref.getDefiningClass(),
                                                  ref.getName(), ref.getType())) {
                        return new ImmutableFieldReference(
                                rewritten.getDefiningClass(), plan.memberNew,
                                rewritten.getType());
                    }
                    return rewritten;
                }
            };
        }

        @Override
        public Rewriter<Method> getMethodRewriter(final Rewriters rewriters) {
            final MethodRewriter delegate = new MethodRewriter(rewriters);
            return new Rewriter<Method>() {
                @Override public Method rewrite(Method method) {
                    Method rewritten = delegate.rewrite(method);
                    if (plan.member && plan.memberMethod
                            && plan.memberMatches(method.getDefiningClass(),
                                                  method.getName(),
                                                  protoOf(method))) {
                        return new RenamedMethod(rewritten, plan.memberNew);
                    }
                    return rewritten;
                }
            };
        }

        @Override
        public Rewriter<Field> getFieldRewriter(final Rewriters rewriters) {
            final FieldRewriter delegate = new FieldRewriter(rewriters);
            return new Rewriter<Field>() {
                @Override public Field rewrite(Field field) {
                    Field rewritten = delegate.rewrite(field);
                    if (plan.member && !plan.memberMethod
                            && plan.memberMatches(field.getDefiningClass(),
                                                  field.getName(),
                                                  field.getType())) {
                        return new RenamedField(rewritten, plan.memberNew);
                    }
                    return rewritten;
                }
            };
        }

        @Override
        public Rewriter<Annotation> getAnnotationRewriter(
                final Rewriters rewriters) {
            final AnnotationRewriter delegate = new AnnotationRewriter(rewriters);
            return new Rewriter<Annotation>() {
                @Override public Annotation rewrite(Annotation annotation) {
                    Annotation rewritten = delegate.rewrite(annotation);
                    boolean signature =
                            SIGNATURE_ANNOTATION.equals(annotation.getType());
                    boolean innerClass =
                            INNER_CLASS_ANNOTATION.equals(annotation.getType());
                    if (!signature && !innerClass) return rewritten;
                    List<AnnotationElement> elements =
                            new ArrayList<AnnotationElement>();
                    boolean changed = false;
                    for (AnnotationElement element : rewritten.getElements()) {
                        AnnotationElement out = element;
                        if (signature && "value".equals(element.getName())) {
                            EncodedValue fixed =
                                    rewriteSignatureValue(element.getValue());
                            if (fixed != null) {
                                out = new ImmutableAnnotationElement(
                                        element.getName(), fixed);
                                changed = true;
                            }
                        } else if (innerClass && "name".equals(element.getName())
                                && element.getValue() instanceof StringEncodedValue) {
                            String newSimple = innerClassNameChanges(
                                    ((StringEncodedValue) element.getValue())
                                            .getValue(), plan);
                            if (newSimple != null) {
                                out = new ImmutableAnnotationElement(
                                        element.getName(),
                                        new ImmutableStringEncodedValue(newSimple));
                                changed = true;
                            }
                        }
                        elements.add(out);
                    }
                    if (!changed) return rewritten;
                    return new ImmutableAnnotation(rewritten.getVisibility(),
                                                   rewritten.getType(), elements);
                }
            };
        }

        /** Signature "value" is an array of string fragments; returns the
         *  rewritten value, or null if nothing changed / unexpected shape. */
        private EncodedValue rewriteSignatureValue(EncodedValue value) {
            if (value instanceof StringEncodedValue) {
                String s = ((StringEncodedValue) value).getValue();
                String fixed = rewriteSignature(s, plan);
                return fixed.equals(s) ? null
                        : new ImmutableStringEncodedValue(fixed);
            }
            if (value instanceof ArrayEncodedValue) {
                List<EncodedValue> elements = new ArrayList<EncodedValue>();
                boolean changed = false;
                for (EncodedValue element
                        : ((ArrayEncodedValue) value).getValue()) {
                    if (element instanceof StringEncodedValue) {
                        String s = ((StringEncodedValue) element).getValue();
                        String fixed = rewriteSignature(s, plan);
                        if (!fixed.equals(s)) changed = true;
                        elements.add(new ImmutableStringEncodedValue(fixed));
                    } else {
                        elements.add(element);
                    }
                }
                return changed ? new ImmutableArrayEncodedValue(elements) : null;
            }
            return null;
        }

        @Override
        public Rewriter<EncodedValue> getEncodedValueRewriter(
                final Rewriters rewriters) {
            final EncodedValueRewriter delegate =
                    new EncodedValueRewriter(rewriters);
            return new Rewriter<EncodedValue>() {
                @Override public EncodedValue rewrite(EncodedValue value) {
                    // Stock EncodedValueRewriter leaves these two unchanged.
                    if (value instanceof MethodHandleEncodedValue) {
                        return new ImmutableMethodHandleEncodedValue(
                                rewriteHandle(
                                        ((MethodHandleEncodedValue) value).getValue(),
                                        rewriters));
                    }
                    if (value instanceof MethodTypeEncodedValue) {
                        return new ImmutableMethodTypeEncodedValue(
                                rewriteProto(
                                        ((MethodTypeEncodedValue) value).getValue(),
                                        rewriters));
                    }
                    return delegate.rewrite(value);
                }
            };
        }

        @Override
        public Rewriter<Instruction> getInstructionRewriter(
                final Rewriters rewriters) {
            final InstructionRewriter delegate = new InstructionRewriter(rewriters);
            return new Rewriter<Instruction>() {
                @Override public Instruction rewrite(Instruction insn) {
                    if (insn instanceof ReferenceInstruction) {
                        Reference ref =
                                ((ReferenceInstruction) insn).getReference();
                        // Stock InstructionRewriter leaves these unchanged.
                        if (ref instanceof MethodHandleReference) {
                            return rebuild(insn, rewriteHandle(
                                    (MethodHandleReference) ref, rewriters));
                        }
                        if (ref instanceof MethodProtoReference) {
                            return rebuild(insn, rewriteProto(
                                    (MethodProtoReference) ref, rewriters));
                        }
                        if (ref instanceof CallSiteReference) {
                            return rebuild(insn, rewriteCallSite(
                                    (CallSiteReference) ref, rewriters));
                        }
                    }
                    return delegate.rewrite(insn);
                }
            };
        }

        private Instruction rebuild(Instruction insn, Reference newRef) {
            if (insn instanceof Instruction21c) {
                return new ImmutableInstruction21c(insn.getOpcode(),
                        ((Instruction21c) insn).getRegisterA(), newRef);
            }
            if (insn instanceof Instruction35c) {
                Instruction35c i = (Instruction35c) insn;
                return new ImmutableInstruction35c(insn.getOpcode(),
                        i.getRegisterCount(), i.getRegisterC(), i.getRegisterD(),
                        i.getRegisterE(), i.getRegisterF(), i.getRegisterG(),
                        newRef);
            }
            if (insn instanceof Instruction3rc) {
                Instruction3rc i = (Instruction3rc) insn;
                return new ImmutableInstruction3rc(insn.getOpcode(),
                        i.getStartRegister(), i.getRegisterCount(), newRef);
            }
            return insn;
        }

        private ImmutableMethodHandleReference rewriteHandle(
                MethodHandleReference handle, Rewriters rewriters) {
            Reference member = handle.getMemberReference();
            Reference rewritten = member;
            if (member instanceof MethodReference) {
                rewritten = rewriters.getMethodReferenceRewriter()
                        .rewrite((MethodReference) member);
            } else if (member instanceof FieldReference) {
                rewritten = rewriters.getFieldReferenceRewriter()
                        .rewrite((FieldReference) member);
            }
            return new ImmutableMethodHandleReference(
                    handle.getMethodHandleType(), rewritten);
        }

        private ImmutableMethodProtoReference rewriteProto(
                MethodProtoReference proto, Rewriters rewriters) {
            Rewriter<String> types = rewriters.getTypeRewriter();
            List<String> params = new ArrayList<String>();
            for (CharSequence param : proto.getParameterTypes()) {
                params.add(types.rewrite(param.toString()));
            }
            return new ImmutableMethodProtoReference(
                    params, types.rewrite(proto.getReturnType()));
        }

        private ImmutableCallSiteReference rewriteCallSite(
                CallSiteReference callSite, Rewriters rewriters) {
            String name = callSite.getName();
            String methodName = callSite.getMethodName();
            if (callSiteNameChanges(callSite, plan)) {
                if (plan.memberOld.equals(name)) name = plan.memberNew;
                if (plan.memberOld.equals(methodName)) methodName = plan.memberNew;
            }
            List<EncodedValue> args = new ArrayList<EncodedValue>();
            for (EncodedValue arg : callSite.getExtraArguments()) {
                args.add(rewriters.getEncodedValueRewriter().rewrite(arg));
            }
            return new ImmutableCallSiteReference(name,
                    rewriteHandle(callSite.getMethodHandle(), rewriters),
                    methodName,
                    rewriteProto(callSite.getMethodProto(), rewriters),
                    args);
        }

        @Override
        public Rewriter<DebugItem> getDebugItemRewriter(
                final Rewriters rewriters) {
            final DebugItemRewriter delegate = new DebugItemRewriter(rewriters);
            return new Rewriter<DebugItem>() {
                @Override public DebugItem rewrite(DebugItem item) {
                    DebugItem rewritten = delegate.rewrite(item);
                    // Stock DebugItemRewriter rewrites the local type but
                    // passes the generic signature string through untouched.
                    if (!(item instanceof LocalInfo)) return rewritten;
                    String signature = ((LocalInfo) item).getSignature();
                    if (signature == null) return rewritten;
                    String fixed = rewriteSignature(signature, plan);
                    if (fixed.equals(signature)) return rewritten;
                    LocalInfo local = (LocalInfo) rewritten;
                    int address = rewritten.getCodeAddress();
                    if (rewritten instanceof StartLocal) {
                        return new ImmutableStartLocal(address,
                                ((StartLocal) rewritten).getRegister(),
                                local.getName(), local.getType(), fixed);
                    }
                    if (rewritten instanceof EndLocal) {
                        return new ImmutableEndLocal(address,
                                ((EndLocal) rewritten).getRegister(),
                                local.getName(), local.getType(), fixed);
                    }
                    if (rewritten instanceof RestartLocal) {
                        return new ImmutableRestartLocal(address,
                                ((RestartLocal) rewritten).getRegister(),
                                local.getName(), local.getType(), fixed);
                    }
                    return rewritten;
                }
            };
        }
    }

    /** Method definition with a new name; everything else delegates to the
     *  already-rewritten method. Extending BaseMethodReference gives
     *  dexlib2-consistent equals/hashCode/compareTo over the getters. */
    private static final class RenamedMethod extends BaseMethodReference
            implements Method {
        private final Method delegate;
        private final String name;

        RenamedMethod(Method delegate, String name) {
            this.delegate = delegate;
            this.name = name;
        }

        @Override public String getDefiningClass() {
            return delegate.getDefiningClass();
        }
        @Override public String getName() { return name; }
        @Override public List<? extends MethodParameter> getParameters() {
            return delegate.getParameters();
        }
        @Override public List<? extends CharSequence> getParameterTypes() {
            List<String> types = new ArrayList<String>();
            for (MethodParameter param : delegate.getParameters()) {
                types.add(param.getType());
            }
            return types;
        }
        @Override public String getReturnType() { return delegate.getReturnType(); }
        @Override public int getAccessFlags() { return delegate.getAccessFlags(); }
        @Override public Set<? extends Annotation> getAnnotations() {
            return delegate.getAnnotations();
        }
        @Override public Set<org.jf.dexlib2.HiddenApiRestriction>
                getHiddenApiRestrictions() {
            return delegate.getHiddenApiRestrictions();
        }
        @Override public MethodImplementation getImplementation() {
            return delegate.getImplementation();
        }
    }

    /** Field counterpart of {@link RenamedMethod}. */
    private static final class RenamedField extends BaseFieldReference
            implements Field {
        private final Field delegate;
        private final String name;

        RenamedField(Field delegate, String name) {
            this.delegate = delegate;
            this.name = name;
        }

        @Override public String getDefiningClass() {
            return delegate.getDefiningClass();
        }
        @Override public String getName() { return name; }
        @Override public String getType() { return delegate.getType(); }
        @Override public int getAccessFlags() { return delegate.getAccessFlags(); }
        @Override public EncodedValue getInitialValue() {
            return delegate.getInitialValue();
        }
        @Override public Set<? extends Annotation> getAnnotations() {
            return delegate.getAnnotations();
        }
        @Override public Set<org.jf.dexlib2.HiddenApiRestriction>
                getHiddenApiRestrictions() {
            return delegate.getHiddenApiRestrictions();
        }
    }
}
