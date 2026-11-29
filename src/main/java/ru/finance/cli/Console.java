package ru.finance.cli;

import ru.finance.core.service.Alert;

import java.util.Optional;

public interface Console {

    Optional<String> readLine(String prompt);

    void print(String text);

    void info(String message);

    void success(String message);

    void warning(String message);

    void error(String message);

    default void alert(Alert alert) {
        switch (alert.level()) {
            case CRITICAL -> print("[!!!] ТРЕВОГА: " + alert.message());
            case WARNING -> print("[!] Внимание: " + alert.message());
            case INFO -> print("[i] " + alert.message());
        }
    }

    default void newLine() {
        print("");
    }
}
