package ru.finance.infra.exchange;

import ru.finance.core.exception.ValidationException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public final class Csv {

    private static final char SEPARATOR = ',';
    private static final char QUOTE = '"';

    private Csv() {}

    public static String line(List<String> fields) {
        return fields.stream()
                .map(Csv::escape)
                .collect(Collectors.joining(String.valueOf(SEPARATOR)));
    }

    public static String escape(String field) {
        String value = field == null ? "" : field;
        boolean needsQuotes =
                value.indexOf(SEPARATOR) >= 0
                        || value.indexOf(QUOTE) >= 0
                        || value.indexOf('\n') >= 0
                        || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return QUOTE + value.replace("\"", "\"\"") + QUOTE;
    }

    public static List<List<String>> parse(String content) {
        Parser parser = new Parser(content.startsWith("﻿") ? content.substring(1) : content);
        return parser.parse();
    }

    private static final class Parser {

        private final String text;
        private final List<List<String>> rows = new ArrayList<>();
        private List<String> row = new ArrayList<>();
        private final StringBuilder field = new StringBuilder();
        private boolean quoted;
        private boolean fieldStarted;
        private int line = 1;

        Parser(String text) {
            this.text = text;
        }

        List<List<String>> parse() {
            int i = 0;
            while (i < text.length()) {
                i = quoted ? consumeQuoted(i) : consumePlain(i);
            }
            if (quoted) {
                throw new ValidationException("CSV: незакрытая кавычка в строке " + line);
            }
            if (fieldStarted || !row.isEmpty()) {
                endRow();
            }
            return rows;
        }

        private int consumeQuoted(int index) {
            char current = text.charAt(index);
            if (current == QUOTE) {
                if (index + 1 < text.length() && text.charAt(index + 1) == QUOTE) {
                    field.append(QUOTE);
                    return index + 2;
                }
                quoted = false;
                return index + 1;
            }
            if (current == '\n') {
                line++;
            }
            field.append(current);
            return index + 1;
        }

        private int consumePlain(int index) {
            char current = text.charAt(index);
            if (current == QUOTE && field.isEmpty()) {
                quoted = true;
                fieldStarted = true;
                return index + 1;
            }
            if (current == SEPARATOR) {
                endField();
                fieldStarted = true;
                return index + 1;
            }
            if (current == '\r' || current == '\n') {
                endRow();
                line++;
                boolean crlf =
                        current == '\r'
                                && index + 1 < text.length()
                                && text.charAt(index + 1) == '\n';
                return index + (crlf ? 2 : 1);
            }
            field.append(current);
            fieldStarted = true;
            return index + 1;
        }

        private void endField() {
            row.add(field.toString());
            field.setLength(0);
        }

        private void endRow() {
            if (fieldStarted || !row.isEmpty()) {
                endField();
                rows.add(row);
            }
            row = new ArrayList<>();
            fieldStarted = false;
        }
    }
}
