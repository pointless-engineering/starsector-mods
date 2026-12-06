package engineering.pointless.starsector.gradle;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A parser for the relaxed JSON that Starsector reads (the game uses an old
 * org.json). It accepts what that parser accepts and installed mods rely on:
 * {@code #}, {@code //} and {@code /* *}{@code /} comments, trailing commas,
 * single-quoted strings, unquoted strings and keys, {@code ;} as a separator
 * and {@code =} or {@code =>} between key and value.
 *
 * <p>Objects become {@link LinkedHashMap}s, arrays {@link ArrayList}s, numbers
 * {@link BigDecimal}s, and {@code null} becomes {@link #NULL}. Like org.json it
 * rejects duplicate keys, because the game would fail on them too.
 */
public final class LenientJson {
    /** The JSON {@code null} value, distinct from a missing key. */
    public static final Object NULL = new Object() {
        @Override
        public String toString() {
            return "null";
        }
    };

    /** Thrown for malformed input. The message gives the line and column. */
    public static final class ParseException extends Exception {
        ParseException(String message) {
            super(message);
        }
    }

    private final String text;
    private int pos;

    private LenientJson(String text) {
        this.text = text;
    }

    public static Object parse(String text) throws ParseException {
        LenientJson p = new LenientJson(text);
        // A UTF-8 byte-order mark is tolerated.
        if (p.text.startsWith("﻿")) {
            p.pos = 1;
        }
        Object value = p.value();
        // org.json ignores whatever follows the top-level value. Allow the
        // trailing commas that many .faction files have, but nothing else, so
        // that a stray bracket is still caught.
        int c = p.nextClean();
        while (c == ',' || c == ';') {
            c = p.nextClean();
        }
        if (c != -1) {
            throw p.error("unexpected '" + (char) c + "' after the top-level value");
        }
        return value;
    }

    private ParseException error(String message) {
        int line = 1;
        int col = 1;
        for (int i = 0; i < Math.min(pos, text.length()); i++) {
            if (text.charAt(i) == '\n') {
                line++;
                col = 1;
            } else {
                col++;
            }
        }
        return new ParseException("line " + line + ", column " + col + ": " + message);
    }

    private int next() {
        return pos < text.length() ? text.charAt(pos++) : -1;
    }

    private void back() {
        pos--;
    }

    /** Returns the next character that isn't whitespace or part of a comment. */
    private int nextClean() throws ParseException {
        while (true) {
            int c = next();
            if (c == '#') {
                skipToEol();
            } else if (c == '/') {
                int d = next();
                if (d == '/') {
                    skipToEol();
                } else if (d == '*') {
                    int end = text.indexOf("*/", pos);
                    if (end < 0) {
                        throw error("unclosed comment");
                    }
                    pos = end + 2;
                } else {
                    if (d != -1) {
                        back();
                    }
                    return '/';
                }
            } else if (c == -1 || c > ' ') {
                return c;
            }
        }
    }

    private void skipToEol() {
        while (pos < text.length() && text.charAt(pos) != '\n' && text.charAt(pos) != '\r') {
            pos++;
        }
    }

    private Object value() throws ParseException {
        int c = nextClean();
        switch (c) {
            case '"':
            case '\'':
                return string((char) c);
            case '{':
                return object();
            case '[':
                return array();
            case -1:
                throw error("unexpected end of input");
            default:
                back();
                return bare();
        }
    }

    /** An unquoted value, read the way org.json reads one. */
    private Object bare() throws ParseException {
        int start = pos;
        while (pos < text.length()) {
            char ch = text.charAt(pos);
            if (ch < ' ' || ",:]}/\\\"[{;=#".indexOf(ch) >= 0) {
                break;
            }
            pos++;
        }
        String s = text.substring(start, pos).trim();
        if (s.isEmpty()) {
            throw error("missing value");
        }
        switch (s) {
            case "true":
                return Boolean.TRUE;
            case "false":
                return Boolean.FALSE;
            case "null":
                return NULL;
            default:
                break;
        }
        char first = s.charAt(0);
        if ((first >= '0' && first <= '9') || first == '-' || first == '.') {
            try {
                return new BigDecimal(s);
            } catch (NumberFormatException e) {
                // Not a number: org.json keeps it as a string.
            }
        }
        return s;
    }

    private String string(char quote) throws ParseException {
        StringBuilder sb = new StringBuilder();
        while (true) {
            int c = next();
            if (c == -1 || c == '\n' || c == '\r') {
                throw error("unterminated string");
            }
            if (c == quote) {
                return sb.toString();
            }
            if (c != '\\') {
                sb.append((char) c);
                continue;
            }
            c = next();
            switch (c) {
                case 'b': sb.append('\b'); break;
                case 't': sb.append('\t'); break;
                case 'n': sb.append('\n'); break;
                case 'f': sb.append('\f'); break;
                case 'r': sb.append('\r'); break;
                case 'u':
                    if (pos + 4 > text.length()) {
                        throw error("bad \\u escape");
                    }
                    try {
                        sb.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                    } catch (NumberFormatException e) {
                        throw error("bad \\u escape");
                    }
                    pos += 4;
                    break;
                case '"':
                case '\'':
                case '\\':
                case '/':
                    sb.append((char) c);
                    break;
                default:
                    throw error("bad escape");
            }
        }
    }

    private Map<String, Object> object() throws ParseException {
        Map<String, Object> map = new LinkedHashMap<>();
        while (true) {
            int c = nextClean();
            if (c == '}') {
                return map;
            }
            if (c == -1) {
                throw error("unclosed object");
            }
            back();
            Object key = value();
            if (key instanceof Map || key instanceof List) {
                throw error("object key must be a string");
            }
            String k = String.valueOf(key);
            c = nextClean();
            if (c == '=') {
                if (pos < text.length() && text.charAt(pos) == '>') {
                    pos++;
                }
            } else if (c != ':') {
                throw error("expected ':' after key \"" + k + "\"");
            }
            if (map.containsKey(k)) {
                throw error("duplicate key \"" + k + "\"");
            }
            map.put(k, value());
            c = nextClean();
            if (c == '}') {
                return map;
            }
            if (c != ',' && c != ';') {
                throw error("expected ',' or '}' in object");
            }
        }
    }

    private List<Object> array() throws ParseException {
        List<Object> list = new ArrayList<>();
        int c = nextClean();
        if (c == ']') {
            return list;
        }
        while (true) {
            if (c == -1) {
                throw error("unclosed array");
            }
            if (c == ',' || c == ';') {
                // org.json reads an empty slot as null.
                back();
                list.add(NULL);
            } else {
                back();
                list.add(value());
            }
            c = nextClean();
            if (c == ']') {
                return list;
            }
            if (c != ',' && c != ';') {
                throw error("expected ',' or ']' in array");
            }
            c = nextClean();
            if (c == ']') {
                return list;
            }
        }
    }
}
