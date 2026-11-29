package ru.finance.core.domain;

import java.util.List;

public record WalletSnapshot(List<Category> categories, List<Transaction> transactions) {

    public WalletSnapshot {
        categories = List.copyOf(categories);
        transactions = List.copyOf(transactions);
    }
}
