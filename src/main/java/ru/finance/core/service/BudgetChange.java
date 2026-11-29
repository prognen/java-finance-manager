package ru.finance.core.service;

import ru.finance.core.domain.Category;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public record BudgetChange(
        Category category,
        Optional<BigDecimal> previousLimit,
        boolean categoryCreated,
        List<Alert> alerts) {

    public BudgetChange {
        alerts = List.copyOf(alerts);
    }
}
