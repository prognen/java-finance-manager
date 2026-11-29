package ru.finance.core.service;

import ru.finance.core.domain.Category;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.NotFoundException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class StatisticsService {

    public Summary summarize(Wallet wallet, TransactionFilter filter) {
        Resolution resolution = resolve(wallet, filter);
        TransactionFilter effective = resolution.filter();
        List<Transaction> selected =
                wallet.transactions().stream().filter(effective::matches).toList();

        Map<String, BigDecimal> income =
                groupByCategory(wallet, selected, effective, TransactionType.INCOME);
        Map<String, BigDecimal> expense =
                groupByCategory(wallet, selected, effective, TransactionType.EXPENSE);

        return new Summary(
                effective,
                sum(selected, TransactionType.INCOME),
                sum(selected, TransactionType.EXPENSE),
                income,
                expense,
                budgets(wallet, effective),
                resolution.missing(),
                selected.size(),
                wallet.balance());
    }

    public List<BudgetStatus> budgets(Wallet wallet, TransactionFilter filter) {
        List<BudgetStatus> statuses = new ArrayList<>();
        TransactionFilter periodOnly = filter.withoutCategories();
        for (Category category : wallet.categories(TransactionType.EXPENSE)) {
            if (!category.hasBudget() || !isSelected(category, filter)) {
                continue;
            }
            BigDecimal spent =
                    wallet.sum(transaction ->
                            transaction.isExpense()
                                    && transaction.inCategory(category.name())
                                    && periodOnly.matchesPeriod(transaction));
            statuses.add(new BudgetStatus(category.name(), category.budget().orElseThrow(), spent));
        }
        return statuses;
    }

    public HistoryResult history(Wallet wallet, TransactionFilter filter) {
        Resolution resolution = resolve(wallet, filter);
        List<Transaction> transactions =
                wallet.transactions().stream()
                        .filter(resolution.filter()::matches)
                        .sorted(Comparator.comparing(Transaction::timestamp))
                        .toList();
        return new HistoryResult(transactions, resolution.missing());
    }

    private Resolution resolve(Wallet wallet, TransactionFilter filter) {
        if (!filter.hasCategories()) {
            return new Resolution(filter, List.of());
        }
        List<String> found = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String name : filter.categories()) {
            wallet.findCategory(name)
                    .ifPresentOrElse(
                            category -> {
                                if (!found.contains(category.name())) {
                                    found.add(category.name());
                                }
                            },
                            () -> missing.add(name));
        }
        if (found.isEmpty()) {
            throw new NotFoundException(
                    "Ни одна из указанных категорий не найдена: " + String.join(", ", missing));
        }
        return new Resolution(filter.withCategories(found), missing);
    }

    private static boolean isSelected(Category category, TransactionFilter filter) {
        return !filter.hasCategories()
                || filter.categories().stream()
                        .anyMatch(name -> name.equalsIgnoreCase(category.name()));
    }

    private static Map<String, BigDecimal> groupByCategory(
            Wallet wallet,
            List<Transaction> transactions,
            TransactionFilter filter,
            TransactionType type) {
        Map<String, BigDecimal> totals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (filter.hasCategories()) {
            for (String name : filter.categories()) {
                wallet.findCategory(name)
                        .filter(category -> category.type() == type)
                        .ifPresent(category -> totals.put(category.name(), Money.zero()));
            }
        }
        for (Transaction transaction : transactions) {
            if (transaction.type() == type) {
                totals.merge(transaction.category(), transaction.amount(), BigDecimal::add);
            }
        }
        return new LinkedHashMap<>(totals);
    }

    private static BigDecimal sum(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(transaction -> transaction.type() == type)
                .map(Transaction::amount)
                .reduce(Money.zero(), BigDecimal::add);
    }

    private record Resolution(TransactionFilter filter, List<String> missing) {}
}
