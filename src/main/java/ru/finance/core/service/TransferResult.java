package ru.finance.core.service;

import ru.finance.core.domain.Transaction;

import java.util.List;

public record TransferResult(
        String receiver, Transaction outgoing, Transaction incoming, List<Alert> alerts) {

    public TransferResult {
        alerts = List.copyOf(alerts);
    }
}
