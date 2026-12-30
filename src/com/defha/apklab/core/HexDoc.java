package com.defha.apklab.core;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Editable byte document for the hex editor: set/insert/delete with an
 * undo stack of inverse operations (not whole snapshots, so large files
 * stay cheap), text/hex search, and an offset/hex/ascii dump.
 * Plain Java, no Android APIs.
 *
 * <p>Undo is capped at {@link #MAX_UNDO_OPS} operations and
 * {@link #MAX_UNDO_BYTES} of stored deleted bytes; the oldest operations
 * are dropped first. A single delete larger than the byte cap clears the
 * undo history instead of keeping an unbounded copy.
 *
 * <p>{@link #isDirty()} compares the current state identity with the
 * constructor state, so undoing all the way back reports clean, while
 * undo-then-edit-differently correctly reports dirty.
 */
public final class HexDoc {
    static final int MAX_UNDO_OPS = 100;
    static final int MAX_UNDO_BYTES = 8 * 1024 * 1024;

    private byte[] data;
    private final Deque<Op> undoStack = new ArrayDeque<Op>();
    private long undoBytes;
    private long stateId;
    private long nextStateId = 1;
    private final long cleanStateId = 0;

    private static final class Op {
        static final int SET = 0;
        static final int INSERT = 1; // undo: delete len bytes at off
        static final int DELETE = 2; // undo: re-insert saved bytes at off
        int kind;
        int off;
        int oldByte;      // SET
        int len;          // INSERT
        byte[] saved;     // DELETE
        long prevStateId;
    }

    public HexDoc(byte[] data) {
        this.data = data == null ? new byte[0] : copy(data, 0, data.length);
        this.stateId = cleanStateId;
    }

    public int size() {
        return data.length;
    }

    /** A copy; mutating it does not affect the document. */
    public byte[] data() {
        return copy(data, 0, data.length);
    }

    public int byteAt(int off) {
        checkIndex(off);
        return data[off] & 0xff;
    }

    public void setByte(int off, int value) {
        checkIndex(off);
        int v = value & 0xff;
        if ((data[off] & 0xff) == v) return; // no-op: no undo, no dirty
        Op op = new Op();
        op.kind = Op.SET;
        op.off = off;
        op.oldByte = data[off] & 0xff;
        pushUndo(op);
        data[off] = (byte) v;
    }

    /** Inserts at {@code off} (0..size). Null/empty bytes are a no-op. */
    public void insert(int off, byte[] bytes) {
        if (off < 0 || off > data.length) {
            throw new IndexOutOfBoundsException(
                    "موضع الإدراج خارج النطاق: " + off + " (الحجم " + data.length + ")");
        }
        if (bytes == null || bytes.length == 0) return;
        Op op = new Op();
        op.kind = Op.INSERT;
        op.off = off;
        op.len = bytes.length;
        pushUndo(op);
        data = spliceInsert(data, off, bytes);
    }

    /**
     * Deletes {@code len} bytes at {@code off}. A length running past the
     * end is clamped; deleting nothing is a no-op.
     */
    public void delete(int off, int len) {
        if (off < 0 || off > data.length || len < 0) {
            throw new IndexOutOfBoundsException(
                    "موضع الحذف خارج النطاق: " + off + " (الحجم " + data.length + ")");
        }
        int n = Math.min(len, data.length - off);
        if (n <= 0) return;
        Op op = new Op();
        op.kind = Op.DELETE;
        op.off = off;
        op.saved = copy(data, off, n);
        pushUndo(op);
        data = spliceDelete(data, off, n);
    }

    public boolean undo() {
        Op op = undoStack.pollLast();
        if (op == null) return false;
        if (op.saved != null) undoBytes -= op.saved.length;
        switch (op.kind) {
            case Op.SET:
                data[op.off] = (byte) op.oldByte;
                break;
            case Op.INSERT:
                data = spliceDelete(data, op.off, op.len);
                break;
            case Op.DELETE:
                data = spliceInsert(data, op.off, op.saved);
                break;
            default:
                break;
        }
        stateId = op.prevStateId;
        return true;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean isDirty() {
        return stateId != cleanStateId;
    }

    /**
     * First index of the UTF-8 encoding of {@code text} at or after
     * {@code from}, or -1. Empty/null text never matches.
     */
    public int searchText(String text, int from) {
        if (text == null || text.length() == 0) return -1;
        byte[] pattern;
        try {
            pattern = text.getBytes("UTF-8");
        } catch (Exception ex) {
            return -1;
        }
        return searchBytes(pattern, from);
    }

    /**
     * First index of a hex byte pattern at or after {@code from}, or -1.
     * Accepts "de ad be ef", "deadbeef", an optional 0x prefix, and
     * , : - separators. Invalid or odd-length hex returns -1.
     */
    public int searchHex(String hex, int from) {
        byte[] pattern = parseHex(hex);
        if (pattern == null || pattern.length == 0) return -1;
        return searchBytes(pattern, from);
    }

    /**
     * Classic dump lines: 8-digit hex offset, 16 hex bytes, ascii gutter
     * (printable ASCII as-is, everything else '.'). Offset/length are
     * clamped to the document; an empty range yields "".
     */
    public String dump(int offset, int maxBytes) {
        int start = Math.max(0, Math.min(offset, data.length));
        int end = (int) Math.min((long) data.length,
                (long) start + Math.max(0, maxBytes));
        StringBuilder sb = new StringBuilder();
        for (int line = start; line < end; line += 16) {
            int n = Math.min(16, end - line);
            sb.append(String.format(java.util.Locale.US, "%08x  ", line));
            for (int i = 0; i < 16; i++) {
                if (i < n) {
                    sb.append(String.format(java.util.Locale.US, "%02x ",
                            data[line + i] & 0xff));
                } else {
                    sb.append("   ");
                }
                if (i == 7) sb.append(' ');
            }
            sb.append(" |");
            for (int i = 0; i < n; i++) {
                int c = data[line + i] & 0xff;
                sb.append(c >= 0x20 && c < 0x7f ? (char) c : '.');
            }
            sb.append('|');
            if (line + n < end) sb.append('\n');
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------

    private void pushUndo(Op op) {
        op.prevStateId = stateId;
        stateId = nextStateId++;
        int savedLen = op.saved == null ? 0 : op.saved.length;
        if (savedLen > MAX_UNDO_BYTES) {
            // cannot keep this inverse op within the cap; older ops refer
            // to the pre-delete layout, so history must go entirely
            undoStack.clear();
            undoBytes = 0;
            return;
        }
        undoStack.addLast(op);
        undoBytes += savedLen;
        while (undoStack.size() > MAX_UNDO_OPS || undoBytes > MAX_UNDO_BYTES) {
            Op dropped = undoStack.pollFirst();
            if (dropped == null) break;
            if (dropped.saved != null) undoBytes -= dropped.saved.length;
        }
    }

    private void checkIndex(int off) {
        if (off < 0 || off >= data.length) {
            throw new IndexOutOfBoundsException(
                    "الإزاحة خارج النطاق: " + off + " (الحجم " + data.length + ")");
        }
    }

    /** KMP search so pathological patterns on large files stay linear. */
    private int searchBytes(byte[] pattern, int from) {
        int start = Math.max(0, from);
        if (pattern.length == 0 || start > data.length - pattern.length) {
            return -1;
        }
        int[] fail = new int[pattern.length];
        for (int i = 1, k = 0; i < pattern.length; i++) {
            while (k > 0 && pattern[i] != pattern[k]) k = fail[k - 1];
            if (pattern[i] == pattern[k]) k++;
            fail[i] = k;
        }
        for (int i = start, k = 0; i < data.length; i++) {
            while (k > 0 && data[i] != pattern[k]) k = fail[k - 1];
            if (data[i] == pattern[k]) k++;
            if (k == pattern.length) return i - pattern.length + 1;
        }
        return -1;
    }

    private static byte[] parseHex(String hex) {
        if (hex == null) return null;
        StringBuilder digits = new StringBuilder();
        String s = hex.trim();
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r'
                    || c == ',' || c == ':' || c == '-' || c == '_') {
                continue;
            }
            if (Character.digit(c, 16) < 0) return null;
            digits.append(c);
        }
        if (digits.length() == 0 || (digits.length() & 1) != 0) return null;
        byte[] out = new byte[digits.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(
                    digits.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static byte[] copy(byte[] src, int off, int len) {
        byte[] out = new byte[len];
        System.arraycopy(src, off, out, 0, len);
        return out;
    }

    private static byte[] spliceInsert(byte[] src, int off, byte[] bytes) {
        byte[] out = new byte[src.length + bytes.length];
        System.arraycopy(src, 0, out, 0, off);
        System.arraycopy(bytes, 0, out, off, bytes.length);
        System.arraycopy(src, off, out, off + bytes.length, src.length - off);
        return out;
    }

    private static byte[] spliceDelete(byte[] src, int off, int len) {
        byte[] out = new byte[src.length - len];
        System.arraycopy(src, 0, out, 0, off);
        System.arraycopy(src, off + len, out, off, src.length - off - len);
        return out;
    }
}
