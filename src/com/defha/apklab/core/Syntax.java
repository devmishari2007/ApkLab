package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure-Java syntax tokenizer for the in-app code editor.
 *
 * <p>Produces highlight spans only; it never modifies the text. Spans are
 * sorted by start, non-overlapping and always within the text bounds.
 * Plain (unhighlighted) regions simply have no span, so a renderer can
 * paint the whole text in its default color and then overlay these spans.
 *
 * <p>Languages: {@code smali}, {@code xml}, {@code json}, {@code java},
 * {@code properties}, {@code text}. Unknown languages and {@code text}
 * yield no spans. Texts longer than {@link #MAX_LENGTH} chars yield no
 * spans either, so highlighting a huge file can never stall the UI.
 */
public final class Syntax {
    public static final int PLAIN = 0;
    public static final int KEYWORD = 1;
    public static final int STRING = 2;
    public static final int NUMBER = 3;
    public static final int COMMENT = 4;
    public static final int TYPE = 5;
    public static final int ANNOTATION = 6;
    /** Smali directives (.class/.method/...), XML declarations, etc. */
    public static final int DIRECTIVE = 7;
    public static final int TAG = 8;
    public static final int ATTR = 9;

    /** Above this length tokenize() returns an empty list. */
    public static final int MAX_LENGTH = 300000;

    public static final class Span {
        public int start;
        public int end; // exclusive
        public int kind;

        public Span() {
        }

        public Span(int start, int end, int kind) {
            this.start = start;
            this.end = end;
            this.kind = kind;
        }

        @Override
        public String toString() {
            return "Span[" + start + "," + end + ",kind=" + kind + "]";
        }
    }

    private Syntax() {
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /**
     * Tokenize {@code text} as {@code lang}. Returns an empty list for
     * null/empty/oversized text and for {@code text}/unknown languages.
     */
    public static List<Span> tokenize(String text, String lang) {
        List<Span> out = new ArrayList<Span>();
        if (text == null || text.length() == 0
                || text.length() > MAX_LENGTH) {
            return out;
        }
        String l = lang == null ? "text" : lang.trim().toLowerCase(Locale.US);
        if ("smali".equals(l)) {
            tokenizeSmali(text, out);
        } else if ("xml".equals(l)) {
            tokenizeXml(text, out);
        } else if ("json".equals(l)) {
            tokenizeJson(text, out);
        } else if ("java".equals(l)) {
            tokenizeJava(text, out);
        } else if ("properties".equals(l)) {
            tokenizeProperties(text, out);
        }
        // "text" and anything unknown: no highlighting.
        return out;
    }

    /**
     * Guess the language for an entry name, falling back to sniffing the
     * sample content when the extension is missing or uninformative.
     * Always returns one of the supported language names.
     */
    public static String detect(String entryName, String sample) {
        String name = entryName == null ? "" : entryName;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String base = (slash >= 0 ? name.substring(slash + 1) : name)
                .toLowerCase(Locale.US);
        int dot = base.lastIndexOf('.');
        String ext = dot > 0 ? base.substring(dot + 1) : "";
        if ("smali".equals(ext)) return "smali";
        if ("xml".equals(ext) || "html".equals(ext) || "htm".equals(ext)
                || "xhtml".equals(ext) || "svg".equals(ext)
                || "axml".equals(ext)) {
            return "xml";
        }
        if ("json".equals(ext) || "jsonc".equals(ext)) return "json";
        if ("java".equals(ext) || "kt".equals(ext) || "kts".equals(ext)
                || "scala".equals(ext) || "groovy".equals(ext)
                || "js".equals(ext) || "ts".equals(ext)
                || "c".equals(ext) || "h".equals(ext)
                || "cpp".equals(ext) || "cc".equals(ext)
                || "cs".equals(ext)) {
            // close enough for keyword/string/comment highlighting
            return "java";
        }
        if ("properties".equals(ext) || "ini".equals(ext)
                || "cfg".equals(ext) || "conf".equals(ext)
                || "toml".equals(ext) || "yaml".equals(ext)
                || "yml".equals(ext) || "env".equals(ext)) {
            return "properties";
        }
        if ("txt".equals(ext) || "md".equals(ext) || "log".equals(ext)) {
            return "text";
        }
        return sniff(sample);
    }

    private static String sniff(String sample) {
        if (sample == null) return "text";
        String s = sample.length() > 8192 ? sample.substring(0, 8192) : sample;
        String t = s.trim();
        if (t.length() == 0) return "text";
        if (t.startsWith("<")) return "xml";
        if ((t.startsWith("{") || t.startsWith("["))
                && t.indexOf('"') >= 0) {
            return "json";
        }
        if (t.startsWith(".class") || t.startsWith(".method")
                || s.indexOf("\n.method") >= 0
                || s.indexOf("\n.class") >= 0
                || s.indexOf("invoke-") >= 0
                || s.indexOf("const-string") >= 0) {
            return "smali";
        }
        if (t.startsWith("package ") || t.startsWith("import ")
                || s.indexOf("public class ") >= 0
                || s.indexOf("public static void main") >= 0) {
            return "java";
        }
        // key=value / key: value lines suggest properties
        int eq = 0;
        String[] lines = s.split("\n", 40);
        for (String line : lines) {
            String lt = line.trim();
            if (lt.length() == 0 || lt.startsWith("#")) continue;
            int e = lt.indexOf('=');
            if (e > 0 && e < 80 && lt.substring(0, e).indexOf(' ') < 0) eq++;
        }
        if (eq >= 2) return "properties";
        return "text";
    }

    // ------------------------------------------------------------------
    // Shared helpers
    // ------------------------------------------------------------------

    /** Append a span, merging with the previous one when adjacent+same. */
    private static void add(List<Span> out, int start, int end, int kind) {
        if (end <= start) return;
        int n = out.size();
        if (n > 0) {
            Span last = out.get(n - 1);
            if (start < last.end) return; // never overlap
            if (last.kind == kind && last.end == start) {
                last.end = end;
                return;
            }
        }
        out.add(new Span(start, end, kind));
    }

    private static boolean isIdentStart(char c) {
        return Character.isLetter(c) || c == '_' || c == '$';
    }

    private static boolean isIdentPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '$';
    }

    private static int scanIdent(String s, int i) {
        int n = s.length();
        while (i < n && isIdentPart(s.charAt(i))) i++;
        return i;
    }

    /** Scan a quoted string starting at i (s[i] is the quote). */
    private static int scanQuoted(String s, int i) {
        char q = s.charAt(i);
        int n = s.length();
        i++;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\\') {
                i += 2;
                continue;
            }
            if (c == q) return i + 1;
            if (c == '\n') return i; // unterminated: stop at line end
            i++;
        }
        return n;
    }

    private static int scanLineComment(String s, int i) {
        int n = s.length();
        while (i < n && s.charAt(i) != '\n') i++;
        return i;
    }

    /** Scan a block comment; i points at the opening '/'. */
    private static int scanBlockComment(String s, int i) {
        int end = s.indexOf("*/", i + 2);
        return end < 0 ? s.length() : end + 2;
    }

    /**
     * If a number starts at i, return its end index, else -1. Handles
     * hex/binary/octal-ish, decimals, exponents and type suffixes, plus a
     * leading minus when it cannot be a binary operator (previous
     * non-space char is one of =(:,[{ or start of text/line).
     */
    private static int scanNumber(String s, int i) {
        int n = s.length();
        int start = i;
        if (s.charAt(i) == '-') {
            if (i + 1 >= n || !isDigitOrDotDigit(s, i + 1)) return -1;
            int p = i - 1;
            while (p >= 0 && (s.charAt(p) == ' ' || s.charAt(p) == '\t')) p--;
            if (p >= 0) {
                char pc = s.charAt(p);
                if ("=(:,[{!<>+-*/%&|^?;".indexOf(pc) < 0) return -1;
            }
            i++;
        }
        if (!isDigitOrDotDigit(s, i)) return -1;
        if (s.charAt(i) == '0' && i + 1 < n
                && (s.charAt(i + 1) == 'x' || s.charAt(i + 1) == 'X')) {
            i += 2;
            while (i < n && (isHex(s.charAt(i)) || s.charAt(i) == '_')) i++;
        } else if (s.charAt(i) == '0' && i + 1 < n
                && (s.charAt(i + 1) == 'b' || s.charAt(i + 1) == 'B')) {
            i += 2;
            while (i < n && (s.charAt(i) == '0' || s.charAt(i) == '1'
                    || s.charAt(i) == '_')) i++;
        } else {
            while (i < n && (Character.isDigit(s.charAt(i))
                    || s.charAt(i) == '_')) i++;
            if (i < n && s.charAt(i) == '.'
                    && i + 1 < n && Character.isDigit(s.charAt(i + 1))) {
                i++;
                while (i < n && (Character.isDigit(s.charAt(i))
                        || s.charAt(i) == '_')) i++;
            }
            if (i < n && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                int j = i + 1;
                if (j < n && (s.charAt(j) == '+' || s.charAt(j) == '-')) j++;
                if (j < n && Character.isDigit(s.charAt(j))) {
                    i = j;
                    while (i < n && Character.isDigit(s.charAt(i))) i++;
                }
            }
        }
        // type suffixes: 1L, 1.5f, 0x10t (smali), 123d ...
        while (i < n && "lLfFdDtT".indexOf(s.charAt(i)) >= 0) i++;
        return i > start ? i : -1;
    }

    private static boolean isDigitOrDotDigit(String s, int i) {
        char c = s.charAt(i);
        return Character.isDigit(c)
                || (c == '.' && i + 1 < s.length()
                        && Character.isDigit(s.charAt(i + 1)));
    }

    private static boolean isHex(char c) {
        return Character.isDigit(c)
                || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
    }

    // ------------------------------------------------------------------
    // Smali
    // ------------------------------------------------------------------

    private static final Set<String> SMALI_WORDS = new HashSet<String>(
            Arrays.asList((
                    // access flags / modifiers
                    "public private protected static final abstract "
                    + "synchronized native transient volatile strictfp "
                    + "synthetic bridge varargs enum interface annotation "
                    + "constructor declared-synchronized "
                    // literals / misc keywords
                    + "true false null this super "
                    // words that follow .end / .catch etc.
                    + "method field class array-data packed-switch "
                    + "sparse-switch subannotation catch catchall "
                    // single-word opcodes
                    + "nop check-cast instance-of array-length "
                    + "new-instance new-array filled-new-array "
                    + "fill-array-data throw goto monitor-enter "
                    + "monitor-exit return-void").split(" ")));

    private static final String[] SMALI_OPCODE_PREFIXES = {
            "move-", "move/", "return-", "return/", "const-", "const/",
            "invoke-", "invoke/", "if-", "cmp", "aget", "aput", "iget",
            "iput", "sget", "sput", "neg-", "not-", "add-", "sub-",
            "mul-", "div-", "rem-", "and-", "or-", "xor-", "shl-",
            "shr-", "ushr-", "rsub-", "int-to-", "long-to-", "float-to-",
            "double-to-", "byte-to-", "char-to-", "short-to-", "goto/"
    };

    private static boolean isSmaliOpcode(String word) {
        if (SMALI_WORDS.contains(word)) return true;
        int slash = word.indexOf('/');
        if (slash > 0 && SMALI_WORDS.contains(word.substring(0, slash))) {
            return true;
        }
        for (String p : SMALI_OPCODE_PREFIXES) {
            if (word.startsWith(p)) return true;
        }
        return false;
    }

    /** End of an L...; type descriptor starting at i, or -1. */
    private static int scanTypeDescriptor(String s, int i) {
        int n = s.length();
        int j = i;
        while (j < n && s.charAt(j) == '[') j++;
        if (j < n && s.charAt(j) == 'L') {
            int k = j + 1;
            while (k < n) {
                char c = s.charAt(k);
                if (c == ';') return k + 1;
                if (!(isIdentPart(c) || c == '/')) return -1;
                k++;
            }
            return -1;
        }
        if (j > i && j < n && "VZBCSIJFD".indexOf(s.charAt(j)) >= 0) {
            return j + 1; // array of primitives, e.g. [I, [[B
        }
        return -1;
    }

    private static void tokenizeSmali(String s, List<Span> out) {
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '#') {
                int e = scanLineComment(s, i);
                add(out, i, e, COMMENT);
                i = e;
            } else if (c == '"' || c == '\'') {
                int e = scanQuoted(s, i);
                add(out, i, e, STRING);
                i = e;
            } else if (c == '.' && i + 1 < n
                    && Character.isLetter(s.charAt(i + 1))) {
                // directive: .class .method .registers .end .catch ...
                int e = i + 1;
                while (e < n && (Character.isLetter(s.charAt(e))
                        || s.charAt(e) == '-')) e++;
                add(out, i, e, DIRECTIVE);
                i = e;
            } else if (c == ':' && i + 1 < n
                    && isIdentStart(s.charAt(i + 1))) {
                int e = scanIdent(s, i + 1);
                if (e < n && s.charAt(e) == ';') {
                    // :Lcom/foo; — the type itself is colored next round
                    i++;
                } else {
                    add(out, i, e, ANNOTATION); // label :cond_0
                    i = e;
                }
            } else if (c == '(') {
                int e = scanProto(s, i);
                if (e > i) {
                    add(out, i, e, TYPE);
                    i = e;
                } else {
                    i++;
                }
            } else if (c == 'L' || c == '[') {
                int e = scanTypeDescriptor(s, i);
                if (e > i) {
                    add(out, i, e, TYPE);
                    i = e;
                } else if (c == 'L') {
                    i = scanSmaliWord(s, i, out);
                } else {
                    i++;
                }
            } else if (Character.isDigit(c) || c == '-'
                    || (c == '.' && i + 1 < n
                            && Character.isDigit(s.charAt(i + 1)))) {
                int e = scanNumber(s, i);
                if (e > i) {
                    add(out, i, e, NUMBER);
                    i = e;
                } else {
                    i++;
                }
            } else if (isIdentStart(c)) {
                i = scanSmaliWord(s, i, out);
            } else {
                i++;
            }
        }
    }

    /** Method prototype like (Landroid/os/Bundle;I)V as one TYPE span. */
    private static int scanProto(String s, int i) {
        int n = s.length();
        int close = s.indexOf(')', i + 1);
        if (close < 0 || close - i > 512) return -1;
        for (int k = i + 1; k < close; k++) {
            char c = s.charAt(k);
            if (!(isIdentPart(c) || c == '/' || c == ';' || c == '[')) {
                return -1;
            }
        }
        int e = close + 1;
        int t = scanTypeDescriptor(s, e);
        if (t > e) return t;
        if (e < n && "VZBCSIJFD".indexOf(s.charAt(e)) >= 0) return e + 1;
        return close + 1;
    }

    private static int scanSmaliWord(String s, int i, List<Span> out) {
        int n = s.length();
        int e = i;
        // opcode-ish token: letters/digits plus - and / (const/4,
        // invoke-virtual/range, add-int/lit8, declared-synchronized)
        while (e < n) {
            char c = s.charAt(e);
            if (isIdentPart(c) || c == '-' || c == '/') e++;
            else break;
        }
        while (e > i && (s.charAt(e - 1) == '-' || s.charAt(e - 1) == '/')) e--;
        String word = s.substring(i, e);
        if ((word.charAt(0) == 'v' || word.charAt(0) == 'p')
                && word.length() > 1 && allDigits(word, 1)) {
            add(out, i, e, TYPE); // register v0 / p1
        } else if (word.length() == 1
                && "VZBCSIJFD".indexOf(word.charAt(0)) >= 0
                && isStandalone(s, i, e)) {
            add(out, i, e, TYPE); // primitive descriptor, e.g. return V
        } else if (isSmaliOpcode(word)) {
            add(out, i, e, KEYWORD);
        }
        return e;
    }

    private static boolean allDigits(String w, int from) {
        for (int k = from; k < w.length(); k++) {
            if (!Character.isDigit(w.charAt(k))) return false;
        }
        return w.length() > from;
    }

    private static boolean isStandalone(String s, int i, int e) {
        boolean beforeOk = i == 0 || " \t\n\r:,({".indexOf(s.charAt(i - 1)) >= 0;
        boolean afterOk = e >= s.length()
                || " \t\n\r:,)}".indexOf(s.charAt(e)) >= 0;
        return beforeOk && afterOk;
    }

    // ------------------------------------------------------------------
    // Java (also good enough for Kotlin/JS/C-like text)
    // ------------------------------------------------------------------

    private static final Set<String> JAVA_KEYWORDS = new HashSet<String>(
            Arrays.asList((
                    "abstract assert boolean break byte case catch char "
                    + "class const continue default do double else enum "
                    + "extends final finally float for goto if implements "
                    + "import instanceof int interface long native new "
                    + "package private protected public return short static "
                    + "strictfp super switch synchronized this throw throws "
                    + "transient try void volatile while true false null "
                    + "var record sealed permits yield fun val object "
                    + "when is as in out reified suspend inline lateinit "
                    + "function typeof delete async await let").split(" ")));

    private static void tokenizeJava(String s, List<Span> out) {
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                int e = scanLineComment(s, i);
                add(out, i, e, COMMENT);
                i = e;
            } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                int e = scanBlockComment(s, i);
                add(out, i, e, COMMENT);
                i = e;
            } else if (c == '"' && i + 2 < n && s.charAt(i + 1) == '"'
                    && s.charAt(i + 2) == '"') {
                int end = s.indexOf("\"\"\"", i + 3);
                int e = end < 0 ? n : end + 3;
                add(out, i, e, STRING); // text block
                i = e;
            } else if (c == '"' || c == '\'') {
                int e = scanQuoted(s, i);
                add(out, i, e, STRING);
                i = e;
            } else if (c == '@' && i + 1 < n
                    && isIdentStart(s.charAt(i + 1))) {
                int e = scanIdent(s, i + 1);
                // qualified annotation name @a.b.C
                while (e + 1 < n && s.charAt(e) == '.'
                        && isIdentStart(s.charAt(e + 1))) {
                    e = scanIdent(s, e + 1);
                }
                add(out, i, e, ANNOTATION);
                i = e;
            } else if (Character.isDigit(c) || c == '-'
                    || (c == '.' && i + 1 < n
                            && Character.isDigit(s.charAt(i + 1)))) {
                int e = scanNumber(s, i);
                if (e > i) {
                    add(out, i, e, NUMBER);
                    i = e;
                } else {
                    i++;
                }
            } else if (isIdentStart(c)) {
                int e = scanIdent(s, i);
                String word = s.substring(i, e);
                if (JAVA_KEYWORDS.contains(word)) {
                    add(out, i, e, KEYWORD);
                } else if (Character.isUpperCase(word.charAt(0))) {
                    add(out, i, e, TYPE);
                }
                i = e;
            } else {
                i++;
            }
        }
    }

    // ------------------------------------------------------------------
    // JSON
    // ------------------------------------------------------------------

    private static void tokenizeJson(String s, List<Span> out) {
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                int e = scanLineComment(s, i);
                add(out, i, e, COMMENT);
                i = e;
            } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                int e = scanBlockComment(s, i);
                add(out, i, e, COMMENT);
                i = e;
            } else if (c == '"') {
                int e = scanQuoted(s, i);
                int j = e;
                while (j < n && Character.isWhitespace(s.charAt(j))) j++;
                boolean key = j < n && s.charAt(j) == ':';
                add(out, i, e, key ? ATTR : STRING);
                i = e;
            } else if (Character.isDigit(c) || c == '-') {
                int e = scanNumber(s, i);
                if (e > i) {
                    add(out, i, e, NUMBER);
                    i = e;
                } else {
                    i++;
                }
            } else if (isIdentStart(c)) {
                int e = scanIdent(s, i);
                String word = s.substring(i, e);
                if ("true".equals(word) || "false".equals(word)
                        || "null".equals(word)) {
                    add(out, i, e, KEYWORD);
                }
                i = e;
            } else {
                i++;
            }
        }
    }

    // ------------------------------------------------------------------
    // XML
    // ------------------------------------------------------------------

    private static void tokenizeXml(String s, List<Span> out) {
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '<' && s.startsWith("<!--", i)) {
                int end = s.indexOf("-->", i + 4);
                int e = end < 0 ? n : end + 3;
                add(out, i, e, COMMENT);
                i = e;
            } else if (c == '<' && s.startsWith("<![CDATA[", i)) {
                int end = s.indexOf("]]>", i + 9);
                int e = end < 0 ? n : end + 3;
                add(out, i, e, STRING);
                i = e;
            } else if (c == '<' && i + 1 < n && s.charAt(i + 1) == '!') {
                // <!DOCTYPE ...> possibly with an internal [ ... ] subset
                int e = i + 2;
                int depth = 0;
                while (e < n) {
                    char ch = s.charAt(e);
                    if (ch == '[') depth++;
                    else if (ch == ']') depth--;
                    else if (ch == '>' && depth <= 0) { e++; break; }
                    e++;
                }
                add(out, i, e, DIRECTIVE);
                i = e;
            } else if (c == '<' && i + 1 < n
                    && (Character.isLetter(s.charAt(i + 1))
                            || s.charAt(i + 1) == '/'
                            || s.charAt(i + 1) == '?'
                            || s.charAt(i + 1) == '_')) {
                i = scanXmlTag(s, i, out);
            } else if (c == '&') {
                int e = i + 1;
                if (e < n && s.charAt(e) == '#') e++;
                while (e < n && (Character.isLetterOrDigit(s.charAt(e)))) e++;
                if (e > i + 1 && e < n && s.charAt(e) == ';') {
                    add(out, i, e + 1, ANNOTATION); // entity &amp; &#x41;
                    i = e + 1;
                } else {
                    i++;
                }
            } else {
                i++;
            }
        }
    }

    /** Scan one tag starting at '<'; returns index just past '>'. */
    private static int scanXmlTag(String s, int i, List<Span> out) {
        int n = s.length();
        int e = i + 1;
        if (e < n && (s.charAt(e) == '/' || s.charAt(e) == '?')) e++;
        int nameStart = e;
        while (e < n && isXmlNameChar(s.charAt(e))) e++;
        if (e == nameStart && !(i + 1 < n && s.charAt(i + 1) == '?')) {
            return i + 1; // not really a tag
        }
        add(out, i, e, TAG);
        i = e;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '>') {
                add(out, i, i + 1, TAG);
                return i + 1;
            }
            if (c == '/' && i + 1 < n && s.charAt(i + 1) == '>') {
                add(out, i, i + 2, TAG);
                return i + 2;
            }
            if (c == '?' && i + 1 < n && s.charAt(i + 1) == '>') {
                add(out, i, i + 2, TAG);
                return i + 2;
            }
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (isXmlNameChar(c)) {
                int aStart = i;
                while (i < n && isXmlNameChar(s.charAt(i))) i++;
                add(out, aStart, i, ATTR);
                // optional = value
                int j = i;
                while (j < n && Character.isWhitespace(s.charAt(j))) j++;
                if (j < n && s.charAt(j) == '=') {
                    j++;
                    while (j < n && Character.isWhitespace(s.charAt(j))) j++;
                    if (j < n && (s.charAt(j) == '"' || s.charAt(j) == '\'')) {
                        int vEnd = scanQuoted(s, j);
                        add(out, j, vEnd, STRING);
                        i = vEnd;
                    } else {
                        int vStart = j;
                        while (j < n && !Character.isWhitespace(s.charAt(j))
                                && s.charAt(j) != '>' && s.charAt(j) != '/') j++;
                        add(out, vStart, j, STRING);
                        i = j;
                    }
                }
                continue;
            }
            i++; // stray char inside tag: skip
        }
        return n;
    }

    private static boolean isXmlNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '-'
                || c == '.' || c == ':';
    }

    // ------------------------------------------------------------------
    // Properties / ini-like
    // ------------------------------------------------------------------

    private static void tokenizeProperties(String s, List<Span> out) {
        int n = s.length();
        int lineStart = 0;
        while (lineStart < n) {
            int lineEnd = s.indexOf('\n', lineStart);
            if (lineEnd < 0) lineEnd = n;
            tokenizePropertiesLine(s, lineStart, lineEnd, out);
            lineStart = lineEnd + 1;
        }
    }

    private static void tokenizePropertiesLine(String s, int start, int end,
                                               List<Span> out) {
        int i = start;
        while (i < end && (s.charAt(i) == ' ' || s.charAt(i) == '\t'
                || s.charAt(i) == '\r')) i++;
        if (i >= end) return;
        char c = s.charAt(i);
        if (c == '#' || c == '!') {
            add(out, i, end, COMMENT);
            return;
        }
        if (c == '[') { // ini section
            int close = s.indexOf(']', i);
            if (close >= 0 && close < end) {
                add(out, i, close + 1, TAG);
                return;
            }
        }
        // key up to first unescaped '=', ':' or whitespace
        int k = i;
        while (k < end) {
            char ch = s.charAt(k);
            if (ch == '\\') { k += 2; continue; }
            if (ch == '=' || ch == ':' || ch == ' ' || ch == '\t') break;
            k++;
        }
        if (k > i) add(out, i, k, ATTR);
        // skip separator run
        int v = k;
        while (v < end && (s.charAt(v) == ' ' || s.charAt(v) == '\t'
                || s.charAt(v) == '=' || s.charAt(v) == ':')) v++;
        if (v >= end) return;
        int vEnd = end;
        while (vEnd > v && (s.charAt(vEnd - 1) == ' '
                || s.charAt(vEnd - 1) == '\t'
                || s.charAt(vEnd - 1) == '\r')) vEnd--;
        String value = s.substring(v, vEnd);
        if (value.length() >= 2
                && (value.charAt(0) == '"' || value.charAt(0) == '\'')) {
            add(out, v, Math.min(vEnd, scanQuoted(s, v)), STRING);
            return;
        }
        if ("true".equals(value) || "false".equals(value)
                || "null".equals(value) || "yes".equals(value)
                || "no".equals(value)) {
            add(out, v, vEnd, KEYWORD);
            return;
        }
        int numEnd = scanNumber(s, v);
        if (numEnd == vEnd) {
            add(out, v, vEnd, NUMBER);
            return;
        }
        // ${placeholder} / $(placeholder) inside the value
        int p = v;
        while (p < vEnd - 1) {
            if (s.charAt(p) == '$'
                    && (s.charAt(p + 1) == '{' || s.charAt(p + 1) == '(')) {
                char closeCh = s.charAt(p + 1) == '{' ? '}' : ')';
                int close = s.indexOf(closeCh, p + 2);
                if (close >= 0 && close < vEnd) {
                    add(out, p, close + 1, ANNOTATION);
                    p = close + 1;
                    continue;
                }
            }
            p++;
        }
    }
}
