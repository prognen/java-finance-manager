package ru.finance.core.domain;

import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

public final class Category {

    private String name;
    private final TransactionType type;
    private BigDecimal budget;

    public Category(String name, TransactionType type) {
        this(name, type, null);
    }

    public Category(String name, TransactionType type, BigDecimal budget) {
        this.name = CategoryNames.validate(name);
        this.type = Objects.requireNonNull(type, "type");
        if (budget != null) {
            assignBudget(budget);
        }
    }

    public String name() {
        return name;
    }

    public TransactionType type() {
        return type;
    }

    public Optional<BigDecimal> budget() {
        return Optional.ofNullable(budget);
    }

    public boolean hasBudget() {
        return budget != null;
    }

    public String key() {
        return CategoryNames.key(name);
    }

    public Category copy() {
        return new Category(name, type, budget);
    }

    void rename(String newName) {
        this.name = CategoryNames.validate(newName);
    }

    void assignBudget(BigDecimal limit) {
        if (type != TransactionType.EXPENSE) {
            throw new ValidationException(
                    "Бюджет можно установить только для категории расходов, а «"
                            + name
                            + "» является категорией доходов");
        }
        this.budget = Money.requirePositive(limit);
    }

    void clearBudget() {
        this.budget = null;
    }
}
