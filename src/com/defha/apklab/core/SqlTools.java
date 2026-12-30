package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure-logic helpers for the SQLite browser/editor: read-only statement
 * classification, identifier quoting, parameterized statement builders,
 * RFC 4180 CSV export, SQLite file sniffing, and best-effort column
 * extraction from a CREATE TABLE statement.
 *
 * <p>No Android APIs and no database access: callers execute the SQL.
 * The builders always emit {@code ?} placeholders for values and
 * double-quoted identifiers, so user data is never interpolated.
 */
public final class SqlTools {

    private SqlTools() {
    }

    // ------------------------------------------------------------------
    // Read-only classification
    // ------------------------------------------------------------------

    /**
     * True only when every statement in {@code sql} is a read-only
     * SELECT / WITH...SELECT / PRAGMA / EXPLAIN (of a read-only
     * statement). INSERT, UPDATE, DELETE, DROP, ALTER, CREATE, REPLACE,
     * VACUUM, ATTACH and anything unrecognized (BEGIN, ANALYZE, ...)
     * make the whole input non-read-only, as does empty input.
     *
     * <p>Leading line ({@code --}) and block ({@code /* ... *}{@code /})
     * comments and whitespace are ignored, and semicolons inside string
     * literals or quoted identifiers do not split statements. A
     * {@code WITH} whose main verb is INSERT/UPDATE/DELETE is a write,
     * even though its CTE bodies contain SELECTs.
     */
    public static boolean isReadOnlySql(String sql) {
        if (sql == null) return false;
        List<String> statements = splitStatements(sql);
        boolean any = false;
        for (String stmt : statements) {
            String s = stripComments(stmt).trim();
            if (s.isEmpty()) continue;
            any = true;
            if (!isReadOnlyStatement(s)) return false;
        }
        return any;
    }

    private static boolean isReadOnlyStatement(String s) {
        List<String> words = topLevelWords(s);
        if (words.isEmpty()) return false;
        int i = 0;
        String first = words.get(0);
        if (first.equals("EXPLAIN")) {
            i = 1;
            if (i + 1 < words.size() && words.get(i).equals("QUERY")
                    && words.get(i + 1).equals("PLAN")) {
                i += 2;
            }
            if (i >= words.size()) return true; // bare EXPLAIN: nothing runs
            first = words.get(i);
        }
        if (first.equals("SELECT") || first.equals("VALUES")
                || first.equals("PRAGMA")) {
            return true;
        }
        if (first.equals("WITH")) {
            // Main verb = first depth-0 verb after the CTE definitions.
            for (int j = i + 1; j < words.size(); j++) {
                String w = words.get(j);
                if (w.equals("SELECT") || w.equals("VALUES")) return true;
                if (isWriteVerb(w)) return false;
            }
            return false;
        }
        return false;
    }

    private static boolean isWriteVerb(String w) {
        return w.equals("INSERT") || w.equals("UPDATE") || w.equals("DELETE")
                || w.equals("REPLACE") || w.equals("DROP") || w.equals("ALTER")
                || w.equals("CREATE") || w.equals("VACUUM") || w.equals("ATTACH")
                || w.equals("DETACH") || w.equals("REINDEX") || w.equals("ANALYZE");
    }

    /** Splits on ';' outside strings, quoted identifiers and comments. */
    private static List<String> splitStatements(String sql) {
        List<String> out = new ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        int n = sql.length();
        int i = 0;
        while (i < n) {
            char c = sql.charAt(i);
            if (c == '\'' || c == '"' || c == '`') {
                int end = quotedEnd(sql, i, c);
                cur.append(sql, i, end);
                i = end;
            } else if (c == '[') {
                int end = sql.indexOf(']', i + 1);
                end = end < 0 ? n : end + 1;
                cur.append(sql, i, end);
                i = end;
            } else if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {
                int end = sql.indexOf('\n', i);
                end = end < 0 ? n : end;
                cur.append(sql, i, end);
                i = end;
            } else if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                int end = sql.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                cur.append(sql, i, end);
                i = end;
            } else if (c == ';') {
                out.add(cur.toString());
                cur.setLength(0);
                i++;
            } else {
                cur.append(c);
                i++;
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    /** Index just past a quoted run starting at {@code start} (doubled quote = escape). */
    private static int quotedEnd(String s, int start, char quote) {
        int n = s.length();
        int i = start + 1;
        while (i < n) {
            if (s.charAt(i) == quote) {
                if (i + 1 < n && s.charAt(i + 1) == quote) {
                    i += 2;
                } else {
                    return i + 1;
                }
            } else {
                i++;
            }
        }
        return n;
    }

    /** Removes comments (outside strings/quoted identifiers), replacing each with a space. */
    private static String stripComments(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\'' || c == '"' || c == '`') {
                int end = quotedEnd(s, i, c);
                out.append(s, i, end);
                i = end;
            } else if (c == '[') {
                int end = s.indexOf(']', i + 1);
                end = end < 0 ? n : end + 1;
                out.append(s, i, end);
                i = end;
            } else if (c == '-' && i + 1 < n && s.charAt(i + 1) == '-') {
                int end = s.indexOf('\n', i);
                i = end < 0 ? n : end;
                out.append(' ');
            } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                int end = s.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                out.append(' ');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    /**
     * Upper-case bare words at parenthesis depth 0, in order. String
     * literals and quoted identifiers are skipped, so a column named
     * "delete" or a literal 'insert' never looks like a verb.
     */
    private static List<String> topLevelWords(String s) {
        List<String> words = new ArrayList<String>();
        int n = s.length();
        int depth = 0;
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\'' || c == '"' || c == '`') {
                i = quotedEnd(s, i, c);
            } else if (c == '[') {
                int end = s.indexOf(']', i + 1);
                i = end < 0 ? n : end + 1;
            } else if (c == '(') {
                depth++;
                i++;
            } else if (c == ')') {
                if (depth > 0) depth--;
                i++;
            } else if (Character.isLetter(c) || c == '_') {
                int j = i + 1;
                while (j < n) {
                    char d = s.charAt(j);
                    if (Character.isLetterOrDigit(d) || d == '_' || d == '$') j++;
                    else break;
                }
                if (depth == 0) {
                    words.add(s.substring(i, j).toUpperCase(Locale.US));
                }
                i = j;
            } else {
                i++;
            }
        }
        return words;
    }

    // ------------------------------------------------------------------
    // Identifier quoting and statement builders
    // ------------------------------------------------------------------

    /**
     * Double-quotes an identifier, doubling any embedded double quote
     * ({@code a"b} becomes {@code "a""b"}). Null becomes {@code ""};
     * NUL characters are dropped (SQLite identifiers cannot contain them).
     */
    public static String quoteIdent(String name) {
        if (name == null) return "\"\"";
        StringBuilder out = new StringBuilder(name.length() + 2);
        out.append('"');
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '\0') continue;
            if (c == '"') out.append("\"\"");
            else out.append(c);
        }
        out.append('"');
        return out.toString();
    }

    /**
     * {@code UPDATE "table" SET "column" = ? WHERE "pk" = ?}, or with
     * {@code WHERE "pk" IS NULL} (one placeholder) when {@code pkIsNull}.
     * A null/empty {@code pkColumn} falls back to {@code rowid}.
     */
    public static String buildUpdate(String table, String column,
                                     String pkColumn, boolean pkIsNull) {
        String pk = pkOrRowid(pkColumn);
        StringBuilder sb = new StringBuilder();
        sb.append("UPDATE ").append(quoteIdent(table))
                .append(" SET ").append(quoteIdent(column)).append(" = ? WHERE ")
                .append(quoteIdent(pk));
        sb.append(pkIsNull ? " IS NULL" : " = ?");
        return sb.toString();
    }

    /**
     * {@code INSERT INTO "table" ("a", "b") VALUES (?, ?)}. With no
     * columns this is {@code INSERT INTO "table" DEFAULT VALUES}.
     */
    public static String buildInsert(String table, List<String> cols) {
        if (cols == null || cols.isEmpty()) {
            return "INSERT INTO " + quoteIdent(table) + " DEFAULT VALUES";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO ").append(quoteIdent(table)).append(" (");
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(quoteIdent(cols.get(i)));
        }
        sb.append(") VALUES (");
        for (int i = 0; i < cols.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append('?');
        }
        sb.append(')');
        return sb.toString();
    }

    /**
     * {@code DELETE FROM "table" WHERE "pk" = ?}. A null/empty
     * {@code pkColumn} falls back to {@code rowid}; the WHERE clause is
     * never omitted, so this can never become a delete-everything.
     */
    public static String buildDelete(String table, String pkColumn) {
        return "DELETE FROM " + quoteIdent(table)
                + " WHERE " + quoteIdent(pkOrRowid(pkColumn)) + " = ?";
    }

    private static String pkOrRowid(String pkColumn) {
        return (pkColumn == null || pkColumn.trim().isEmpty()) ? "rowid" : pkColumn;
    }

    // ------------------------------------------------------------------
    // CSV
    // ------------------------------------------------------------------

    /**
     * RFC 4180 CSV: CRLF line endings (including after the last row),
     * fields containing a comma, double quote, CR or LF are quoted and
     * embedded quotes are doubled. Null header/rows/cells are treated as
     * empty. Returns "" when there is nothing to write.
     */
    public static String toCsv(List<String> header, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        if (header != null && !header.isEmpty()) appendCsvRow(sb, header);
        if (rows != null) {
            for (List<String> row : rows) {
                appendCsvRow(sb, row);
            }
        }
        return sb.toString();
    }

    private static void appendCsvRow(StringBuilder sb, List<String> row) {
        if (row == null) {
            sb.append("\r\n");
            return;
        }
        for (int i = 0; i < row.size(); i++) {
            if (i > 0) sb.append(',');
            String cell = row.get(i);
            if (cell == null) continue;
            boolean quote = cell.indexOf(',') >= 0 || cell.indexOf('"') >= 0
                    || cell.indexOf('\n') >= 0 || cell.indexOf('\r') >= 0;
            if (!quote) {
                sb.append(cell);
            } else {
                sb.append('"');
                for (int j = 0; j < cell.length(); j++) {
                    char c = cell.charAt(j);
                    if (c == '"') sb.append("\"\"");
                    else sb.append(c);
                }
                sb.append('"');
            }
        }
        sb.append("\r\n");
    }

    // ------------------------------------------------------------------
    // File sniffing
    // ------------------------------------------------------------------

    /** True when {@code head} starts with the 16-byte "SQLite format 3\0" magic. */
    public static boolean looksLikeSqlite(byte[] head) {
        if (head == null || head.length < 16) return false;
        final String magic = "SQLite format 3";
        for (int i = 0; i < magic.length(); i++) {
            if (head[i] != (byte) magic.charAt(i)) return false;
        }
        return head[15] == 0;
    }

    // ------------------------------------------------------------------
    // CREATE TABLE column extraction
    // ------------------------------------------------------------------

    /**
     * Best-effort column names from a {@code CREATE TABLE} statement, in
     * declaration order. Table-level constraints (PRIMARY KEY, FOREIGN
     * KEY, UNIQUE, CHECK, CONSTRAINT, ...) are skipped; quoted column
     * names ("...", `...`, [...]) are unquoted and kept even when they
     * spell a keyword. Returns an empty list for null/unparseable input
     * (including CREATE TABLE ... AS SELECT, which has no column list).
     */
    public static List<String> parseCreateTableColumns(String createSql) {
        List<String> cols = new ArrayList<String>();
        if (createSql == null) return cols;
        String s = stripComments(createSql);
        int open = findColumnListOpen(s);
        if (open < 0) return cols;
        int close = matchingParen(s, open);
        if (close < 0) close = s.length();
        String body = s.substring(open + 1, close);
        for (String part : splitTopLevel(body)) {
            String name = columnNameOf(part.trim());
            if (name != null && !name.isEmpty()) cols.add(name);
        }
        return cols;
    }

    /** First '(' outside quotes — the column list opener (table names are unparenthesized). */
    private static int findColumnListOpen(String s) {
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\'' || c == '"' || c == '`') {
                i = quotedEnd(s, i, c);
            } else if (c == '[') {
                int end = s.indexOf(']', i + 1);
                i = end < 0 ? n : end + 1;
            } else if (c == '(') {
                return i;
            } else {
                i++;
            }
        }
        return -1;
    }

    private static int matchingParen(String s, int open) {
        int n = s.length();
        int depth = 0;
        int i = open;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\'' || c == '"' || c == '`') {
                i = quotedEnd(s, i, c);
                continue;
            }
            if (c == '[') {
                int end = s.indexOf(']', i + 1);
                i = end < 0 ? n : end + 1;
                continue;
            }
            if (c == '(') depth++;
            else if (c == ')') {
                depth--;
                if (depth == 0) return i;
            }
            i++;
        }
        return -1;
    }

    /** Splits on commas at parenthesis depth 0, outside quotes. */
    private static List<String> splitTopLevel(String body) {
        List<String> parts = new ArrayList<String>();
        int n = body.length();
        int depth = 0;
        int start = 0;
        int i = 0;
        while (i < n) {
            char c = body.charAt(i);
            if (c == '\'' || c == '"' || c == '`') {
                i = quotedEnd(body, i, c);
                continue;
            }
            if (c == '[') {
                int end = body.indexOf(']', i + 1);
                i = end < 0 ? n : end + 1;
                continue;
            }
            if (c == '(') depth++;
            else if (c == ')') { if (depth > 0) depth--; }
            else if (c == ',' && depth == 0) {
                parts.add(body.substring(start, i));
                start = i + 1;
            }
            i++;
        }
        parts.add(body.substring(start));
        return parts;
    }

    /** First token of one column/constraint definition, or null for a table constraint. */
    private static String columnNameOf(String part) {
        if (part.isEmpty()) return null;
        char c = part.charAt(0);
        if (c == '"' || c == '`') {
            int end = quotedEnd(part, 0, c);
            String inner = part.substring(1, Math.max(1, end - 1));
            return inner.replace("" + c + c, "" + c);
        }
        if (c == '[') {
            int end = part.indexOf(']');
            return end < 0 ? part.substring(1) : part.substring(1, end);
        }
        int j = 0;
        while (j < part.length()) {
            char d = part.charAt(j);
            if (Character.isLetterOrDigit(d) || d == '_' || d == '$') j++;
            else break;
        }
        if (j == 0) return null;
        String word = part.substring(0, j);
        String up = word.toUpperCase(Locale.US);
        if (up.equals("PRIMARY") || up.equals("FOREIGN") || up.equals("UNIQUE")
                || up.equals("CHECK") || up.equals("CONSTRAINT")
                || up.equals("KEY") || up.equals("INDEX") || up.equals("EXCLUDE")
                || up.equals("LIKE")) {
            return null;
        }
        return word;
    }
}
