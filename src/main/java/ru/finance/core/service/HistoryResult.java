package ru.finance.core.service;

import ru.finance.core.domain.Transaction;

import java.util.List;

public record HistoryResult(List<Transaction> transactions, List<String> missingCategories) {

    public HistoryResult {
        transactions = List.copyOf(transactions);
        missingCategories = List.copyOf(missingCategories);
    }
}
