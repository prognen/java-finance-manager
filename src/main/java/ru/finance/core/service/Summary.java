package ru.finance.core.service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public record Summary(
        TransactionFilter filter,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        Map<String, BigDecimal> incomeByCategory,
        Map<String, BigDecimal> expenseByCategory,
        List<BudgetStatus> budgets,
        List<String> missingCategories,
        int transactionCount,
        BigDecimal walletBalance) {

    public Summary {
        incomeByCategory = Collections.unmodifiableMap(incomeByCategory);
        expenseByCategory = Collections.unmodifiableMap(expenseByCategory);
        budgets = List.copyOf(budgets);
        missingCategories = List.copyOf(missingCategories);
    }

    public BigDecimal periodBalance() {
        return totalIncome.subtract(totalExpense);
    }

    public boolean isEmpty() {
        return transactionCount == 0;
    }
}
