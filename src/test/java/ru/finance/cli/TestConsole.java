package ru.finance.cli;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

public final class TestConsole implements Console {

    private final Deque<String> input = new ArrayDeque<>();
    private final List<String> output = new ArrayList<>();

    public TestConsole(String... lines) {
        input.addAll(List.of(lines));
    }

    @Override
    public Optional<String> readLine(String prompt) {
        return Optional.ofNullable(input.poll());
    }

    @Override
    public void print(String text) {
        output.add(text);
    }

    @Override
    public void info(String message) {
        output.add(message);
    }

    @Override
    public void success(String message) {
        output.add("[OK] " + message);
    }

    @Override
    public void warning(String message) {
        output.add("[!] " + message);
    }

    @Override
    public void error(String message) {
        output.add("[Ошибка] " + message);
    }

    public String text() {
        return String.join("\n", output);
    }

    public void clear() {
        output.clear();
    }
}
