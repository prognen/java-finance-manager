package ru.finance.core.service;

import ru.finance.core.domain.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record OperationRequest(
        TransactionType type,
        String category,
        BigDecimal amount,
        String description,
        LocalDate date) {

    public OperationRequest {
        Objects.requireNonNull(type, "type");
    }
}
