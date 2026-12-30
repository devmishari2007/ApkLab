package com.defha.apklab.core;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * ELF file inspection and a basic AArch64 disassembler, pure Java with
 * no Android APIs, for looking inside .so files from an APK.
 *
 * <p>{@link #parse(byte[])} reads ELF32/ELF64 in either byte order:
 * header, section headers (with names from .shstrtab), symbols from
 * .symtab/.dynsym (capped at {@link #MAX_SYMBOLS}, de-duplicated), and
 * printable strings from .rodata (capped at {@link #MAX_STRINGS}).
 * A truncated header or bad magic throws; damaged section/symbol
 * tables are tolerated as far as possible instead of failing the
 * whole parse.
 *
 * <p>{@link #disasmArm64(int, long)} decodes the common integer
 * instruction set (branches, moves, arithmetic, loads/stores, pairs,
 * adr/adrp, svc, logical/bitfield basics). Anything else — SIMD/FP,
 * atomics, system instructions — is rendered as {@code .word 0x........}
 * so a listing stays aligned and honest.
 */
public final class ElfTools {

    public static final int MAX_SYMBOLS = 5000;
    public static final int MAX_STRINGS = 1000;
    private static final int MAX_STRING_CHARS = 512;

    private ElfTools() {
    }

    /** One section header. */
    public static class Section {
        public String name = "";
        public long type;
        public long offset;
        public long size;
        public long addr;
        public int flags;
        /** sh_link (e.g. a symbol table's string table index). */
        public int link;
        /** sh_entsize (entry size for tables). */
        public long entsize;
    }

    /** One named symbol from .symtab/.dynsym. */
    public static class Symbol {
        public String name = "";
        public long value;
        public long size;
        /** st_info: bind in the high nibble, type in the low nibble. */
        public int info;

        public int bind() { return (info >> 4) & 0xF; }
        public int type() { return info & 0xF; }
    }

    /** A parsed ELF file. */
    public static class Elf {
        public boolean is64;
        public boolean littleEndian;
        /** e_machine (183 = AArch64, 40 = ARM, 62 = x86-64, 3 = x86). */
        public int machine;
        /** e_type (1 = relocatable, 2 = executable, 3 = shared object). */
        public int type;
        public long entry;
        public final List<Section> sections = new ArrayList<Section>();
        public final List<Symbol> symbols = new ArrayList<Symbol>();
        public final List<String> strings = new ArrayList<String>();

        /** Short Arabic summary for display in the app. */
        public String describeArabic() {
            StringBuilder sb = new StringBuilder();
            sb.append("ملف ELF ").append(is64 ? "64" : "32").append(" بت");
            sb.append(" — ").append(typeNameArabic(type)).append('\n');
            sb.append("المعمارية: ").append(machineName(machine))
                    .append(" (").append(machine).append(")\n");
            sb.append("ترتيب البايتات: ")
                    .append(littleEndian ? "Little Endian" : "Big Endian").append('\n');
            sb.append("نقطة الدخول: 0x").append(Long.toHexString(entry)).append('\n');
            sb.append("الأقسام: ").append(sections.size())
                    .append("، الرموز: ").append(symbols.size())
                    .append("، النصوص: ").append(strings.size()).append('\n');
            for (Section s : sections) {
                if (s.name == null || s.name.isEmpty()) continue;
                sb.append("• ").append(s.name)
                        .append(" — ").append(s.size).append(" بايت");
                if (s.addr != 0) {
                    sb.append(" @ 0x").append(Long.toHexString(s.addr));
                }
                sb.append('\n');
            }
            return sb.toString().trim();
        }
    }

    private static String typeNameArabic(int type) {
        switch (type) {
            case 0: return "نوع غير محدد";
            case 1: return "ملف قابل لإعادة التوطين (object)";
            case 2: return "ملف تنفيذي";
            case 3: return "مكتبة مشتركة (.so)";
            case 4: return "تفريغ ذاكرة (core)";
            default: return "نوع " + type;
        }
    }

    /** Human-readable e_machine name. */
    public static String machineName(int machine) {
        switch (machine) {
            case 0: return "غير محددة";
            case 2: return "SPARC";
            case 3: return "x86";
            case 8: return "MIPS";
            case 20: return "PowerPC";
            case 21: return "PowerPC64";
            case 40: return "ARM";
            case 42: return "SuperH";
            case 50: return "IA-64";
            case 62: return "x86-64";
            case 75: return "VAX";
            case 87: return "NEC V850";
            case 88: return "M32R";
            case 106: return "Blackfin";
            case 140: return "Tensilica Xtensa";
            case 164: return "QNP";
            case 165: return "8051";
            case 175: return "CSR Kalimba";
            case 183: return "AArch64";
            case 188: return "TilePro";
            case 191: return "CUDA";
            case 195: return "ARCv2";
            case 243: return "RISC-V";
            case 252: return "BPF";
            default: return "معمارية " + machine;
        }
    }

    // ------------------------------------------------------------------
    // ELF parsing
    // ------------------------------------------------------------------

    /**
     * Parses an ELF image.
     *
     * @throws Exception on bad magic, unknown class/encoding, or a
     *                   truncated ELF header
     */
    public static Elf parse(byte[] data) throws Exception {
        if (data == null) throw new Exception("لا توجد بيانات");
        if (data.length < 16
                || data[0] != 0x7F || data[1] != 'E'
                || data[2] != 'L' || data[3] != 'F') {
            throw new Exception("ليس ملف ELF (التوقيع غير صحيح)");
        }
        Elf elf = new Elf();
        int eiClass = data[4] & 0xFF;
        int eiData = data[5] & 0xFF;
        if (eiClass != 1 && eiClass != 2) {
            throw new Exception("صنف ELF غير معروف: " + eiClass);
        }
        if (eiData != 1 && eiData != 2) {
            throw new Exception("ترتيب بايتات ELF غير معروف: " + eiData);
        }
        elf.is64 = eiClass == 2;
        elf.littleEndian = eiData == 1;
        Reader r = new Reader(data, elf.littleEndian);

        int headerSize = elf.is64 ? 64 : 52;
        if (data.length < headerSize) {
            throw new Exception("ترويسة ELF مقطوعة");
        }
        elf.type = r.u16(16);
        elf.machine = r.u16(18);
        long shoff;
        int shentsize;
        int shnum;
        int shstrndx;
        if (elf.is64) {
            elf.entry = r.u64(24);
            shoff = r.u64(40);
            shentsize = r.u16(58);
            shnum = r.u16(60);
            shstrndx = r.u16(62);
        } else {
            elf.entry = r.u32(24);
            shoff = r.u32(32);
            shentsize = r.u16(46);
            shnum = r.u16(48);
            shstrndx = r.u16(50);
        }

        readSections(elf, r, shoff, shentsize, shnum, shstrndx);
        readSymbols(elf, r);
        readStrings(elf, data);
        return elf;
    }

    private static void readSections(Elf elf, Reader r, long shoff,
                                     int shentsize, int shnum, int shstrndx) {
        if (shoff <= 0 || shoff >= r.length) return;
        int expected = elf.is64 ? 64 : 40;
        if (shentsize < expected) shentsize = expected;

        // Extended numbering: real counts hide in section header 0.
        if ((shnum == 0 || shstrndx == 0xFFFF) && shoff + shentsize <= r.length) {
            Section zero = readSectionHeader(elf, r, shoff);
            if (shnum == 0) shnum = (int) Math.min(zero.size, 100000);
            if (shstrndx == 0xFFFF) shstrndx = zero.link;
        }
        if (shnum <= 0) return;
        shnum = Math.min(shnum, 100000);

        long[] nameOffsets = new long[shnum];
        for (int i = 0; i < shnum; i++) {
            long off = shoff + (long) i * shentsize;
            if (off + expected > r.length) break;
            Section s = readSectionHeader(elf, r, off);
            nameOffsets[i] = elf.is64 ? r.u32(off) : r.u32(off);
            elf.sections.add(s);
        }
        if (shstrndx >= 0 && shstrndx < elf.sections.size()) {
            Section str = elf.sections.get(shstrndx);
            for (int i = 0; i < elf.sections.size(); i++) {
                elf.sections.get(i).name =
                        readCString(r.data, str.offset, str.size, nameOffsets[i]);
            }
        }
    }

    private static Section readSectionHeader(Elf elf, Reader r, long off) {
        Section s = new Section();
        if (elf.is64) {
            s.type = r.u32(off + 4);
            s.flags = (int) r.u64(off + 8);
            s.addr = r.u64(off + 16);
            s.offset = r.u64(off + 24);
            s.size = r.u64(off + 32);
            s.link = (int) r.u32(off + 40);
            s.entsize = r.u64(off + 56);
        } else {
            s.type = r.u32(off + 4);
            s.flags = (int) r.u32(off + 8);
            s.addr = r.u32(off + 12);
            s.offset = r.u32(off + 16);
            s.size = r.u32(off + 20);
            s.link = (int) r.u32(off + 24);
            s.entsize = r.u32(off + 36);
        }
        return s;
    }

    private static final long SHT_SYMTAB = 2;
    private static final long SHT_DYNSYM = 11;

    private static void readSymbols(Elf elf, Reader r) {
        Set<String> seen = new HashSet<String>();
        for (Section s : elf.sections) {
            if (elf.symbols.size() >= MAX_SYMBOLS) break;
            if (s.type != SHT_SYMTAB && s.type != SHT_DYNSYM) continue;
            if (s.link < 0 || s.link >= elf.sections.size()) continue;
            Section strtab = elf.sections.get(s.link);
            int entsize = (int) s.entsize;
            int expected = elf.is64 ? 24 : 16;
            if (entsize < expected) entsize = expected;
            long count = s.size / entsize;
            for (long i = 0; i < count && elf.symbols.size() < MAX_SYMBOLS; i++) {
                long off = s.offset + i * entsize;
                if (off < 0 || off + expected > r.length) break;
                Symbol sym = new Symbol();
                long nameOff;
                if (elf.is64) {
                    nameOff = r.u32(off);
                    sym.info = r.u8(off + 4);
                    sym.value = r.u64(off + 8);
                    sym.size = r.u64(off + 16);
                } else {
                    nameOff = r.u32(off);
                    sym.value = r.u32(off + 4);
                    sym.size = r.u32(off + 8);
                    sym.info = r.u8(off + 12);
                }
                if (nameOff == 0) continue;
                sym.name = readCString(r.data, strtab.offset, strtab.size, nameOff);
                if (sym.name.isEmpty()) continue;
                String key = sym.name + "@" + sym.value;
                if (!seen.add(key)) continue;
                elf.symbols.add(sym);
            }
        }
    }

    /** Printable runs (>= 4 chars) from .rodata* sections, ASCII + UTF-8. */
    private static void readStrings(Elf elf, byte[] data) {
        for (Section s : elf.sections) {
            if (elf.strings.size() >= MAX_STRINGS) break;
            if (s.name == null || !s.name.startsWith(".rodata")) continue;
            long start = Math.max(0, s.offset);
            long end = Math.min(data.length, s.offset + s.size);
            if (end <= start) continue;
            StringBuilder cur = new StringBuilder();
            long i = start;
            while (i < end && elf.strings.size() < MAX_STRINGS) {
                int b = data[(int) i] & 0xFF;
                if (b >= 0x20 && b <= 0x7E) {
                    cur.append((char) b);
                    i++;
                } else if (b >= 0xC2) {
                    int seqLen = utf8SeqLen(b);
                    String decoded = seqLen > 0
                            ? decodeUtf8(data, i, Math.min(end, i + seqLen)) : null;
                    if (decoded != null) {
                        cur.append(decoded);
                        i += seqLen;
                    } else {
                        flushString(elf, cur);
                        i++;
                    }
                } else {
                    flushString(elf, cur);
                    i++;
                }
                if (cur.length() > MAX_STRING_CHARS) flushString(elf, cur);
            }
            flushString(elf, cur);
        }
    }

    private static void flushString(Elf elf, StringBuilder cur) {
        if (cur.length() >= 4 && elf.strings.size() < MAX_STRINGS) {
            String s = cur.toString().trim();
            if (s.length() >= 4) elf.strings.add(s);
        }
        cur.setLength(0);
    }

    private static int utf8SeqLen(int lead) {
        if (lead >= 0xC2 && lead <= 0xDF) return 2;
        if (lead >= 0xE0 && lead <= 0xEF) return 3;
        if (lead >= 0xF0 && lead <= 0xF4) return 4;
        return 0;
    }

    private static String decodeUtf8(byte[] data, long off, long end) {
        int len = (int) (end - off);
        if (len <= 0) return null;
        for (int i = 1; i < len; i++) {
            int b = data[(int) off + i] & 0xFF;
            if (b < 0x80 || b > 0xBF) return null;
        }
        try {
            String s = new String(data, (int) off, len, "UTF-8");
            return s.indexOf('\uFFFD') >= 0 ? null : s;
        } catch (UnsupportedEncodingException e) {
            return null;
        }
    }

    private static String readCString(byte[] data, long tableOff,
                                      long tableSize, long nameOff) {
        long start = tableOff + nameOff;
        long limit = Math.min(data.length, tableOff + tableSize);
        if (start < 0 || start >= limit) return "";
        long end = start;
        while (end < limit && data[(int) end] != 0) end++;
        try {
            return new String(data, (int) start, (int) (end - start), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }

    /** Endian-aware primitive reader; out-of-range reads return 0. */
    private static class Reader {
        final byte[] data;
        final int length;
        final boolean le;

        Reader(byte[] data, boolean le) {
            this.data = data;
            this.length = data.length;
            this.le = le;
        }

        int u8(long off) {
            return (off < 0 || off >= length) ? 0 : data[(int) off] & 0xFF;
        }

        int u16(long off) {
            if (le) return u8(off) | (u8(off + 1) << 8);
            return (u8(off) << 8) | u8(off + 1);
        }

        long u32(long off) {
            if (le) {
                return u8(off) | (u8(off + 1) << 8)
                        | ((long) u8(off + 2) << 16) | ((long) u8(off + 3) << 24);
            }
            return ((long) u8(off) << 24) | (u8(off + 1) << 16)
                    | (u8(off + 2) << 8) | u8(off + 3);
        }

        long u64(long off) {
            long v = 0;
            if (le) {
                for (int i = 7; i >= 0; i--) v = (v << 8) | u8(off + i);
            } else {
                for (int i = 0; i < 8; i++) v = (v << 8) | u8(off + i);
            }
            return v;
        }
    }

    // ------------------------------------------------------------------
    // AArch64 disassembly
    // ------------------------------------------------------------------

    private static final String[] COND = {
            "eq", "ne", "hs", "lo", "mi", "pl", "vs", "vc",
            "hi", "ls", "ge", "lt", "gt", "le", "al", "nv"
    };
    private static final String[] SHIFT = {"lsl", "lsr", "asr", "ror"};

    /** Register name; reg 31 is sp/wsp or xzr/wzr depending on context. */
    private static String reg(int n, boolean is64, boolean spAllowed) {
        if (n == 31) {
            return spAllowed ? (is64 ? "sp" : "wsp") : (is64 ? "xzr" : "wzr");
        }
        return (is64 ? "x" : "w") + n;
    }

    private static long signExtend(long value, int bits) {
        long shift = 64 - bits;
        return (value << shift) >> shift;
    }

    private static String hex(long v) {
        return "0x" + Long.toHexString(v);
    }

    /**
     * Disassembles one AArch64 instruction word at {@code addr}
     * (addr is used for branch/adr targets). Unknown encodings yield
     * {@code .word 0x........}.
     */
    public static String disasmArm64(int insn, long addr) {
        int rd = insn & 0x1F;
        int rn = (insn >> 5) & 0x1F;
        int rm = (insn >> 16) & 0x1F;
        boolean sf = (insn & 0x80000000) != 0;

        // --- Fixed / hint / exception space ---------------------------
        if (insn == 0xD503201F) return "nop";
        if ((insn & 0xFFFFF01F) == 0xD503201F) { // hint #imm
            int hint = (insn >> 5) & 0x7F;
            switch (hint) {
                case 1: return "yield";
                case 2: return "wfe";
                case 3: return "wfi";
                case 4: return "sev";
                case 5: return "sevl";
                case 25: return "paciasp";
                case 27: return "pacibsp";
                case 29: return "autiasp";
                case 31: return "autibsp";
                case 32: return "bti";
                case 34: return "bti c";
                case 36: return "bti j";
                case 38: return "bti jc";
                default: return "hint #" + hint;
            }
        }
        if ((insn & 0xFFE0001F) == 0xD4000001) return "svc #" + ((insn >> 5) & 0xFFFF);
        if ((insn & 0xFFE0001F) == 0xD4000002) return "hvc #" + ((insn >> 5) & 0xFFFF);
        if ((insn & 0xFFE0001F) == 0xD4000003) return "smc #" + ((insn >> 5) & 0xFFFF);
        if ((insn & 0xFFE0001F) == 0xD4200000) return "brk #" + ((insn >> 5) & 0xFFFF);
        if ((insn & 0xFFFFFC1F) == 0xD65F0000) {
            return rn == 30 ? "ret" : "ret " + reg(rn, true, false);
        }
        if ((insn & 0xFFFFFC1F) == 0xD61F0000) return "br " + reg(rn, true, false);
        if ((insn & 0xFFFFFC1F) == 0xD63F0000) return "blr " + reg(rn, true, false);
        if (insn == 0xD69F03E0) return "eret";

        // --- Branches ---------------------------------------------------
        int top6 = (insn >>> 26) & 0x3F;
        if (top6 == 0x05 || top6 == 0x25) { // b / bl imm26
            long target = addr + (signExtend(insn & 0x3FFFFFF, 26) << 2);
            return (top6 == 0x05 ? "b " : "bl ") + hex(target);
        }
        if ((insn & 0xFF000010) == 0x54000000) { // b.cond imm19
            long target = addr + (signExtend((insn >> 5) & 0x7FFFF, 19) << 2);
            return "b." + COND[insn & 0xF] + " " + hex(target);
        }
        if ((insn & 0x7F000000) == 0x34000000 || (insn & 0x7F000000) == 0x35000000) {
            long target = addr + (signExtend((insn >> 5) & 0x7FFFF, 19) << 2);
            return ((insn & 0x01000000) != 0 ? "cbnz " : "cbz ")
                    + reg(rd, sf, false) + ", " + hex(target);
        }
        if ((insn & 0x7F000000) == 0x36000000 || (insn & 0x7F000000) == 0x37000000) {
            int bit = ((insn >>> 26) & 0x20) | ((insn >> 19) & 0x1F);
            long target = addr + (signExtend((insn >> 5) & 0x3FFF, 14) << 2);
            return ((insn & 0x01000000) != 0 ? "tbnz " : "tbz ")
                    + reg(rd, bit >= 32 || sf, false) + ", #" + bit + ", " + hex(target);
        }

        // --- adr / adrp -------------------------------------------------
        if ((insn & 0x1F000000) == 0x10000000) {
            long imm = signExtend((((long) (insn >> 5) & 0x7FFFF) << 2)
                    | ((insn >> 29) & 0x3), 21);
            if (sf) { // adrp
                long target = (addr & ~0xFFFL) + (imm << 12);
                return "adrp " + reg(rd, true, false) + ", " + hex(target);
            }
            return "adr " + reg(rd, true, false) + ", " + hex(addr + imm);
        }

        // --- mov wide ---------------------------------------------------
        if ((insn & 0x1F800000) == 0x12800000) {
            int opc = (insn >> 29) & 0x3;
            if (opc != 1) {
                String name = opc == 0 ? "movn" : opc == 2 ? "movz" : "movk";
                int hw = (insn >> 21) & 0x3;
                int imm16 = (insn >> 5) & 0xFFFF;
                String s = name + " " + reg(rd, sf, false) + ", #" + hex(imm16);
                if (hw != 0) s += ", lsl #" + (hw * 16);
                return s;
            }
        }

        // --- add/sub immediate -----------------------------------------
        if ((insn & 0x1F800000) == 0x11000000) {
            boolean sub = (insn & 0x40000000) != 0;
            boolean setFlags = (insn & 0x20000000) != 0;
            int imm = (insn >> 10) & 0xFFF;
            if ((insn & 0x00400000) != 0) imm <<= 12;
            if (setFlags && rd == 31) {
                return (sub ? "cmp " : "cmn ") + reg(rn, sf, true) + ", #" + imm;
            }
            if (!sub && !setFlags && imm == 0 && (rd == 31 || rn == 31)) {
                return "mov " + reg(rd, sf, true) + ", " + reg(rn, sf, true);
            }
            return (sub ? "sub" : "add") + (setFlags ? "s " : " ")
                    + reg(rd, sf, !setFlags) + ", " + reg(rn, sf, true)
                    + ", #" + imm;
        }

        // --- logical immediate -----------------------------------------
        if ((insn & 0x1F800000) == 0x12000000) {
            int opc = (insn >> 29) & 0x3;
            long imm = decodeBitmaskImm(sf, (insn >> 22) & 1,
                    (insn >> 16) & 0x3F, (insn >> 10) & 0x3F);
            if (imm >= 0) {
                String[] names = {"and", "orr", "eor", "ands"};
                if (opc == 3 && rd == 31) {
                    return "tst " + reg(rn, sf, false) + ", #" + hex(imm);
                }
                if (opc == 1 && rn == 31) {
                    return "mov " + reg(rd, sf, true) + ", #" + hex(imm);
                }
                return names[opc] + " " + reg(rd, sf, opc != 3) + ", "
                        + reg(rn, sf, false) + ", #" + hex(imm);
            }
        }

        // --- bitfield / extract (common aliases only) ------------------
        if ((insn & 0x1F800000) == 0x13000000) { // sbfm/bfm/ubfm: bits28-23 = 100110
            // sbfm / bfm / ubfm family: report the base mnemonic.
            int opc = (insn >> 29) & 0x3;
            String name = opc == 0 ? "sbfm" : opc == 1 ? "bfm" : "ubfm";
            int immr = (insn >> 16) & 0x3F;
            int imms = (insn >> 10) & 0x3F;
            if (opc == 2 && imms == 7 && immr == 0) {
                return (sf ? "uxtb " : "uxtb ") + reg(rd, sf, false)
                        + ", " + reg(rn, false, false);
            }
            if (opc == 2 && imms == 15 && immr == 0) {
                return "uxth " + reg(rd, sf, false) + ", " + reg(rn, false, false);
            }
            if (opc == 2 && imms == 31 && immr == 0 && sf) {
                return "uxtw " + reg(rd, true, false) + ", " + reg(rn, false, false);
            }
            if (opc == 0 && imms == 7 && immr == 0) {
                return "sxtb " + reg(rd, sf, false) + ", " + reg(rn, false, false);
            }
            if (opc == 0 && imms == 15 && immr == 0) {
                return "sxth " + reg(rd, sf, false) + ", " + reg(rn, false, false);
            }
            if (opc == 0 && imms == 31 && immr == 0 && sf) {
                return "sxtw " + reg(rd, true, false) + ", " + reg(rn, false, false);
            }
            return name + " " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", #" + immr + ", #" + imms;
        }

        // --- add/sub shifted & extended register -----------------------
        if ((insn & 0x1F200000) == 0x0B000000) {
            boolean sub = (insn & 0x40000000) != 0;
            boolean setFlags = (insn & 0x20000000) != 0;
            int shiftType = (insn >> 22) & 0x3;
            int imm6 = (insn >> 10) & 0x3F;
            String base = (sub ? "sub" : "add") + (setFlags ? "s" : "");
            if (setFlags && rd == 31) {
                return (sub ? "cmp " : "cmn ") + reg(rn, sf, false) + ", "
                        + reg(rm, sf, false) + shiftSuffix(shiftType, imm6);
            }
            if (sub && !setFlags && rn == 31) {
                return "neg " + reg(rd, sf, false) + ", " + reg(rm, sf, false)
                        + shiftSuffix(shiftType, imm6);
            }
            return base + " " + reg(rd, sf, !setFlags) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false) + shiftSuffix(shiftType, imm6);
        }
        if ((insn & 0x1FE00000) == 0x0B200000) { // add/sub extended register
            boolean sub = (insn & 0x40000000) != 0;
            boolean setFlags = (insn & 0x20000000) != 0;
            int option = (insn >> 13) & 0x7;
            int imm3 = (insn >> 10) & 0x7;
            String[] ext = {"uxtb", "uxth", "uxtw", "uxtx",
                    "sxtb", "sxth", "sxtw", "sxtx"};
            boolean rm64 = sf && (option == 3 || option == 7);
            String operand = reg(rm, rm64, false) + ", " + ext[option]
                    + (imm3 != 0 ? " #" + imm3 : "");
            if (setFlags && rd == 31) {
                return (sub ? "cmp " : "cmn ") + reg(rn, sf, true) + ", " + operand;
            }
            return (sub ? "sub" : "add") + (setFlags ? "s " : " ")
                    + reg(rd, sf, !setFlags) + ", " + reg(rn, sf, true)
                    + ", " + operand;
        }

        // --- logical shifted register ----------------------------------
        if ((insn & 0x1F000000) == 0x0A000000) {
            int opc = (insn >> 29) & 0x3;
            boolean invert = (insn & 0x00200000) != 0;
            int shiftType = (insn >> 22) & 0x3;
            int imm6 = (insn >> 10) & 0x3F;
            String[] plain = {"and", "orr", "eor", "ands"};
            String[] inverted = {"bic", "orn", "eon", "bics"};
            String name = invert ? inverted[opc] : plain[opc];
            if (!invert && opc == 1 && rn == 31 && shiftType == 0 && imm6 == 0) {
                return "mov " + reg(rd, sf, false) + ", " + reg(rm, sf, false);
            }
            if (invert && opc == 1 && rn == 31 && shiftType == 0 && imm6 == 0) {
                return "mvn " + reg(rd, sf, false) + ", " + reg(rm, sf, false);
            }
            if (!invert && opc == 3 && rd == 31) {
                return "tst " + reg(rn, sf, false) + ", " + reg(rm, sf, false)
                        + shiftSuffix(shiftType, imm6);
            }
            return name + " " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false) + shiftSuffix(shiftType, imm6);
        }

        // --- multiply / divide / variable shifts -----------------------
        if ((insn & 0x1F000000) == 0x1B000000) { // madd/msub
            int ra = (insn >> 10) & 0x1F;
            boolean sub = (insn & 0x8000) != 0;
            if (!sub && ra == 31) {
                return "mul " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                        + ", " + reg(rm, sf, false);
            }
            if (sub && ra == 31) {
                return "mneg " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                        + ", " + reg(rm, sf, false);
            }
            return (sub ? "msub " : "madd ") + reg(rd, sf, false) + ", "
                    + reg(rn, sf, false) + ", " + reg(rm, sf, false)
                    + ", " + reg(ra, sf, false);
        }
        if ((insn & 0x7FE0FC00) == 0x1AC00800) {
            return "udiv " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false);
        }
        if ((insn & 0x7FE0FC00) == 0x1AC00C00) {
            return "sdiv " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false);
        }
        if ((insn & 0x7FE0FC00) == 0x1AC02000) {
            return "lsl " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false);
        }
        if ((insn & 0x7FE0FC00) == 0x1AC02400) {
            return "lsr " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false);
        }
        if ((insn & 0x7FE0FC00) == 0x1AC02800) {
            return "asr " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false);
        }

        // --- conditional select -----------------------------------------
        if ((insn & 0x1FE00000) == 0x1A800000) {
            int cond = (insn >> 12) & 0xF;
            int op2 = (insn >> 10) & 0x3;
            boolean op = (insn & 0x40000000) != 0;
            // (op,op2): csel (0,0), csinc (0,1), csinv (1,0), csneg (1,1)
            String name = !op ? (op2 == 0 ? "csel" : "csinc")
                    : (op2 == 0 ? "csinv" : "csneg");
            if (op2 > 1) return word(insn);
            if (name.equals("csinc") && rn == 31 && rm == 31) {
                return "cset " + reg(rd, sf, false) + ", " + COND[cond ^ 1];
            }
            return name + " " + reg(rd, sf, false) + ", " + reg(rn, sf, false)
                    + ", " + reg(rm, sf, false) + ", " + COND[cond];
        }

        // --- load literal ------------------------------------------------
        if ((insn & 0x3F000000) == 0x18000000) {
            int opc = (insn >> 30) & 0x3;
            long target = addr + (signExtend((insn >> 5) & 0x7FFFF, 19) << 2);
            if (opc == 0) return "ldr " + reg(rd, false, false) + ", " + hex(target);
            if (opc == 1) return "ldr " + reg(rd, true, false) + ", " + hex(target);
            if (opc == 2) return "ldrsw " + reg(rd, true, false) + ", " + hex(target);
            return "prfm #" + rd + ", " + hex(target);
        }

        // --- load/store pair --------------------------------------------
        if ((insn & 0x3A000000) == 0x28000000 && (insn & 0x04000000) == 0) {
            int opc = (insn >> 30) & 0x3;
            int mode = (insn >> 23) & 0x3;
            boolean load = (insn & 0x00400000) != 0;
            if (mode != 0 && opc != 3 && (load || opc != 1)) {
                boolean is64Pair = opc != 0;
                int scale = is64Pair ? 3 : 2;
                long imm = signExtend((insn >> 15) & 0x7F, 7) << scale;
                int rt2 = (insn >> 10) & 0x1F;
                String name = load ? (opc == 1 ? "ldpsw" : "ldp") : "stp";
                String regs = reg(rd, is64Pair, false) + ", "
                        + reg(rt2, is64Pair, false);
                String base = reg(rn, true, true);
                if (mode == 1) { // post-index
                    return name + " " + regs + ", [" + base + "], #" + imm;
                }
                if (mode == 3) { // pre-index
                    return name + " " + regs + ", [" + base + ", #" + imm + "]!";
                }
                return name + " " + regs + ", [" + base
                        + (imm != 0 ? ", #" + imm : "") + "]";
            }
        }

        // --- load/store unsigned immediate ------------------------------
        if ((insn & 0x3F000000) == 0x39000000) {
            int size = (insn >> 30) & 0x3;
            int opc = (insn >> 22) & 0x3;
            long imm = ((long) ((insn >> 10) & 0xFFF)) << size;
            String name = loadStoreName(size, opc, false);
            if (name != null) {
                boolean rt64 = opc == 2 || size == 3;
                return name + " " + reg(rd, rt64, false) + ", ["
                        + reg(rn, true, true)
                        + (imm != 0 ? ", #" + imm : "") + "]";
            }
        }

        // --- load/store unscaled / pre / post / register ----------------
        if ((insn & 0x3F000000) == 0x38000000) {
            int size = (insn >> 30) & 0x3;
            int opc = (insn >> 22) & 0x3;
            int mode = (insn >> 10) & 0x3;
            String name = loadStoreName(size, opc, mode == 0);
            if (name != null) {
                boolean rt64 = opc == 2 || size == 3;
                String rt = reg(rd, rt64, false);
                String base = reg(rn, true, true);
                if (mode == 2) { // register offset
                    int option = (insn >> 13) & 0x7;
                    boolean shift = (insn & 0x1000) != 0;
                    String[] ext = {"uxtw", "lsl", "sxtw", "sxtx"};
                    // option: 010 uxtw, 011 lsl, 110 sxtw, 111 sxtx
                    String extName;
                    boolean rm64;
                    switch (option) {
                        case 2: extName = ext[0]; rm64 = false; break;
                        case 3: extName = ext[1]; rm64 = true; break;
                        case 6: extName = ext[2]; rm64 = false; break;
                        case 7: extName = ext[3]; rm64 = true; break;
                        default: return word(insn);
                    }
                    String s = name + " " + rt + ", [" + base + ", "
                            + reg(rm, rm64, false);
                    if (option != 3 || shift) {
                        s += ", " + extName + (shift ? " #" + size : "");
                    }
                    return s + "]";
                }
                long imm9 = signExtend((insn >> 12) & 0x1FF, 9);
                if (mode == 0) { // unscaled
                    return name + " " + rt + ", [" + base
                            + (imm9 != 0 ? ", #" + imm9 : "") + "]";
                }
                if (mode == 1) { // post-index
                    return name + " " + rt + ", [" + base + "], #" + imm9;
                }
                // pre-index
                return name + " " + rt + ", [" + base + ", #" + imm9 + "]!";
            }
        }

        return word(insn);
    }

    private static String word(int insn) {
        return String.format(".word 0x%08x", insn);
    }

    private static String shiftSuffix(int shiftType, int amount) {
        return amount == 0 ? "" : ", " + SHIFT[shiftType] + " #" + amount;
    }

    /**
     * Mnemonic for a load/store by size (0=byte,1=half,2=word,3=double)
     * and opc (0=store,1=load,2=load sign-extend to 64,3=load
     * sign-extend to 32). Null for invalid combinations.
     */
    private static String loadStoreName(int size, int opc, boolean unscaled) {
        String suffix;
        switch (size) {
            case 0: suffix = "b"; break;
            case 1: suffix = "h"; break;
            case 2: suffix = ""; break;
            default: suffix = ""; break;
        }
        if (opc == 0) {
            return (unscaled ? "stur" : "str") + suffix;
        }
        if (opc == 1) {
            if (size == 3) return unscaled ? "ldur" : "ldr";
            return (unscaled ? "ldur" : "ldr") + suffix;
        }
        if (opc == 2) {
            if (size == 3) return null; // PRFM in unsigned form; not decoded
            if (size == 2) return unscaled ? "ldursw" : "ldrsw";
            return (unscaled ? "ldurs" : "ldrs") + suffix;
        }
        // opc == 3: sign-extend to 32 bits, byte/half only
        if (size > 1) return null;
        return (unscaled ? "ldurs" : "ldrs") + suffix;
    }

    /** Decodes a logical bitmask immediate; -1 when the encoding is invalid. */
    private static long decodeBitmaskImm(boolean is64, int n, int immr, int imms) {
        int len;
        if (n == 1) {
            len = 6;
        } else {
            // Highest set bit of ~imms determines the element size.
            int x = (~imms) & 0x3F;
            if (x == 0) return -1;
            len = 31 - Integer.numberOfLeadingZeros(x);
            if (len < 1) return -1;
        }
        if (!is64 && len == 6) return -1;
        int levels = (1 << len) - 1;
        int s = imms & levels;
        int r = immr & levels;
        if (s == levels) return -1;
        int esize = 1 << len;
        long welem = (1L << (s + 1)) - 1;
        // Rotate right within esize bits.
        if (r != 0) {
            welem = ((welem >>> r) | (welem << (esize - r)))
                    & (esize == 64 ? -1L : ((1L << esize) - 1));
        }
        long result = 0;
        for (int i = 0; i < 64; i += esize) {
            result |= welem << i;
        }
        return is64 ? result : (result & 0xFFFFFFFFL);
    }

    /**
     * Disassembles {@code count} little-endian AArch64 instructions
     * starting at byte {@code offset} in {@code data}; {@code baseAddr}
     * is the virtual address of the first instruction. Stops early at
     * the end of the data. Each line is
     * {@code "0xADDR: WORD  mnemonic"}.
     */
    public static List<String> disasmRange(byte[] data, int offset,
                                           int count, long baseAddr) {
        if (data == null) throw new IllegalArgumentException("data is null");
        if (offset < 0 || count < 0) {
            throw new IllegalArgumentException("negative offset/count");
        }
        List<String> lines = new ArrayList<String>();
        for (int i = 0; i < count; i++) {
            long pos = (long) offset + (long) i * 4;
            if (pos + 4 > data.length) break;
            int p = (int) pos;
            int insn = (data[p] & 0xFF)
                    | ((data[p + 1] & 0xFF) << 8)
                    | ((data[p + 2] & 0xFF) << 16)
                    | ((data[p + 3] & 0xFF) << 24);
            long addr = baseAddr + (long) i * 4;
            lines.add(String.format("0x%08x: %08x  %s",
                    addr, insn, disasmArm64(insn, addr)));
        }
        return lines;
    }
}
