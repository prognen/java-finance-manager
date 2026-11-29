package ru.finance.core.service;

public record ImportResult(
        int transactionsAdded, int duplicatesSkipped, int categoriesCreated, int budgetsUpdated) {}
