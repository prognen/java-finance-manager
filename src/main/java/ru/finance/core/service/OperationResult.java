package ru.finance.core.service;

import ru.finance.core.domain.Transaction;

import java.util.List;

public record OperationResult(
        Transaction transaction, boolean categoryCreated, List<Alert> alerts) {

    public OperationResult {
        alerts = List.copyOf(alerts);
    }
}
