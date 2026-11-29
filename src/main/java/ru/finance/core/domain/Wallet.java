package ru.finance.core.domain;

import ru.finance.core.exception.NotFoundException;
import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

public final class Wallet {

    private final String owner;
    private final Map<String, Category> categories = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    public Wallet(String owner) {
        this.owner = User.validateLogin(owner);
    }

    public static Wallet restore(
            String owner, Collection<Category> categories, Collection<Transaction> transactions) {
        Wallet wallet = new Wallet(owner);
        categories.forEach(category -> wallet.putCategory(category.copy()));
        transactions.forEach(wallet::addTransaction);
        return wallet;
    }

    public String owner() {
        return owner;
    }

    public List<Category> categories() {
        return categories.values().stream()
                .sorted(Comparator.comparing(Category::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public List<Category> categories(TransactionType type) {
        return categories().stream().filter(category -> category.type() == type).toList();
    }

    public List<Transaction> transactions() {
        return List.copyOf(transactions);
    }

    public Optional<Category> findCategory(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(categories.get(CategoryNames.key(name)));
    }

    public Category requireCategory(String name) {
        return findCategory(name)
                .orElseThrow(() -> new NotFoundException("Категория «" + name + "» не найдена"));
    }

    public Category addCategory(String name, TransactionType type) {
        String validName = CategoryNames.validate(name);
        findCategory(validName)
                .ifPresent(existing -> {
                    throw new ValidationException(
                            "Категория «"
                                    + existing.name()
                                    + "» уже существует (тип: "
                                    + existing.type().singular()
                                    + ")");
                });
        Category category = new Category(validName, type);
        putCategory(category);
        return category;
    }

    public boolean ensureCategory(String name, TransactionType type) {
        Optional<Category> existing = findCategory(name);
        if (existing.isEmpty()) {
            addCategory(name, type);
            return true;
        }
        Category category = existing.get();
        if (category.type() != type) {
            throw new ValidationException(
                    "Категория «"
                            + category.name()
                            + "» относится к типу «"
                            + category.type().plural()
                            + "», выберите другое название");
        }
        return false;
    }

    public void renameCategory(String currentName, String newName) {
        Category category = requireCategory(currentName);
        String validName = CategoryNames.validate(newName);
        Optional<Category> clash = findCategory(validName);
        if (clash.isPresent() && clash.get() != category) {
            throw new ValidationException("Категория «" + clash.get().name() + "» уже существует");
        }
        String oldKey = category.key();
        for (int i = 0; i < transactions.size(); i++) {
            Transaction transaction = transactions.get(i);
            if (transaction.inCategory(category.name())) {
                transactions.set(i, transaction.withCategory(validName));
            }
        }
        categories.remove(oldKey);
        category.rename(validName);
        putCategory(category);
    }

    public Category removeCategory(String name) {
        Category category = requireCategory(name);
        long used = countTransactions(transaction -> transaction.inCategory(category.name()));
        if (used > 0) {
            throw new ValidationException(
                    "Нельзя удалить категорию «"
                            + category.name()
                            + "»: к ней привязано операций: "
                            + used
                            + ". Переименуйте категорию или удалите операции");
        }
        categories.remove(category.key());
        return category;
    }

    public Optional<BigDecimal> setBudget(String categoryName, BigDecimal limit) {
        Category category = requireCategory(categoryName);
        Optional<BigDecimal> previous = category.budget();
        category.assignBudget(limit);
        return previous;
    }

    public BigDecimal removeBudget(String categoryName) {
        Category category = requireCategory(categoryName);
        BigDecimal previous =
                category.budget()
                        .orElseThrow(() ->
                                new NotFoundException(
                                        "Для категории «"
                                                + category.name()
                                                + "» бюджет не установлен"));
        category.clearBudget();
        return previous;
    }

    public void addTransaction(Transaction transaction) {
        Objects.requireNonNull(transaction, "transaction");
        Category category = requireCategory(transaction.category());
        if (category.type() != transaction.type()) {
            throw new ValidationException(
                    "Категория «"
                            + category.name()
                            + "» предназначена для операций типа «"
                            + category.type().singular()
                            + "»");
        }
        if (containsTransaction(transaction.id())) {
            throw new ValidationException("Операция с id " + transaction.id() + " уже существует");
        }
        transactions.add(transaction.withCategory(category.name()));
    }

    public boolean containsTransaction(UUID id) {
        return transactions.stream().anyMatch(transaction -> transaction.id().equals(id));
    }

    public Transaction removeTransaction(UUID id) {
        Transaction found =
                transactions.stream()
                        .filter(transaction -> transaction.id().equals(id))
                        .findFirst()
                        .orElseThrow(() -> new NotFoundException("Операция " + id + " не найдена"));
        transactions.remove(found);
        return found;
    }

    public BigDecimal totalIncome() {
        return sum(Transaction::isIncome);
    }

    public BigDecimal totalExpense() {
        return sum(Transaction::isExpense);
    }

    public BigDecimal balance() {
        return totalIncome().subtract(totalExpense());
    }

    public BigDecimal spentIn(String categoryName) {
        return sum(transaction -> transaction.isExpense() && transaction.inCategory(categoryName));
    }

    public BigDecimal sum(Predicate<Transaction> filter) {
        return transactions.stream()
                .filter(filter)
                .map(Transaction::amount)
                .reduce(Money.zero(), BigDecimal::add);
    }

    private long countTransactions(Predicate<Transaction> filter) {
        return transactions.stream().filter(filter).count();
    }

    private void putCategory(Category category) {
        if (categories.containsKey(category.key())) {
            throw new ValidationException("Категория «" + category.name() + "» уже существует");
        }
        categories.put(category.key(), category);
    }
}
