package ru.finance.core.service;

import java.util.Objects;

public record Alert(Level level, String message) {

    public enum Level {
        INFO,
        WARNING,
        CRITICAL
    }

    public Alert {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(message, "message");
    }

    public static Alert info(String message) {
        return new Alert(Level.INFO, message);
    }

    public static Alert warning(String message) {
        return new Alert(Level.WARNING, message);
    }

    public static Alert critical(String message) {
        return new Alert(Level.CRITICAL, message);
    }
}
