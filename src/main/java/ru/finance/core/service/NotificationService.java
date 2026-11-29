package ru.finance.core.service;

import ru.finance.core.domain.Category;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class NotificationService {

    public static final BigDecimal DEFAULT_WARNING_RATIO = new BigDecimal("0.80");

    private final BigDecimal warningRatio;

    public NotificationService() {
        this(DEFAULT_WARNING_RATIO);
    }

    public NotificationService(BigDecimal warningRatio) {
        if (warningRatio.signum() <= 0 || warningRatio.compareTo(BigDecimal.ONE) >= 0) {
            throw new ValidationException("Порог предупреждения должен быть в диапазоне (0; 1)");
        }
        this.warningRatio = warningRatio;
    }

    public BigDecimal warningRatio() {
        return warningRatio;
    }

    public List<Alert> afterTransaction(Wallet wallet, Transaction transaction) {
        List<Alert> alerts = new ArrayList<>();
        if (transaction.isExpense()) {
            wallet.findCategory(transaction.category())
                    .flatMap(category -> budgetAlert(wallet, category))
                    .ifPresent(alerts::add);
        }
        alerts.addAll(balanceAlerts(wallet));
        return alerts;
    }

    public List<Alert> overview(Wallet wallet) {
        List<Alert> alerts = new ArrayList<>();
        for (Category category : wallet.categories()) {
            budgetAlert(wallet, category).ifPresent(alerts::add);
        }
        alerts.addAll(balanceAlerts(wallet));
        return alerts;
    }

    public Optional<Alert> budgetAlert(Wallet wallet, Category category) {
        if (!category.hasBudget()) {
            return Optional.empty();
        }
        BudgetStatus status =
                new BudgetStatus(
                        category.name(),
                        category.budget().orElseThrow(),
                        wallet.spentIn(category.name()));
        return budgetAlert(status);
    }

    public Optional<Alert> budgetAlert(BudgetStatus status) {
        String name = "«" + status.category() + "»";
        return switch (status.state(warningRatio)) {
            case EXCEEDED ->
                    Optional.of(
                            Alert.critical(
                                    "Превышен бюджет по категории "
                                            + name
                                            + ": лимит "
                                            + Money.format(status.limit())
                                            + ", потрачено "
                                            + Money.format(status.spent())
                                            + ", перерасход "
                                            + Money.format(status.remaining().negate())));
            case EXHAUSTED ->
                    Optional.of(
                            Alert.warning(
                                    "Бюджет по категории "
                                            + name
                                            + " исчерпан полностью: "
                                            + Money.format(status.limit())));
            case NEAR_LIMIT ->
                    Optional.of(
                            Alert.warning(
                                    "Использовано "
                                            + status.usedPercent()
                                            + "% бюджета по категории "
                                            + name
                                            + ", осталось "
                                            + Money.format(status.remaining())));
            case OK -> Optional.empty();
        };
    }

    public List<Alert> balanceAlerts(Wallet wallet) {
        BigDecimal income = wallet.totalIncome();
        BigDecimal expense = wallet.totalExpense();
        if (expense.compareTo(income) > 0) {
            return List.of(
                    Alert.critical(
                            "Расходы ("
                                    + Money.format(expense)
                                    + ") превысили доходы ("
                                    + Money.format(income)
                                    + "), баланс отрицательный: "
                                    + Money.format(income.subtract(expense))));
        }
        if (expense.signum() > 0 && expense.compareTo(income) == 0) {
            return List.of(
                    Alert.warning("Баланс кошелька равен нулю: расходы сравнялись с доходами"));
        }
        return List.of();
    }
}
