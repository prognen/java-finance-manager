package ru.finance.core.service;

import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.exception.ValidationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record TransactionFilter(
        List<String> categories, LocalDate from, LocalDate to, TransactionType type) {

    public TransactionFilter {
        categories = categories == null ? List.of() : List.copyOf(categories);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException(
                    "Начало периода (" + from + ") не может быть позже конца (" + to + ")");
        }
    }

    public static TransactionFilter all() {
        return new TransactionFilter(List.of(), null, null, null);
    }

    public TransactionFilter withCategories(List<String> names) {
        return new TransactionFilter(names, from, to, type);
    }

    public TransactionFilter withPeriod(LocalDate start, LocalDate end) {
        return new TransactionFilter(categories, start, end, type);
    }

    public TransactionFilter withType(TransactionType transactionType) {
        return new TransactionFilter(categories, from, to, transactionType);
    }

    public TransactionFilter withoutCategories() {
        return new TransactionFilter(List.of(), from, to, type);
    }

    public boolean hasCategories() {
        return !categories.isEmpty();
    }

    public boolean hasPeriod() {
        return from != null || to != null;
    }

    public Optional<LocalDate> fromDate() {
        return Optional.ofNullable(from);
    }

    public Optional<LocalDate> toDate() {
        return Optional.ofNullable(to);
    }

    public boolean matches(Transaction transaction) {
        return matchesPeriod(transaction)
                && matchesType(transaction)
                && matchesCategory(transaction);
    }

    public boolean matchesPeriod(Transaction transaction) {
        LocalDate date = transaction.timestamp().toLocalDate();
        boolean afterStart = from == null || !date.isBefore(from);
        boolean beforeEnd = to == null || !date.isAfter(to);
        return afterStart && beforeEnd;
    }

    private boolean matchesType(Transaction transaction) {
        return type == null || transaction.type() == type;
    }

    private boolean matchesCategory(Transaction transaction) {
        return categories.isEmpty() || categories.stream().anyMatch(transaction::inCategory);
    }
}
