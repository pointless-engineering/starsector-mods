package engineering.pointless.starsector.gradle;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits CSV text into records the way Starsector's CSV files are written:
 * comma-separated, fields optionally in double quotes, {@code ""} for a quote
 * inside a quoted field, and line breaks allowed inside quoted fields.
 */
final class Csv {
    /** One record: the line it starts on and its field values, unquoted. */
    record Row(int line, List<String> values) {
        int fields() {
            return values.size();
        }
    }

    private Csv() {
    }

    /**
     * Returns every record that isn't a blank line.
     *
     * @throws IllegalArgumentException if a quoted field is never closed
     */
    static List<Row> rows(String text) {
        List<Row> rows = new ArrayList<>();
        int line = 1;
        int i = text.startsWith("﻿") ? 1 : 0;
        int n = text.length();
        while (i < n) {
            int startLine = line;
            List<String> values = new ArrayList<>();
            StringBuilder field = new StringBuilder();
            boolean blank = true;
            boolean inQuotes = false;
            boolean ended = false;
            while (i < n && !ended) {
                char c = text.charAt(i++);
                if (inQuotes) {
                    if (c == '"') {
                        if (i < n && text.charAt(i) == '"') {
                            i++;
                            field.append('"');
                        } else {
                            inQuotes = false;
                        }
                    } else {
                        if (c == '\n') {
                            line++;
                        }
                        field.append(c);
                    }
                } else if (c == '"') {
                    inQuotes = true;
                    blank = false;
                } else if (c == ',') {
                    values.add(field.toString());
                    field.setLength(0);
                    blank = false;
                } else if (c == '\n') {
                    line++;
                    ended = true;
                } else if (c != '\r') {
                    field.append(c);
                    if (c != ' ' && c != '\t') {
                        blank = false;
                    }
                }
            }
            values.add(field.toString());
            if (inQuotes) {
                throw new IllegalArgumentException("line " + startLine + ": quoted field is never closed");
            }
            if (!blank) {
                rows.add(new Row(startLine, List.copyOf(values)));
            }
        }
        return rows;
    }
}
