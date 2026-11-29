package ru.finance.infra.json;

import ru.finance.core.domain.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record WalletDocument(
        int version,
        String owner,
        BigDecimal balance,
        List<CategoryDocument> categories,
        List<TransactionDocument> transactions) {

    public static final int CURRENT_VERSION = 1;

    public WalletDocument {
        categories = categories == null ? List.of() : List.copyOf(categories);
        transactions = transactions == null ? List.of() : List.copyOf(transactions);
    }

    public record CategoryDocument(String name, TransactionType type, BigDecimal budget) {}

    public record TransactionDocument(
            UUID id,
            TransactionType type,
            String category,
            BigDecimal amount,
            LocalDateTime timestamp,
            String description) {}
}
