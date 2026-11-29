package ru.finance.core.domain;

import ru.finance.core.exception.ValidationException;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record User(String login, String passwordHash) {

    private static final Pattern LOGIN_PATTERN = Pattern.compile("[A-Za-z0-9_.-]{3,32}");

    public User {
        login = validateLogin(login);
        Objects.requireNonNull(passwordHash, "passwordHash");
    }

    public static String validateLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new ValidationException("Логин не может быть пустым");
        }
        String trimmed = login.trim().toLowerCase(Locale.ROOT);
        if (!LOGIN_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                    "Логин должен содержать от 3 до 32 символов: латинские буквы, цифры, _ . -");
        }
        return trimmed;
    }
}
