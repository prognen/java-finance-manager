package ru.finance.core.domain;

import java.util.Locale;
import java.util.Optional;

public enum TransactionType {
    INCOME("доход", "доходы"),
    EXPENSE("расход", "расходы");

    private final String singular;
    private final String plural;

    TransactionType(String singular, String plural) {
        this.singular = singular;
        this.plural = plural;
    }

    public String singular() {
        return singular;
    }

    public String plural() {
        return plural;
    }

    public static Optional<TransactionType> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "income", "доход", "доходы", "in" -> Optional.of(INCOME);
            case "expense", "расход", "расходы", "out" -> Optional.of(EXPENSE);
            default -> Optional.empty();
        };
    }
}
