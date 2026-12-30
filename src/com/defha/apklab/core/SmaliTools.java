package com.defha.apklab.core;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.antlr.runtime.CommonTokenStream;
import org.antlr.runtime.RecognitionException;
import org.antlr.runtime.TokenStream;
import org.antlr.runtime.tree.CommonTree;
import org.antlr.runtime.tree.CommonTreeNodeStream;
import org.antlr.runtime.tree.TreeNodeStream;

import org.jf.baksmali.Adaptors.ClassDefinition;
import org.jf.baksmali.BaksmaliOptions;
import org.jf.baksmali.formatter.BaksmaliWriter;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.Annotation;
import org.jf.dexlib2.iface.AnnotationElement;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.DexFile;
import org.jf.dexlib2.iface.Field;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.MethodParameter;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.OneRegisterInstruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.reference.CallSiteReference;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.iface.reference.Reference;
import org.jf.dexlib2.iface.reference.StringReference;
import org.jf.dexlib2.iface.value.AnnotationEncodedValue;
import org.jf.dexlib2.iface.value.ArrayEncodedValue;
import org.jf.dexlib2.iface.value.EncodedValue;
import org.jf.dexlib2.iface.value.StringEncodedValue;
import org.jf.dexlib2.immutable.ImmutableDexFile;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction21c;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction31c;
import org.jf.dexlib2.immutable.reference.ImmutableStringReference;
import org.jf.dexlib2.immutable.value.ImmutableStringEncodedValue;
import org.jf.dexlib2.rewriter.DexRewriter;
import org.jf.dexlib2.rewriter.EncodedValueRewriter;
import org.jf.dexlib2.rewriter.InstructionRewriter;
import org.jf.dexlib2.rewriter.Rewriter;
import org.jf.dexlib2.rewriter.RewriterModule;
import org.jf.dexlib2.rewriter.Rewriters;
import org.jf.dexlib2.writer.builder.DexBuilder;
import org.jf.dexlib2.writer.io.MemoryDataStore;
import org.jf.dexlib2.writer.pool.DexPool;
import org.jf.smali.smaliFlexLexer;
import org.jf.smali.smaliParser;
import org.jf.smali.smaliTreeWalker;

/**
 * Smali disassembly / assembly and DEX string &amp; cross-reference tools,
 * built on dexlib2 + baksmali + smali 2.5.2 (org.jf.*). Plain Java 8, no
 * Android APIs, so it runs both on-device and in JVM tests.
 *
 * <p>All methods work on in-memory dex bytes; nothing here reads or writes
 * files. Rewritten dexes are fully re-serialized with {@link DexPool}, so
 * the output is a valid standalone dex (header checksum/signature fixed by
 * dexlib2), but byte-for-byte identity with the input is not preserved:
 * unreferenced string-pool entries are dropped and sections are re-laid out.
 *
 * <p>Known limit: dexlib2 2.5.2 understands dex versions up to 039
 * (API 28). Newer dexes (040/041, container dex) are parsed with API 28
 * opcodes on a best-effort basis and rewritten as 039.
 */
public final class SmaliTools {
    private SmaliTools() {}

    /** Result of {@link #replaceDexString(byte[], String, String)}. */
    public static final class StringReplaceResult {
        /** New dex bytes (the original array itself if nothing changed). */
        public byte[] dex;
        /** Number of rewritten references (see countDexString semantics). */
        public int occurrences;
    }

    private static final int MAX_RESULTS = 500;
    private static final int FALLBACK_API = 28;

    // ------------------------------------------------------------------ API

    /**
     * API level matching the dex header version, using dexlib2's own
     * mapping (the highest API that dex version was shipped with):
     * 035&rarr;23, 037&rarr;25, 038&rarr;27, 039&rarr;28.
     * Versions newer than 039 report 28 (dexlib2 2.5.2's ceiling);
     * anything older than 035 reports 23. Returns 0 if the bytes are not
     * a dex file at all (null, too short, or bad magic).
     */
    public static int apiLevel(byte[] dex) {
        int version = dexVersion(dex);
        if (version < 0) return 0;
        if (version <= 35) return 23;
        if (version == 37) return 25;
        if (version == 38) return 27;
        return FALLBACK_API; // 039 and anything newer
    }

    /**
     * Disassemble one class to smali text.
     *
     * @param descriptor class descriptor like {@code Lcom/example/Main;};
     *        {@code com/example/Main} and {@code com.example.Main} are also
     *        accepted and normalized.
     * @throws IOException (Arabic message) if the class is not in this dex
     *         or the dex bytes are invalid.
     */
    public static String disassembleClass(byte[] dex, String descriptor) throws Exception {
        DexBackedDexFile dexFile = loadDex(dex);
        String wanted = normalizeDescriptor(descriptor);
        for (ClassDef classDef : dexFile.getClasses()) {
            if (wanted.equals(classDef.getType())) {
                return disassemble(classDef, apiLevel(dex));
            }
        }
        throw new IOException("الكلاس غير موجود في هذا الـ dex: " + wanted);
    }

    /**
     * Disassemble every class in the dex (sorted by descriptor for stable
     * output), separated by blank lines. If the text would exceed
     * {@code maxChars} it is cut at {@code maxChars} characters and an
     * Arabic truncation note is appended (the note itself is extra, so the
     * result can be slightly longer than {@code maxChars}).
     * {@code maxChars <= 0} means no limit. Classes past the cut are not
     * disassembled at all, so a small limit on a huge dex stays cheap.
     */
    public static String disassembleDex(byte[] dex, int maxChars) throws Exception {
        DexBackedDexFile dexFile = loadDex(dex);
        int api = apiLevel(dex);
        List<ClassDef> classes = new ArrayList<ClassDef>(dexFile.getClasses());
        Collections.sort(classes, new Comparator<ClassDef>() {
            @Override public int compare(ClassDef a, ClassDef b) {
                return a.getType().compareTo(b.getType());
            }
        });
        StringBuilder out = new StringBuilder();
        for (ClassDef classDef : classes) {
            if (out.length() > 0) out.append('\n');
            out.append(disassemble(classDef, api));
            if (maxChars > 0 && out.length() > maxChars) {
                return out.substring(0, maxChars)
                        + "\n# … تم اقتطاع الناتج هنا (تجاوز " + maxChars
                        + " حرف) — بقية الكلاسات غير معروضة\n";
            }
        }
        return out.toString();
    }

    /**
     * Assemble ONE smali class and merge it into {@code dex}: an existing
     * class with the same descriptor is replaced, otherwise the class is
     * added; every other class is carried over intact (re-serialized).
     * Returns the new dex bytes. A null/empty {@code dex} starts a fresh
     * dex (API 28) containing just this class.
     *
     * @throws IOException with an Arabic prefix followed by the original
     *         smali error (including line info when the parser provides
     *         it) on any syntax or semantic error.
     */
    public static byte[] assembleClassIntoDex(byte[] dex, String smaliText) throws Exception {
        if (smaliText == null || smaliText.trim().length() == 0) {
            throw new IOException("خطأ في تجميع smali: النص فارغ");
        }
        boolean fresh = dex == null || dex.length == 0;
        int api = fresh ? FALLBACK_API : apiLevel(dex);
        if (api == 0) api = FALLBACK_API;
        DexBackedDexFile oldDex = fresh ? null : loadDex(dex);

        ClassDef newClass = assemble(smaliText, api);

        List<ClassDef> classes = new ArrayList<ClassDef>();
        if (oldDex != null) {
            for (ClassDef classDef : oldDex.getClasses()) {
                if (!newClass.getType().equals(classDef.getType())) {
                    classes.add(classDef);
                }
            }
        }
        classes.add(newClass);
        return writeDex(new ImmutableDexFile(Opcodes.forApi(api), classes));
    }

    /**
     * Count how many times the exact string {@code find} is <em>used as a
     * string value</em> in this dex. Semantics: one per
     * {@code const-string}/{@code const-string/jumbo} instruction that
     * references it, plus one per string encoded-value (static field
     * initial values and annotation values, including nested arrays /
     * sub-annotations and invoke-custom call-site arguments).
     *
     * <p>It deliberately does <em>not</em> count string-pool entries that
     * only serve as names (class/field/method names, type descriptors,
     * source-file names, debug local names/signatures): those are not
     * string values and {@link #replaceDexString} must not rewrite them.
     * With this definition the count always equals the
     * {@code occurrences} a subsequent replace would report.
     */
    public static int countDexString(byte[] dex, String find) throws Exception {
        if (find == null) throw new IOException("النص المطلوب البحث عنه فارغ (null)");
        return scanStringUses(loadDex(dex), find);
    }

    /**
     * Rewrite every string-value reference to the exact string {@code find}
     * (same semantics as {@link #countDexString}) to {@code replace}, which
     * may be any length — the dex is fully re-serialized, so no same-length
     * restriction. Names/descriptors/debug strings are never touched.
     * If nothing matches (or find equals replace) the original bytes are
     * returned unchanged with the match count in {@code occurrences}.
     */
    public static StringReplaceResult replaceDexString(byte[] dex, String find,
                                                        String replace) throws Exception {
        if (find == null || replace == null) {
            throw new IOException("النص القديم أو الجديد فارغ (null)");
        }
        DexBackedDexFile dexFile = loadDex(dex);
        StringReplaceResult result = new StringReplaceResult();
        result.occurrences = scanStringUses(dexFile, find);
        if (result.occurrences == 0 || find.equals(replace)) {
            result.dex = dex;
            return result;
        }
        // occurrences comes from the pre-scan, not from counting inside
        // the rewriter: dexlib2's rewritten objects are lazy, so rewrite()
        // runs again on every pass DexPool makes over the dex and would
        // overcount.
        DexRewriter rewriter = new DexRewriter(new StringRewriterModule(find, replace));
        DexFile rewrittenDex = rewriter.getDexFileRewriter().rewrite(dexFile);
        result.dex = writeDex(rewrittenDex);
        return result;
    }

    /**
     * Find callers of a method: scans {@code invoke-*} instructions
     * (virtual/static/direct/interface/super, ranged and polymorphic
     * forms; invoke-custom call sites are skipped because they carry no
     * plain method reference) across all given dexes for references whose
     * defining class is {@code classDescriptor} and whose name is
     * {@code methodName} (any signature). Each result looks like
     * {@code Lcom/y/Foo;->bar()V  يستدعي  Lcom/x/Baz;->methodName(...)V}.
     * Identical caller&rarr;target pairs are reported once; capped at 500.
     */
    public static List<String> findCallers(List<byte[]> dexes, String classDescriptor,
                                           String methodName) throws Exception {
        if (classDescriptor == null || methodName == null || methodName.length() == 0) {
            throw new IOException("حدّد الكلاس واسم الدالة للبحث عن المستدعين");
        }
        String wantedClass = normalizeDescriptor(classDescriptor);
        Set<String> results = new LinkedHashSet<String>();
        if (dexes != null) {
            for (byte[] dex : dexes) {
                if (dex == null || dex.length == 0) continue;
                for (ClassDef classDef : loadDex(dex).getClasses()) {
                    for (Method method : classDef.getMethods()) {
                        MethodImplementation impl = method.getImplementation();
                        if (impl == null) continue;
                        for (Instruction insn : impl.getInstructions()) {
                            if (!insn.getOpcode().name.startsWith("invoke-")) continue;
                            if (!(insn instanceof ReferenceInstruction)) continue;
                            Reference ref = ((ReferenceInstruction) insn).getReference();
                            if (!(ref instanceof MethodReference)) continue;
                            MethodReference target = (MethodReference) ref;
                            if (wantedClass.equals(target.getDefiningClass())
                                    && methodName.equals(target.getName())) {
                                results.add(methodDescriptor(classDef.getType(), method)
                                        + "  يستدعي  " + methodDescriptor(target));
                                if (results.size() >= MAX_RESULTS) {
                                    return new ArrayList<String>(results);
                                }
                            }
                        }
                    }
                }
            }
        }
        return new ArrayList<String>(results);
    }

    /**
     * Find methods containing a {@code const-string} /
     * {@code const-string/jumbo} whose value <em>contains</em>
     * {@code text} (substring, case-sensitive). Each result looks like
     * {@code Lcom/y/Foo;->bar()V  :  "the matched string"} (newlines in the
     * string are escaped). Identical method+string pairs are reported
     * once; capped at 500. Empty {@code text} returns an empty list.
     */
    public static List<String> findStringUses(List<byte[]> dexes, String text) throws Exception {
        Set<String> results = new LinkedHashSet<String>();
        if (text == null || text.length() == 0 || dexes == null) {
            return new ArrayList<String>(results);
        }
        for (byte[] dex : dexes) {
            if (dex == null || dex.length == 0) continue;
            for (ClassDef classDef : loadDex(dex).getClasses()) {
                for (Method method : classDef.getMethods()) {
                    MethodImplementation impl = method.getImplementation();
                    if (impl == null) continue;
                    for (Instruction insn : impl.getInstructions()) {
                        String value = constStringValue(insn);
                        if (value != null && value.contains(text)) {
                            results.add(methodDescriptor(classDef.getType(), method)
                                    + "  :  \"" + escapeForDisplay(value) + "\"");
                            if (results.size() >= MAX_RESULTS) {
                                return new ArrayList<String>(results);
                            }
                        }
                    }
                }
            }
        }
        return new ArrayList<String>(results);
    }

    // ------------------------------------------------------------- internal

    /** Dex version number (35, 37, 38, 39, ...) or -1 if not a dex. */
    private static int dexVersion(byte[] dex) {
        if (dex == null || dex.length < 8) return -1;
        if (dex[0] != 'd' || dex[1] != 'e' || dex[2] != 'x' || dex[3] != '\n') return -1;
        if (!isDigit(dex[4]) || !isDigit(dex[5]) || !isDigit(dex[6]) || dex[7] != 0) return -1;
        return (dex[4] - '0') * 100 + (dex[5] - '0') * 10 + (dex[6] - '0');
    }

    /** Sink for streaming disassembly; return false to cancel. */
    public interface ClassSink {
        boolean onClass(String descriptor, String smaliText) throws Exception;
    }

    /** Disassemble every class, streaming to sink; returns count done. */
    public static int disassembleEach(byte[] dex, ClassSink sink)
            throws Exception {
        DexBackedDexFile dexFile = loadDex(dex);
        int api = apiLevel(dex);
        List<ClassDef> classes = new ArrayList<ClassDef>(dexFile.getClasses());
        Collections.sort(classes, new Comparator<ClassDef>() {
            @Override public int compare(ClassDef a, ClassDef b) {
                return a.getType().compareTo(b.getType());
            }
        });
        int done = 0;
        for (ClassDef classDef : classes) {
            done++;
            if (!sink.onClass(classDef.getType(),
                    disassemble(classDef, api))) {
                break;
            }
        }
        return done;
    }

    public static int classCount(byte[] dex) throws Exception {
        return loadDex(dex).getClasses().size();
    }

    /** Assemble many smali classes into one fresh dex. */
    public static byte[] assembleMany(List<String> smaliTexts, int api)
            throws Exception {
        if (api == 0) api = FALLBACK_API;
        List<ClassDef> classes = new ArrayList<ClassDef>();
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (String text : smaliTexts) {
            if (text == null || text.trim().length() == 0) continue;
            ClassDef cd = assemble(text, api);
            if (seen.add(cd.getType())) classes.add(cd);
        }
        if (classes.isEmpty()) {
            throw new IOException("لا كلاسات smali صالحة للتجميع");
        }
        return writeDex(new ImmutableDexFile(Opcodes.forApi(api), classes));
    }

    private static boolean isDigit(byte b) {
        return b >= '0' && b <= '9';
    }

    private static DexBackedDexFile loadDex(byte[] dex) throws IOException {
        int api = apiLevel(dex);
        if (api == 0) {
            throw new IOException("بيانات dex غير صالحة (ترويسة مفقودة أو تالفة)");
        }
        try {
            return new DexBackedDexFile(Opcodes.forApi(api), dex);
        } catch (RuntimeException e) {
            throw new IOException("تعذّرت قراءة الـ dex: " + e.getMessage(), e);
        }
    }

    /** Accept Lcom/example/Main; , com/example/Main or com.example.Main. */
    private static String normalizeDescriptor(String descriptor) throws IOException {
        if (descriptor == null) throw new IOException("وصف الكلاس فارغ (null)");
        String d = descriptor.trim();
        if (d.length() == 0) throw new IOException("وصف الكلاس فارغ");
        if (d.startsWith("L") && d.endsWith(";")) return d;
        if (d.indexOf('/') < 0 && d.indexOf('.') >= 0) d = d.replace('.', '/');
        if (d.startsWith("L") && d.indexOf('/') >= 0) d = d.substring(1);
        if (d.endsWith(";")) d = d.substring(0, d.length() - 1);
        return "L" + d + ";";
    }

    private static String disassemble(ClassDef classDef, int api) throws IOException {
        BaksmaliOptions options = new BaksmaliOptions();
        options.apiLevel = api;
        options.parameterRegisters = true;
        options.localsDirective = false;
        options.sequentialLabels = false;
        options.debugInfo = true;
        options.codeOffsets = false;
        options.accessorComments = false;
        StringWriter writer = new StringWriter();
        BaksmaliWriter baksmaliWriter = new BaksmaliWriter(writer);
        new ClassDefinition(options, classDef).writeTo(baksmaliWriter);
        baksmaliWriter.flush();
        String text = writer.toString();
        if (!text.endsWith("\n")) text += "\n";
        return text;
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

    // ------------------------------------------------------------ assembling

    /** Parser that collects errors instead of printing them to stderr. */
    private static final class CollectingParser extends smaliParser {
        final List<String> errors = new ArrayList<String>();
        CollectingParser(TokenStream input) { super(input); }
        @Override public void displayRecognitionError(String[] tokenNames,
                                                      RecognitionException e) {
            errors.add(getErrorHeader(e) + " " + getErrorMessage(e, tokenNames));
        }
    }

    /** Tree walker that collects errors instead of printing them. */
    private static final class CollectingTreeWalker extends smaliTreeWalker {
        final List<String> errors = new ArrayList<String>();
        CollectingTreeWalker(TreeNodeStream input) { super(input); }
        @Override public void displayRecognitionError(String[] tokenNames,
                                                      RecognitionException e) {
            errors.add(getErrorHeader(e) + " " + getErrorMessage(e, tokenNames));
        }
    }

    private static ClassDef assemble(String smaliText, int api) throws IOException {
        DexBuilder dexBuilder = new DexBuilder(Opcodes.forApi(api));
        smaliFlexLexer lexer = new smaliFlexLexer(new StringReader(smaliText), api);
        lexer.setSuppressErrors(true);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        CollectingParser parser = new CollectingParser(tokens);
        parser.setVerboseErrors(true);

        smaliParser.smali_file_return parsed;
        try {
            parsed = parser.smali_file();
        } catch (RecognitionException e) {
            throw assembleError(parser.errors, lexer, e, parser);
        } catch (RuntimeException e) {
            throw assembleError(parser.errors, lexer, e, null);
        }
        if (!parser.errors.isEmpty() || lexer.getNumberOfSyntaxErrors() > 0) {
            throw assembleError(parser.errors, lexer, null, null);
        }
        CommonTree tree = (CommonTree) parsed.getTree();
        if (tree == null) {
            throw new IOException("خطأ في تجميع smali: لم يُنتج التحليل أي كلاس");
        }

        CommonTreeNodeStream treeStream = new CommonTreeNodeStream(tree);
        treeStream.setTokenStream(tokens);
        CollectingTreeWalker walker = new CollectingTreeWalker(treeStream);
        walker.setDexBuilder(dexBuilder);
        walker.setVerboseErrors(true);
        ClassDef classDef;
        try {
            classDef = walker.smali_file();
        } catch (RecognitionException e) {
            throw assembleError(walker.errors, lexer, e, walker);
        } catch (RuntimeException e) {
            throw assembleError(walker.errors, lexer, e, null);
        }
        if (!walker.errors.isEmpty() || lexer.getNumberOfSyntaxErrors() > 0) {
            throw assembleError(walker.errors, lexer, null, null);
        }
        if (classDef == null) {
            throw new IOException("خطأ في تجميع smali: لم يُنتج التجميع أي كلاس");
        }
        return classDef;
    }

    private static IOException assembleError(List<String> collected,
                                             smaliFlexLexer lexer,
                                             Exception cause,
                                             Object recognizer) {
        StringBuilder msg = new StringBuilder("خطأ في تجميع smali: ");
        boolean wrote = false;
        for (String error : collected) {
            if (wrote) msg.append(" | ");
            msg.append(error);
            wrote = true;
        }
        if (cause != null) {
            if (wrote) msg.append(" | ");
            if (cause instanceof RecognitionException && recognizer != null) {
                RecognitionException re = (RecognitionException) cause;
                if (recognizer instanceof smaliParser) {
                    smaliParser p = (smaliParser) recognizer;
                    msg.append(p.getErrorHeader(re)).append(' ')
                       .append(p.getErrorMessage(re, smaliParser.tokenNames));
                } else {
                    smaliTreeWalker w = (smaliTreeWalker) recognizer;
                    msg.append(w.getErrorHeader(re)).append(' ')
                       .append(w.getErrorMessage(re, smaliTreeWalker.tokenNames));
                }
            } else {
                msg.append(cause.toString());
            }
            wrote = true;
        }
        if (!wrote) {
            msg.append("أخطاء صياغة في النص");
        }
        if (lexer != null && lexer.getNumberOfSyntaxErrors() > 0) {
            msg.append(" (أخطاء معجمية: ").append(lexer.getNumberOfSyntaxErrors()).append(')');
        }
        return new IOException(msg.toString(), cause);
    }

    // ------------------------------------------------------- string scanning

    /** String value of a const-string instruction, else null. */
    private static String constStringValue(Instruction insn) {
        String name = insn.getOpcode().name;
        if (!"const-string".equals(name) && !"const-string/jumbo".equals(name)) return null;
        if (!(insn instanceof ReferenceInstruction)) return null;
        Reference ref = ((ReferenceInstruction) insn).getReference();
        return ref instanceof StringReference ? ((StringReference) ref).getString() : null;
    }

    private static int scanStringUses(DexFile dexFile, String find) {
        int count = 0;
        for (ClassDef classDef : dexFile.getClasses()) {
            count += countInAnnotations(classDef.getAnnotations(), find);
            for (Field field : classDef.getFields()) {
                count += countInEncodedValue(field.getInitialValue(), find);
                count += countInAnnotations(field.getAnnotations(), find);
            }
            for (Method method : classDef.getMethods()) {
                count += countInAnnotations(method.getAnnotations(), find);
                for (MethodParameter param : method.getParameters()) {
                    count += countInAnnotations(param.getAnnotations(), find);
                }
                MethodImplementation impl = method.getImplementation();
                if (impl == null) continue;
                for (Instruction insn : impl.getInstructions()) {
                    if (find.equals(constStringValue(insn))) count++;
                    if (insn instanceof ReferenceInstruction) {
                        Reference ref = ((ReferenceInstruction) insn).getReference();
                        if (ref instanceof CallSiteReference) {
                            for (EncodedValue arg
                                    : ((CallSiteReference) ref).getExtraArguments()) {
                                count += countInEncodedValue(arg, find);
                            }
                        }
                    }
                }
            }
        }
        return count;
    }

    private static int countInAnnotations(Set<? extends Annotation> annotations, String find) {
        int count = 0;
        if (annotations != null) {
            for (Annotation annotation : annotations) {
                for (AnnotationElement element : annotation.getElements()) {
                    count += countInEncodedValue(element.getValue(), find);
                }
            }
        }
        return count;
    }

    private static int countInEncodedValue(EncodedValue value, String find) {
        if (value == null) return 0;
        if (value instanceof StringEncodedValue) {
            return find.equals(((StringEncodedValue) value).getValue()) ? 1 : 0;
        }
        int count = 0;
        if (value instanceof ArrayEncodedValue) {
            for (EncodedValue element : ((ArrayEncodedValue) value).getValue()) {
                count += countInEncodedValue(element, find);
            }
        } else if (value instanceof AnnotationEncodedValue) {
            for (AnnotationElement element
                    : ((AnnotationEncodedValue) value).getElements()) {
                count += countInEncodedValue(element.getValue(), find);
            }
        }
        return count;
    }

    /**
     * dexlib2 2.5.2's RewriterModule has no getStringRewriter hook, so
     * string values are rewritten by wrapping the instruction and
     * encoded-value rewriters: const-string references and string encoded
     * values (field initials, annotation values, call-site arguments —
     * the default EncodedValueRewriter recurses back through this wrapper
     * for nested arrays/annotations) are swapped, everything else is
     * delegated to the stock rewriters untouched.
     */
    private static final class StringRewriterModule extends RewriterModule {
        private final String find;
        private final String replace;

        StringRewriterModule(String find, String replace) {
            this.find = find;
            this.replace = replace;
        }

        @Override
        public Rewriter<Instruction> getInstructionRewriter(final Rewriters rewriters) {
            final InstructionRewriter delegate = new InstructionRewriter(rewriters);
            return new Rewriter<Instruction>() {
                @Override public Instruction rewrite(Instruction insn) {
                    if (find.equals(constStringValue(insn))
                            && insn instanceof OneRegisterInstruction) {
                        int register = ((OneRegisterInstruction) insn).getRegisterA();
                        ImmutableStringReference ref = new ImmutableStringReference(replace);
                        if ("const-string/jumbo".equals(insn.getOpcode().name)) {
                            return new ImmutableInstruction31c(insn.getOpcode(), register, ref);
                        }
                        return new ImmutableInstruction21c(insn.getOpcode(), register, ref);
                    }
                    return delegate.rewrite(insn);
                }
            };
        }

        @Override
        public Rewriter<EncodedValue> getEncodedValueRewriter(final Rewriters rewriters) {
            final EncodedValueRewriter delegate = new EncodedValueRewriter(rewriters);
            return new Rewriter<EncodedValue>() {
                @Override public EncodedValue rewrite(EncodedValue value) {
                    if (value instanceof StringEncodedValue
                            && find.equals(((StringEncodedValue) value).getValue())) {
                        return new ImmutableStringEncodedValue(replace);
                    }
                    return delegate.rewrite(value);
                }
            };
        }
    }

    // ------------------------------------------------------------- formatting

    private static String methodDescriptor(String definingClass, Method method) {
        StringBuilder sb = new StringBuilder();
        sb.append(definingClass).append("->").append(method.getName()).append('(');
        for (MethodParameter param : method.getParameters()) sb.append(param.getType());
        return sb.append(')').append(method.getReturnType()).toString();
    }

    private static String methodDescriptor(MethodReference ref) {
        StringBuilder sb = new StringBuilder();
        sb.append(ref.getDefiningClass()).append("->").append(ref.getName()).append('(');
        for (CharSequence param : ref.getParameterTypes()) sb.append(param);
        return sb.append(')').append(ref.getReturnType()).toString();
    }

    private static String escapeForDisplay(String value) {
        return value.replace("\\", "\\\\")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t")
                    .replace("\"", "\\\"");
    }
}
