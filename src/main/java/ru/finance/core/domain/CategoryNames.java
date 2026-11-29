package ru.finance.core.domain;

import ru.finance.core.exception.ValidationException;

import java.util.Locale;

public final class CategoryNames {

    public static final int MAX_LENGTH = 40;

    private CategoryNames() {}

    public static String validate(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Название категории не может быть пустым");
        }
        String normalized = name.trim().replaceAll("\\s+", " ");
        if (normalized.length() > MAX_LENGTH) {
            throw new ValidationException(
                    "Название категории слишком длинное: максимум " + MAX_LENGTH + " символов");
        }
        if (normalized.contains(",") || normalized.contains(";") || normalized.contains("\"")) {
            throw new ValidationException("Название категории не может содержать символы , ; \"");
        }
        return normalized;
    }

    public static String key(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
