package ru.finance.core.service;

import ru.finance.core.domain.Category;
import ru.finance.core.domain.CategoryNames;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public final class CategoryService {

    private final NotificationService notifications;

    public CategoryService(NotificationService notifications) {
        this.notifications = notifications;
    }

    public Category addCategory(Wallet wallet, String name, TransactionType type) {
        return wallet.addCategory(name, type);
    }

    public Category renameCategory(Wallet wallet, String currentName, String newName) {
        wallet.renameCategory(currentName, newName);
        return wallet.requireCategory(newName);
    }

    public Category removeCategory(Wallet wallet, String name) {
        return wallet.removeCategory(name);
    }

    public List<Category> categories(Wallet wallet) {
        return wallet.categories();
    }

    public BudgetChange setBudget(Wallet wallet, String categoryName, BigDecimal limit) {
        BigDecimal validLimit = Money.requirePositive(limit);
        String name = CategoryNames.validate(categoryName);
        boolean created = wallet.ensureCategory(name, TransactionType.EXPENSE);
        Optional<BigDecimal> previous = wallet.setBudget(name, validLimit);
        Category category = wallet.requireCategory(name);
        List<Alert> alerts = notifications.budgetAlert(wallet, category).stream().toList();
        return new BudgetChange(category, previous, created, alerts);
    }

    public BigDecimal removeBudget(Wallet wallet, String categoryName) {
        return wallet.removeBudget(categoryName);
    }
}
