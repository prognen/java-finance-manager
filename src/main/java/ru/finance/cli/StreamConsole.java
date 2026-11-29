package ru.finance.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.Optional;

public final class StreamConsole implements Console {

    private final BufferedReader in;
    private final PrintStream out;

    public StreamConsole(BufferedReader in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    @Override
    public Optional<String> readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                out.println();
            }
            return Optional.ofNullable(line);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void print(String text) {
        out.println(text);
        out.flush();
    }

    @Override
    public void info(String message) {
        print(message);
    }

    @Override
    public void success(String message) {
        print("[OK] " + message);
    }

    @Override
    public void warning(String message) {
        print("[!] " + message);
    }

    @Override
    public void error(String message) {
        print("[Ошибка] " + message);
    }
}
