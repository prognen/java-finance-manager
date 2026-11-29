package ru.finance.core.service;

import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.NotFoundException;
import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

public final class FinanceService {

    private static final int MIN_ID_PREFIX = 4;

    private final Clock clock;
    private final NotificationService notifications;

    public FinanceService(Clock clock, NotificationService notifications) {
        this.clock = clock;
        this.notifications = notifications;
    }

    public OperationResult addIncome(
            Wallet wallet, String category, BigDecimal amount, String description) {
        return add(
                wallet,
                new OperationRequest(TransactionType.INCOME, category, amount, description, null));
    }

    public OperationResult addExpense(
            Wallet wallet, String category, BigDecimal amount, String description) {
        return add(
                wallet,
                new OperationRequest(TransactionType.EXPENSE, category, amount, description, null));
    }

    public OperationResult add(Wallet wallet, OperationRequest request) {
        Transaction draft =
                Transaction.create(
                        request.type(),
                        request.category(),
                        request.amount(),
                        timestampFor(request.date()),
                        request.description());
        boolean created = wallet.ensureCategory(draft.category(), draft.type());
        wallet.addTransaction(draft);
        Transaction stored = wallet.transactions().get(wallet.transactions().size() - 1);
        return new OperationResult(stored, created, notifications.afterTransaction(wallet, stored));
    }

    public Transaction deleteTransaction(Wallet wallet, String idPrefix) {
        if (idPrefix == null || idPrefix.trim().length() < MIN_ID_PREFIX) {
            throw new ValidationException(
                    "Укажите не менее " + MIN_ID_PREFIX + " первых символов id операции");
        }
        String prefix = idPrefix.trim().toLowerCase(Locale.ROOT);
        List<Transaction> matches =
                wallet.transactions().stream()
                        .filter(transaction -> transaction.id().toString().startsWith(prefix))
                        .toList();
        if (matches.isEmpty()) {
            throw new NotFoundException("Операция с id «" + idPrefix.trim() + "» не найдена");
        }
        if (matches.size() > 1) {
            throw new ValidationException(
                    "Найдено несколько операций с id «" + idPrefix.trim() + "», уточните id");
        }
        return wallet.removeTransaction(matches.get(0).id());
    }

    private LocalDateTime timestampFor(LocalDate date) {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        if (date == null) {
            return now;
        }
        if (date.isAfter(now.toLocalDate())) {
            throw new ValidationException("Дата операции не может быть в будущем: " + date);
        }
        if (date.equals(now.toLocalDate())) {
            return now;
        }
        return date.atTime(LocalTime.NOON);
    }
}
