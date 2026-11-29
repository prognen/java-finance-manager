package ru.finance.cli;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Table {

    public enum Align {
        LEFT,
        RIGHT
    }

    private final List<String> headers;
    private final Align[] aligns;
    private final List<List<String>> rows = new ArrayList<>();
    private final List<List<String>> footer = new ArrayList<>();

    public Table(String... headers) {
        this.headers = List.of(headers);
        this.aligns = new Align[headers.length];
        Arrays.fill(aligns, Align.LEFT);
    }

    public Table alignRight(int... columns) {
        for (int column : columns) {
            aligns[column] = Align.RIGHT;
        }
        return this;
    }

    public Table row(String... cells) {
        rows.add(normalize(cells));
        return this;
    }

    public Table footer(String... cells) {
        footer.add(normalize(cells));
        return this;
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    public String render() {
        int[] widths = widths();
        String border = border(widths);
        StringBuilder out = new StringBuilder();
        out.append(border).append('\n');
        out.append(line(headers, widths, true)).append('\n');
        out.append(border).append('\n');
        for (List<String> row : rows) {
            out.append(line(row, widths, false)).append('\n');
        }
        if (!footer.isEmpty()) {
            out.append(border).append('\n');
            for (List<String> row : footer) {
                out.append(line(row, widths, false)).append('\n');
            }
        }
        out.append(border);
        return out.toString();
    }

    private List<String> normalize(String... cells) {
        List<String> row = new ArrayList<>(headers.size());
        for (int i = 0; i < headers.size(); i++) {
            String cell = i < cells.length && cells[i] != null ? cells[i] : "";
            row.add(cell.replace('\n', ' ').replace('\r', ' '));
        }
        return row;
    }

    private int[] widths() {
        int[] widths = new int[headers.size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = headers.get(i).length();
        }
        List<List<String>> all = new ArrayList<>(rows);
        all.addAll(footer);
        for (List<String> row : all) {
            for (int i = 0; i < widths.length; i++) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }
        return widths;
    }

    private static String border(int[] widths) {
        StringBuilder line = new StringBuilder("+");
        for (int width : widths) {
            line.append("-".repeat(width + 2)).append('+');
        }
        return line.toString();
    }

    private String line(List<String> cells, int[] widths, boolean header) {
        StringBuilder line = new StringBuilder("|");
        for (int i = 0; i < widths.length; i++) {
            String cell = cells.get(i);
            String padding = " ".repeat(widths[i] - cell.length());
            boolean right = !header && aligns[i] == Align.RIGHT;
            line.append(' ').append(right ? padding + cell : cell + padding).append(" |");
        }
        return line.toString();
    }
}
