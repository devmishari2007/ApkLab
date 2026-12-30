package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal, dependency-free SVG reader for previewing/editing simple
 * vector assets (icons and the like) inside the app. It understands
 * {@code rect, circle, ellipse, line, polyline, polygon, path, text}
 * inside {@code svg}/{@code g} groups, {@code viewBox} / width / height,
 * fill/stroke presentation attributes and {@code style="..."} pairs,
 * opacity, and affine {@code transform} (translate/scale/rotate/skew/
 * matrix, inherited through groups). Path data supports
 * M L H V C S Q T A Z, absolute and relative, with curves and arcs
 * flattened to polyline points.
 *
 * <p>Anything else (image, use, gradients, filters, animation, ...)
 * is skipped and its element name recorded once in
 * {@link Doc#unsupported}. Parsing never throws on malformed input —
 * bad elements are skipped or defaulted — except for a null argument.
 *
 * <p>Coordinates are in viewBox units with the viewBox origin shifted
 * to (0,0), so shapes can be drawn scaled by
 * {@code canvasSize / viewW} etc. Colors are ARGB ints; 0 means "none".
 * Default fill is opaque black and default stroke is none, per SVG.
 */
public final class SvgDoc {

    private SvgDoc() {
    }

    /** One drawable element. Which fields matter depends on {@link #kind}. */
    public static class Shape {
        /** rect / circle / ellipse / line / polyline / polygon / path / text */
        public String kind;
        /**
         * Flattened polyline points {x0,y0,x1,y1,...} for line, polyline,
         * polygon and path (curves/arcs pre-flattened; a closing Z repeats
         * the subpath start). Null for the other kinds.
         */
        public float[] pts;
        /** rect/text: x,y. circle/ellipse: center x,y. Others: bounds min. */
        public float x, y;
        /** rect: width/height. Point kinds: bounds size. */
        public float w, h;
        /** circle radius. */
        public float r;
        /** ellipse radii; rect corner radii. */
        public float rx, ry;
        /** ARGB fill, 0 = none. */
        public int fill;
        /** ARGB stroke, 0 = none. */
        public int stroke;
        public float strokeWidth = 1f;
        /** Text content for kind=text, else null. */
        public String text;
        /** Font size in viewBox units for kind=text (default 16). */
        public float textSize = 16f;
    }

    /** A parsed document. */
    public static class Doc {
        /** viewBox width (or width attribute, default 100). */
        public float viewW = 100f;
        /** viewBox height (or height attribute, default 100). */
        public float viewH = 100f;
        public final List<Shape> shapes = new ArrayList<Shape>();
        /** Distinct unsupported element names, in first-seen order. */
        public final List<String> unsupported = new ArrayList<String>();
    }

    // ------------------------------------------------------------------
    // Inherited presentation state
    // ------------------------------------------------------------------

    /** Affine transform [a c e; b d f] plus inherited paint. */
    private static class State {
        float a = 1, b = 0, c = 0, d = 1, e = 0, f = 0;
        int fill = 0xFF000000;
        int stroke = 0;
        float strokeWidth = 1f;
        float opacity = 1f;
        float fillOpacity = 1f;
        float strokeOpacity = 1f;
        float fontSize = 16f;

        State copy() {
            State s = new State();
            s.a = a; s.b = b; s.c = c; s.d = d; s.e = e; s.f = f;
            s.fill = fill; s.stroke = stroke; s.strokeWidth = strokeWidth;
            s.opacity = opacity; s.fillOpacity = fillOpacity;
            s.strokeOpacity = strokeOpacity; s.fontSize = fontSize;
            return s;
        }

        /** this = this ∘ m (m applied first, in local coordinates). */
        void concat(float ma, float mb, float mc, float md, float me, float mf) {
            float na = a * ma + c * mb;
            float nb = b * ma + d * mb;
            float nc = a * mc + c * md;
            float nd = b * mc + d * md;
            float ne = a * me + c * mf + e;
            float nf = b * me + d * mf + f;
            a = na; b = nb; c = nc; d = nd; e = ne; f = nf;
        }

        float tx(float px, float py) { return a * px + c * py + e; }
        float ty(float px, float py) { return b * px + d * py + f; }
        /** Scale factor along local x / y (exact unless rotated/skewed). */
        float scaleX() { return (float) Math.hypot(a, b); }
        float scaleY() { return (float) Math.hypot(c, d); }
    }

    // ------------------------------------------------------------------
    // Parsing
    // ------------------------------------------------------------------

    private static final Pattern TAG = Pattern.compile(
            "<(/?)([A-Za-z][\\w:.-]*)((?:[^>\"']|\"[^\"]*\"|'[^']*')*?)(/?)>");
    private static final Pattern ATTR = Pattern.compile(
            "([A-Za-z_:][\\w:.-]*)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>/]+))");
    private static final Pattern NUMBER = Pattern.compile(
            "[-+]?(?:\\d*\\.\\d+|\\d+\\.?)(?:[eE][-+]?\\d+)?");

    /**
     * Parses SVG text into a {@link Doc}. Never throws on malformed
     * markup; throws {@link IllegalArgumentException} only for null.
     */
    public static Doc parse(String svg) {
        if (svg == null) throw new IllegalArgumentException("svg is null");
        Doc doc = new Doc();
        try {
            parseInto(svg, doc);
        } catch (RuntimeException ignored) {
            // Contract: malformed input yields whatever was collected.
        }
        return doc;
    }

    private static void parseInto(String svg, Doc doc) {
        String s = svg.replaceAll("(?s)<!--.*?-->", " ")
                .replaceAll("(?s)<\\?.*?\\?>", " ")
                .replaceAll("(?s)<!DOCTYPE[^>]*>", " ");
        List<State> stack = new ArrayList<State>();
        List<String> tagStack = new ArrayList<String>();
        stack.add(new State());
        boolean sawRoot = false;
        Shape pendingText = null;
        int pendingTextDepth = -1;

        Matcher m = TAG.matcher(s);
        int lastEnd = 0;
        while (m.find()) {
            String between = s.substring(lastEnd, m.start());
            lastEnd = m.end();
            if (pendingText != null && !between.trim().isEmpty()) {
                String chunk = decodeEntities(between).replaceAll("\\s+", " ").trim();
                if (!chunk.isEmpty()) {
                    pendingText.text = pendingText.text == null
                            ? chunk : pendingText.text + " " + chunk;
                }
            }
            boolean closing = "/".equals(m.group(1));
            String name = localName(m.group(2));
            String attrText = m.group(3) == null ? "" : m.group(3);
            boolean selfClosing = "/".equals(m.group(4))
                    || attrText.trim().endsWith("/");

            if (closing) {
                // Pop up to and including the matching open tag, if present.
                for (int i = tagStack.size() - 1; i >= 0; i--) {
                    if (tagStack.get(i).equals(name)) {
                        while (tagStack.size() > i) {
                            tagStack.remove(tagStack.size() - 1);
                            if (stack.size() > 1) stack.remove(stack.size() - 1);
                        }
                        break;
                    }
                }
                if (pendingText != null && tagStack.size() < pendingTextDepth) {
                    pendingText = null;
                    pendingTextDepth = -1;
                }
                continue;
            }

            Map<String, String> attrs = parseAttrs(attrText);
            State parent = stack.get(stack.size() - 1);
            State st = parent.copy();
            applyPresentation(st, attrs);

            if (name.equals("svg")) {
                if (!sawRoot) {
                    sawRoot = true;
                    readViewport(doc, attrs, st);
                }
                if (!selfClosing) push(stack, tagStack, st, name);
            } else if (name.equals("g") || name.equals("a")) {
                if (!selfClosing) push(stack, tagStack, st, name);
            } else if (isShapeKind(name)) {
                // Shapes inside defs/symbol/clipPath/mask/pattern are
                // templates, not rendered directly.
                boolean inDefs = tagStack.contains("defs")
                        || tagStack.contains("symbol")
                        || tagStack.contains("clippath")
                        || tagStack.contains("mask")
                        || tagStack.contains("pattern");
                Shape shape = inDefs ? null : buildShape(name, attrs, st);
                if (shape != null) {
                    doc.shapes.add(shape);
                    if (name.equals("text") && !selfClosing) {
                        pendingText = shape;
                        pendingTextDepth = tagStack.size() + 1;
                    }
                }
                if (!selfClosing) push(stack, tagStack, st, name);
            } else if (name.equals("tspan")) {
                // Text runs inside <text>: content flows to pendingText.
                if (!selfClosing) push(stack, tagStack, st, name);
            } else if (name.equals("title") || name.equals("desc")
                    || name.equals("metadata") || name.equals("defs")) {
                // defs children are not rendered directly; nested shapes
                // inside defs would be wrongly drawn, so mark unsupported
                // only if it actually holds referenced content.
                if (name.equals("defs")) addUnsupported(doc, name);
                if (!selfClosing) push(stack, tagStack, st, name);
            } else {
                addUnsupported(doc, name);
                if (!selfClosing) push(stack, tagStack, st, name);
            }
        }
        // Drop text shapes that ended up empty.
        for (int i = doc.shapes.size() - 1; i >= 0; i--) {
            Shape sh = doc.shapes.get(i);
            if ("text".equals(sh.kind) && (sh.text == null || sh.text.isEmpty())) {
                doc.shapes.remove(i);
            }
        }
    }

    private static void push(List<State> stack, List<String> tags,
                             State st, String name) {
        stack.add(st);
        tags.add(name);
    }

    private static void addUnsupported(Doc doc, String name) {
        if (!doc.unsupported.contains(name)) doc.unsupported.add(name);
    }

    private static boolean isShapeKind(String name) {
        return name.equals("rect") || name.equals("circle")
                || name.equals("ellipse") || name.equals("line")
                || name.equals("polyline") || name.equals("polygon")
                || name.equals("path") || name.equals("text");
    }

    private static String localName(String name) {
        int colon = name.indexOf(':');
        return (colon >= 0 ? name.substring(colon + 1) : name)
                .toLowerCase(Locale.US);
    }

    private static void readViewport(Doc doc, Map<String, String> attrs, State st) {
        float w = length(attrs.get("width"), 0);
        float h = length(attrs.get("height"), 0);
        String vb = attrs.get("viewbox"); // attr names are lower-cased
        if (vb != null) {
            List<Float> nums = numbers(vb);
            if (nums.size() >= 4 && nums.get(2) > 0 && nums.get(3) > 0) {
                // Shift origin to (0,0) for all descendants.
                st.concat(1, 0, 0, 1, -nums.get(0), -nums.get(1));
                doc.viewW = nums.get(2);
                doc.viewH = nums.get(3);
                return;
            }
        }
        if (w > 0) doc.viewW = w;
        if (h > 0) doc.viewH = h;
    }

    // ------------------------------------------------------------------
    // Presentation attributes
    // ------------------------------------------------------------------

    private static void applyPresentation(State st, Map<String, String> attrs) {
        // style="..." wins over presentation attributes in SVG.
        Map<String, String> style = parseStyle(attrs.get("style"));
        String v;
        v = pick(style, attrs, "fill");
        if (v != null) st.fill = parseColor(v, st.fill);
        v = pick(style, attrs, "stroke");
        if (v != null) st.stroke = parseColor(v, st.stroke);
        v = pick(style, attrs, "stroke-width");
        if (v != null) st.strokeWidth = length(v, st.strokeWidth);
        v = pick(style, attrs, "opacity");
        if (v != null) st.opacity *= clamp01(number(v, 1f));
        v = pick(style, attrs, "fill-opacity");
        if (v != null) st.fillOpacity = clamp01(number(v, st.fillOpacity));
        v = pick(style, attrs, "stroke-opacity");
        if (v != null) st.strokeOpacity = clamp01(number(v, st.strokeOpacity));
        v = pick(style, attrs, "font-size");
        if (v != null) st.fontSize = length(v, st.fontSize);
        String transform = attrs.get("transform");
        if (transform != null) applyTransform(st, transform);
    }

    private static String pick(Map<String, String> style,
                               Map<String, String> attrs, String key) {
        String v = style.get(key);
        return v != null ? v : attrs.get(key);
    }

    private static Map<String, String> parseStyle(String style) {
        Map<String, String> out = new HashMap<String, String>();
        if (style == null) return out;
        for (String decl : style.split(";")) {
            int colon = decl.indexOf(':');
            if (colon > 0) {
                out.put(decl.substring(0, colon).trim().toLowerCase(Locale.US),
                        decl.substring(colon + 1).trim());
            }
        }
        return out;
    }

    private static void applyTransform(State st, String transform) {
        Matcher m = Pattern.compile("([A-Za-z]+)\\s*\\(([^)]*)\\)").matcher(transform);
        while (m.find()) {
            String fn = m.group(1).toLowerCase(Locale.US);
            List<Float> n = numbers(m.group(2));
            if (fn.equals("translate") && n.size() >= 1) {
                st.concat(1, 0, 0, 1, n.get(0), n.size() > 1 ? n.get(1) : 0);
            } else if (fn.equals("scale") && n.size() >= 1) {
                st.concat(n.get(0), 0, 0, n.size() > 1 ? n.get(1) : n.get(0), 0, 0);
            } else if (fn.equals("rotate") && n.size() >= 1) {
                double rad = Math.toRadians(n.get(0));
                float cos = (float) Math.cos(rad);
                float sin = (float) Math.sin(rad);
                if (n.size() >= 3) {
                    st.concat(1, 0, 0, 1, n.get(1), n.get(2));
                    st.concat(cos, sin, -sin, cos, 0, 0);
                    st.concat(1, 0, 0, 1, -n.get(1), -n.get(2));
                } else {
                    st.concat(cos, sin, -sin, cos, 0, 0);
                }
            } else if (fn.equals("matrix") && n.size() >= 6) {
                st.concat(n.get(0), n.get(1), n.get(2), n.get(3), n.get(4), n.get(5));
            } else if (fn.equals("skewx") && n.size() >= 1) {
                st.concat(1, 0, (float) Math.tan(Math.toRadians(n.get(0))), 1, 0, 0);
            } else if (fn.equals("skewy") && n.size() >= 1) {
                st.concat(1, (float) Math.tan(Math.toRadians(n.get(0))), 0, 1, 0, 0);
            }
        }
    }

    // ------------------------------------------------------------------
    // Shape construction
    // ------------------------------------------------------------------

    private static Shape buildShape(String kind, Map<String, String> attrs, State st) {
        Shape sh = new Shape();
        sh.kind = kind;
        sh.fill = withAlpha(st.fill, st.opacity * st.fillOpacity);
        sh.stroke = withAlpha(st.stroke, st.opacity * st.strokeOpacity);
        sh.strokeWidth = st.strokeWidth * (st.scaleX() + st.scaleY()) / 2f;

        if (kind.equals("rect")) {
            float x = length(attrs.get("x"), 0);
            float y = length(attrs.get("y"), 0);
            float w = length(attrs.get("width"), 0);
            float h = length(attrs.get("height"), 0);
            if (w <= 0 || h <= 0) return null;
            float rx = length(attrs.get("rx"), -1);
            float ry = length(attrs.get("ry"), -1);
            if (rx < 0) rx = Math.max(ry, 0);
            if (ry < 0) ry = Math.max(rx, 0);
            sh.x = st.tx(x, y);
            sh.y = st.ty(x, y);
            sh.w = w * st.scaleX();
            sh.h = h * st.scaleY();
            sh.rx = Math.min(rx * st.scaleX(), sh.w / 2f);
            sh.ry = Math.min(ry * st.scaleY(), sh.h / 2f);
        } else if (kind.equals("circle")) {
            float cx = length(attrs.get("cx"), 0);
            float cy = length(attrs.get("cy"), 0);
            float r = length(attrs.get("r"), 0);
            if (r <= 0) return null;
            sh.x = st.tx(cx, cy);
            sh.y = st.ty(cx, cy);
            sh.r = r * (st.scaleX() + st.scaleY()) / 2f;
            sh.rx = r * st.scaleX();
            sh.ry = r * st.scaleY();
            sh.w = sh.rx * 2;
            sh.h = sh.ry * 2;
        } else if (kind.equals("ellipse")) {
            float cx = length(attrs.get("cx"), 0);
            float cy = length(attrs.get("cy"), 0);
            float rx = length(attrs.get("rx"), 0);
            float ry = length(attrs.get("ry"), 0);
            if (rx <= 0 || ry <= 0) return null;
            sh.x = st.tx(cx, cy);
            sh.y = st.ty(cx, cy);
            sh.rx = rx * st.scaleX();
            sh.ry = ry * st.scaleY();
            sh.r = (sh.rx + sh.ry) / 2f;
            sh.w = sh.rx * 2;
            sh.h = sh.ry * 2;
        } else if (kind.equals("line")) {
            float x1 = length(attrs.get("x1"), 0);
            float y1 = length(attrs.get("y1"), 0);
            float x2 = length(attrs.get("x2"), 0);
            float y2 = length(attrs.get("y2"), 0);
            sh.pts = new float[]{st.tx(x1, y1), st.ty(x1, y1),
                    st.tx(x2, y2), st.ty(x2, y2)};
            bounds(sh);
        } else if (kind.equals("polyline") || kind.equals("polygon")) {
            List<Float> nums = numbers(attrs.get("points"));
            if (nums.size() < 4) return null;
            sh.pts = transformPoints(nums, st);
            bounds(sh);
        } else if (kind.equals("path")) {
            String d = attrs.get("d");
            if (d == null || d.trim().isEmpty()) return null;
            List<Float> pts = parsePath(d);
            if (pts.size() < 2) return null;
            sh.pts = transformPoints(pts, st);
            bounds(sh);
        } else if (kind.equals("text")) {
            float x = length(attrs.get("x"), 0);
            float y = length(attrs.get("y"), 0);
            sh.x = st.tx(x, y);
            sh.y = st.ty(x, y);
            sh.textSize = st.fontSize * st.scaleY();
            sh.text = null; // filled from element content by the caller
        }
        return sh;
    }

    private static float[] transformPoints(List<Float> nums, State st) {
        int count = nums.size() / 2;
        float[] out = new float[count * 2];
        for (int i = 0; i < count; i++) {
            float px = nums.get(i * 2);
            float py = nums.get(i * 2 + 1);
            out[i * 2] = st.tx(px, py);
            out[i * 2 + 1] = st.ty(px, py);
        }
        return out;
    }

    private static void bounds(Shape sh) {
        if (sh.pts == null || sh.pts.length < 2) return;
        float minX = sh.pts[0], maxX = sh.pts[0];
        float minY = sh.pts[1], maxY = sh.pts[1];
        for (int i = 2; i + 1 < sh.pts.length; i += 2) {
            minX = Math.min(minX, sh.pts[i]);
            maxX = Math.max(maxX, sh.pts[i]);
            minY = Math.min(minY, sh.pts[i + 1]);
            maxY = Math.max(maxY, sh.pts[i + 1]);
        }
        sh.x = minX;
        sh.y = minY;
        sh.w = maxX - minX;
        sh.h = maxY - minY;
    }

    // ------------------------------------------------------------------
    // Path data
    // ------------------------------------------------------------------

    /**
     * Flattens path data to absolute polyline points. Curves get 16
     * segments (fewer for tiny ones is unnecessary at icon scale);
     * arcs use the standard endpoint-to-center conversion.
     */
    private static List<Float> parsePath(String d) {
        List<Float> out = new ArrayList<Float>();
        // Tokenize into command letters and numbers.
        List<Object> tokens = new ArrayList<Object>();
        int i = 0;
        int n = d.length();
        while (i < n) {
            char c = d.charAt(i);
            if (Character.isLetter(c)) {
                tokens.add(Character.valueOf(c));
                i++;
            } else if (Character.isDigit(c) || c == '-' || c == '+' || c == '.') {
                Matcher m = NUMBER.matcher(d).region(i, n);
                if (m.lookingAt()) {
                    tokens.add(Float.valueOf(parseFloat(m.group())));
                    i = m.end();
                } else {
                    i++;
                }
            } else {
                i++;
            }
        }

        float cx = 0, cy = 0;          // current point
        float sx = 0, sy = 0;          // subpath start
        float pcx = 0, pcy = 0;        // previous curve control point
        char prevCmd = 0;
        char cmd = 0;
        int t = 0;
        while (t < tokens.size()) {
            Object tok = tokens.get(t);
            if (tok instanceof Character) {
                cmd = ((Character) tok).charValue();
                t++;
                if (cmd == 'Z' || cmd == 'z') {
                    if (!out.isEmpty()) {
                        out.add(sx);
                        out.add(sy);
                    }
                    cx = sx;
                    cy = sy;
                    prevCmd = cmd;
                    cmd = 0;
                }
                continue;
            }
            if (cmd == 0) break; // numbers with no command: stop, keep points
            boolean rel = Character.isLowerCase(cmd);
            char up = Character.toUpperCase(cmd);
            float[] args = new float[7];
            int need = argCount(up);
            if (need == 0) break;
            int got = 0;
            while (got < need && t < tokens.size()
                    && tokens.get(t) instanceof Float) {
                args[got++] = ((Float) tokens.get(t)).floatValue();
                t++;
            }
            if (got < need) break; // truncated command: keep what we have

            switch (up) {
                case 'M': {
                    cx = rel ? cx + args[0] : args[0];
                    cy = rel ? cy + args[1] : args[1];
                    sx = cx;
                    sy = cy;
                    out.add(cx);
                    out.add(cy);
                    cmd = rel ? 'l' : 'L'; // implicit lineto for extra pairs
                    break;
                }
                case 'L': {
                    cx = rel ? cx + args[0] : args[0];
                    cy = rel ? cy + args[1] : args[1];
                    out.add(cx);
                    out.add(cy);
                    break;
                }
                case 'H': {
                    cx = rel ? cx + args[0] : args[0];
                    out.add(cx);
                    out.add(cy);
                    break;
                }
                case 'V': {
                    cy = rel ? cy + args[0] : args[0];
                    out.add(cx);
                    out.add(cy);
                    break;
                }
                case 'C': {
                    float x1 = rel ? cx + args[0] : args[0];
                    float y1 = rel ? cy + args[1] : args[1];
                    float x2 = rel ? cx + args[2] : args[2];
                    float y2 = rel ? cy + args[3] : args[3];
                    float x3 = rel ? cx + args[4] : args[4];
                    float y3 = rel ? cy + args[5] : args[5];
                    flattenCubic(out, cx, cy, x1, y1, x2, y2, x3, y3);
                    pcx = x2; pcy = y2;
                    cx = x3; cy = y3;
                    break;
                }
                case 'S': {
                    boolean smooth = prevCmd == 'C' || prevCmd == 'c'
                            || prevCmd == 'S' || prevCmd == 's';
                    float x1 = smooth ? 2 * cx - pcx : cx;
                    float y1 = smooth ? 2 * cy - pcy : cy;
                    float x2 = rel ? cx + args[0] : args[0];
                    float y2 = rel ? cy + args[1] : args[1];
                    float x3 = rel ? cx + args[2] : args[2];
                    float y3 = rel ? cy + args[3] : args[3];
                    flattenCubic(out, cx, cy, x1, y1, x2, y2, x3, y3);
                    pcx = x2; pcy = y2;
                    cx = x3; cy = y3;
                    break;
                }
                case 'Q': {
                    float x1 = rel ? cx + args[0] : args[0];
                    float y1 = rel ? cy + args[1] : args[1];
                    float x2 = rel ? cx + args[2] : args[2];
                    float y2 = rel ? cy + args[3] : args[3];
                    flattenQuad(out, cx, cy, x1, y1, x2, y2);
                    pcx = x1; pcy = y1;
                    cx = x2; cy = y2;
                    break;
                }
                case 'T': {
                    boolean smooth = prevCmd == 'Q' || prevCmd == 'q'
                            || prevCmd == 'T' || prevCmd == 't';
                    float x1 = smooth ? 2 * cx - pcx : cx;
                    float y1 = smooth ? 2 * cy - pcy : cy;
                    float x2 = rel ? cx + args[0] : args[0];
                    float y2 = rel ? cy + args[1] : args[1];
                    flattenQuad(out, cx, cy, x1, y1, x2, y2);
                    pcx = x1; pcy = y1;
                    cx = x2; cy = y2;
                    break;
                }
                case 'A': {
                    float x2 = rel ? cx + args[5] : args[5];
                    float y2 = rel ? cy + args[6] : args[6];
                    flattenArc(out, cx, cy, Math.abs(args[0]), Math.abs(args[1]),
                            args[2], args[3] != 0, args[4] != 0, x2, y2);
                    cx = x2; cy = y2;
                    break;
                }
                default:
                    break;
            }
            prevCmd = cmd;
        }
        return out;
    }

    private static int argCount(char up) {
        switch (up) {
            case 'M': case 'L': case 'T': return 2;
            case 'H': case 'V': return 1;
            case 'C': return 6;
            case 'S': case 'Q': return 4;
            case 'A': return 7;
            default: return 0;
        }
    }

    private static final int CURVE_SEGMENTS = 16;

    private static void flattenCubic(List<Float> out, float x0, float y0,
                                     float x1, float y1, float x2, float y2,
                                     float x3, float y3) {
        for (int i = 1; i <= CURVE_SEGMENTS; i++) {
            float t = i / (float) CURVE_SEGMENTS;
            float u = 1 - t;
            float x = u * u * u * x0 + 3 * u * u * t * x1
                    + 3 * u * t * t * x2 + t * t * t * x3;
            float y = u * u * u * y0 + 3 * u * u * t * y1
                    + 3 * u * t * t * y2 + t * t * t * y3;
            out.add(x);
            out.add(y);
        }
    }

    private static void flattenQuad(List<Float> out, float x0, float y0,
                                    float x1, float y1, float x2, float y2) {
        for (int i = 1; i <= CURVE_SEGMENTS; i++) {
            float t = i / (float) CURVE_SEGMENTS;
            float u = 1 - t;
            out.add(u * u * x0 + 2 * u * t * x1 + t * t * x2);
            out.add(u * u * y0 + 2 * u * t * y1 + t * t * y2);
        }
    }

    /** Elliptical arc, endpoint parameterization (SVG 1.1 F.6.5). */
    private static void flattenArc(List<Float> out, float x1, float y1,
                                   float rx, float ry, float xAxisRotationDeg,
                                   boolean largeArc, boolean sweep,
                                   float x2, float y2) {
        if (rx == 0 || ry == 0 || (x1 == x2 && y1 == y2)) {
            out.add(x2);
            out.add(y2);
            return;
        }
        double phi = Math.toRadians(xAxisRotationDeg % 360.0);
        double cosPhi = Math.cos(phi);
        double sinPhi = Math.sin(phi);
        double dx = (x1 - x2) / 2.0;
        double dy = (y1 - y2) / 2.0;
        double x1p = cosPhi * dx + sinPhi * dy;
        double y1p = -sinPhi * dx + cosPhi * dy;
        double rxd = rx;
        double ryd = ry;
        double lambda = (x1p * x1p) / (rxd * rxd) + (y1p * y1p) / (ryd * ryd);
        if (lambda > 1) {
            double s = Math.sqrt(lambda);
            rxd *= s;
            ryd *= s;
        }
        double num = rxd * rxd * ryd * ryd
                - rxd * rxd * y1p * y1p - ryd * ryd * x1p * x1p;
        double den = rxd * rxd * y1p * y1p + ryd * ryd * x1p * x1p;
        double co = den == 0 ? 0 : Math.sqrt(Math.max(0, num / den));
        if (largeArc == sweep) co = -co;
        double cxp = co * rxd * y1p / ryd;
        double cyp = -co * ryd * x1p / rxd;
        double cx = cosPhi * cxp - sinPhi * cyp + (x1 + x2) / 2.0;
        double cy = sinPhi * cxp + cosPhi * cyp + (y1 + y2) / 2.0;

        double startAngle = angle(1, 0, (x1p - cxp) / rxd, (y1p - cyp) / ryd);
        double delta = angle((x1p - cxp) / rxd, (y1p - cyp) / ryd,
                (-x1p - cxp) / rxd, (-y1p - cyp) / ryd);
        if (!sweep && delta > 0) delta -= 2 * Math.PI;
        if (sweep && delta < 0) delta += 2 * Math.PI;

        int segments = Math.max(4, (int) Math.ceil(Math.abs(delta) / (Math.PI / 12)));
        for (int i = 1; i <= segments; i++) {
            double theta = startAngle + delta * i / segments;
            double ex = rxd * Math.cos(theta);
            double ey = ryd * Math.sin(theta);
            out.add((float) (cosPhi * ex - sinPhi * ey + cx));
            out.add((float) (sinPhi * ex + cosPhi * ey + cy));
        }
    }

    private static double angle(double ux, double uy, double vx, double vy) {
        double dot = ux * vx + uy * vy;
        double len = Math.hypot(ux, uy) * Math.hypot(vx, vy);
        double a = Math.acos(Math.max(-1, Math.min(1, len == 0 ? 1 : dot / len)));
        return (ux * vy - uy * vx) < 0 ? -a : a;
    }

    // ------------------------------------------------------------------
    // Colors and scalar parsing
    // ------------------------------------------------------------------

    /**
     * Parses an SVG paint value to ARGB. "none"/"transparent" give 0;
     * unparseable values (url(#gradient), currentColor, ...) give
     * {@code fallback} so shapes stay visible.
     */
    static int parseColor(String value, int fallback) {
        if (value == null) return fallback;
        String v = value.trim().toLowerCase(Locale.US);
        if (v.isEmpty()) return fallback;
        if (v.equals("none") || v.equals("transparent")) return 0;
        if (v.startsWith("#")) {
            String hex = v.substring(1);
            try {
                if (hex.length() == 3 || hex.length() == 4) {
                    int r = digit(hex.charAt(0)) * 17;
                    int g = digit(hex.charAt(1)) * 17;
                    int b = digit(hex.charAt(2)) * 17;
                    int a = hex.length() == 4 ? digit(hex.charAt(3)) * 17 : 255;
                    return (a << 24) | (r << 16) | (g << 8) | b;
                }
                if (hex.length() == 6 || hex.length() == 8) {
                    long n = Long.parseLong(hex, 16);
                    if (hex.length() == 6) return 0xFF000000 | (int) n;
                    int r = (int) (n >> 24) & 0xFF;
                    int g = (int) (n >> 16) & 0xFF;
                    int b = (int) (n >> 8) & 0xFF;
                    int a = (int) n & 0xFF;
                    return (a << 24) | (r << 16) | (g << 8) | b;
                }
            } catch (NumberFormatException ignored) {
                return fallback;
            }
            return fallback;
        }
        if (v.startsWith("rgb")) {
            List<Float> nums = numbers(v);
            if (nums.size() >= 3) {
                boolean percent = v.contains("%");
                int r = channel(nums.get(0), percent);
                int g = channel(nums.get(1), percent);
                int b = channel(nums.get(2), percent);
                int a = 255;
                if (nums.size() >= 4) {
                    float alpha = nums.get(3);
                    a = Math.round(clamp01(alpha > 1 ? alpha / 100f : alpha) * 255);
                }
                return (a << 24) | (r << 16) | (g << 8) | b;
            }
            return fallback;
        }
        Integer named = NAMED_COLORS.get(v);
        return named != null ? named.intValue() : fallback;
    }

    private static int digit(char c) {
        int d = Character.digit(c, 16);
        if (d < 0) throw new NumberFormatException("bad hex digit " + c);
        return d;
    }

    private static int channel(float v, boolean percent) {
        float scaled = percent ? v * 255f / 100f : v;
        return Math.max(0, Math.min(255, Math.round(scaled)));
    }

    private static final Map<String, Integer> NAMED_COLORS =
            new HashMap<String, Integer>();

    static {
        NAMED_COLORS.put("black", 0xFF000000);
        NAMED_COLORS.put("white", 0xFFFFFFFF);
        NAMED_COLORS.put("red", 0xFFFF0000);
        NAMED_COLORS.put("green", 0xFF008000);
        NAMED_COLORS.put("lime", 0xFF00FF00);
        NAMED_COLORS.put("blue", 0xFF0000FF);
        NAMED_COLORS.put("navy", 0xFF000080);
        NAMED_COLORS.put("teal", 0xFF008080);
        NAMED_COLORS.put("cyan", 0xFF00FFFF);
        NAMED_COLORS.put("aqua", 0xFF00FFFF);
        NAMED_COLORS.put("magenta", 0xFFFF00FF);
        NAMED_COLORS.put("fuchsia", 0xFFFF00FF);
        NAMED_COLORS.put("yellow", 0xFFFFFF00);
        NAMED_COLORS.put("orange", 0xFFFFA500);
        NAMED_COLORS.put("purple", 0xFF800080);
        NAMED_COLORS.put("pink", 0xFFFFC0CB);
        NAMED_COLORS.put("brown", 0xFFA52A2A);
        NAMED_COLORS.put("gray", 0xFF808080);
        NAMED_COLORS.put("grey", 0xFF808080);
        NAMED_COLORS.put("silver", 0xFFC0C0C0);
        NAMED_COLORS.put("maroon", 0xFF800000);
        NAMED_COLORS.put("olive", 0xFF808000);
    }

    private static int withAlpha(int argb, float opacity) {
        if (argb == 0) return 0;
        int a = (argb >>> 24) & 0xFF;
        int na = Math.round(a * clamp01(opacity));
        if (na == 0) return 0;
        return (na << 24) | (argb & 0x00FFFFFF);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static Map<String, String> parseAttrs(String attrText) {
        Map<String, String> attrs = new HashMap<String, String>();
        Matcher m = ATTR.matcher(attrText);
        while (m.find()) {
            String value = m.group(2) != null ? m.group(2)
                    : m.group(3) != null ? m.group(3) : m.group(4);
            attrs.put(localName(m.group(1)), decodeEntities(value == null ? "" : value));
        }
        return attrs;
    }

    /** Length with optional unit (px/pt/pc/mm/cm/in/em); % gives fallback. */
    private static float length(String value, float fallback) {
        if (value == null) return fallback;
        String v = value.trim().toLowerCase(Locale.US);
        if (v.isEmpty() || v.endsWith("%")) return fallback;
        Matcher m = NUMBER.matcher(v);
        if (!m.lookingAt()) return fallback;
        float n = parseFloat(m.group());
        String unit = v.substring(m.end()).trim();
        if (unit.equals("pt")) n *= 96f / 72f;
        else if (unit.equals("pc")) n *= 16f;
        else if (unit.equals("mm")) n *= 96f / 25.4f;
        else if (unit.equals("cm")) n *= 96f / 2.54f;
        else if (unit.equals("in")) n *= 96f;
        else if (unit.equals("em") || unit.equals("rem")) n *= 16f;
        return n;
    }

    private static float number(String value, float fallback) {
        if (value == null) return fallback;
        Matcher m = NUMBER.matcher(value.trim());
        return m.lookingAt() ? parseFloat(m.group()) : fallback;
    }

    private static List<Float> numbers(String text) {
        List<Float> out = new ArrayList<Float>();
        if (text == null) return out;
        Matcher m = NUMBER.matcher(text);
        while (m.find()) {
            out.add(Float.valueOf(parseFloat(m.group())));
        }
        return out;
    }

    private static float parseFloat(String s) {
        try {
            return Float.parseFloat(s);
        } catch (NumberFormatException e) {
            return 0f;
        }
    }

    private static String decodeEntities(String s) {
        if (s == null || s.indexOf('&') < 0) return s == null ? "" : s;
        StringBuilder out = new StringBuilder(s.length());
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '&') {
                int semi = s.indexOf(';', i + 1);
                if (semi > i && semi - i <= 10) {
                    String ent = s.substring(i + 1, semi);
                    String decoded = null;
                    if (ent.equals("amp")) decoded = "&";
                    else if (ent.equals("lt")) decoded = "<";
                    else if (ent.equals("gt")) decoded = ">";
                    else if (ent.equals("quot")) decoded = "\"";
                    else if (ent.equals("apos")) decoded = "'";
                    else if (ent.startsWith("#x") || ent.startsWith("#X")) {
                        decoded = codePoint(ent.substring(2), 16);
                    } else if (ent.startsWith("#")) {
                        decoded = codePoint(ent.substring(1), 10);
                    }
                    if (decoded != null) {
                        out.append(decoded);
                        i = semi + 1;
                        continue;
                    }
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static String codePoint(String digits, int radix) {
        try {
            int cp = Integer.parseInt(digits, radix);
            if (cp < 0 || cp > 0x10FFFF) return null;
            return new String(Character.toChars(cp));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
