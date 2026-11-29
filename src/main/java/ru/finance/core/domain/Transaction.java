package ru.finance.core.domain;

import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record Transaction(
        UUID id,
        TransactionType type,
        String category,
        BigDecimal amount,
        LocalDateTime timestamp,
        String description) {

    public static final int MAX_DESCRIPTION_LENGTH = 200;

    public Transaction {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(timestamp, "timestamp");
        category = CategoryNames.validate(category);
        amount = Money.requirePositive(amount);
        description = description == null ? "" : description.trim();
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new ValidationException(
                    "Описание слишком длинное: максимум " + MAX_DESCRIPTION_LENGTH + " символов");
        }
    }

    public static Transaction create(
            TransactionType type,
            String category,
            BigDecimal amount,
            LocalDateTime timestamp,
            String description) {
        return new Transaction(UUID.randomUUID(), type, category, amount, timestamp, description);
    }

    public Transaction withCategory(String newCategory) {
        return new Transaction(id, type, newCategory, amount, timestamp, description);
    }

    public String shortId() {
        return id.toString().substring(0, 8);
    }

    public boolean isIncome() {
        return type == TransactionType.INCOME;
    }

    public boolean isExpense() {
        return type == TransactionType.EXPENSE;
    }

    public boolean inCategory(String name) {
        return CategoryNames.key(category).equals(CategoryNames.key(name));
    }
}
