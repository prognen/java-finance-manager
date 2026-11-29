package ru.finance.core.service;

import ru.finance.core.domain.Money;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.User;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.NotFoundException;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.port.UserRepository;
import ru.finance.core.port.WalletRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public final class TransferService {

    public static final String OUTGOING_CATEGORY = "Переводы исходящие";
    public static final String INCOMING_CATEGORY = "Переводы входящие";

    private final UserRepository users;
    private final WalletRepository wallets;
    private final Clock clock;
    private final NotificationService notifications;

    public TransferService(
            UserRepository users,
            WalletRepository wallets,
            Clock clock,
            NotificationService notifications) {
        this.users = users;
        this.wallets = wallets;
        this.clock = clock;
        this.notifications = notifications;
    }

    public TransferResult transfer(
            Wallet sender, String receiverLogin, BigDecimal amount, String description) {
        String receiver = User.validateLogin(receiverLogin);
        if (receiver.equals(sender.owner())) {
            throw new ValidationException("Нельзя перевести деньги самому себе");
        }
        if (!users.exists(receiver)) {
            throw new NotFoundException("Пользователь «" + receiver + "» не найден");
        }
        BigDecimal value = Money.requirePositive(amount);
        BigDecimal balance = sender.balance();
        if (balance.compareTo(value) < 0) {
            throw new ValidationException(
                    "Недостаточно средств: баланс "
                            + Money.format(balance)
                            + ", сумма перевода "
                            + Money.format(value));
        }

        String note = description == null ? "" : description.trim();
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        Transaction outgoing =
                new Transaction(
                        UUID.randomUUID(),
                        TransactionType.EXPENSE,
                        OUTGOING_CATEGORY,
                        value,
                        now,
                        describe("Перевод пользователю " + receiver, note));
        Transaction incoming =
                new Transaction(
                        UUID.randomUUID(),
                        TransactionType.INCOME,
                        INCOMING_CATEGORY,
                        value,
                        now,
                        describe("Перевод от пользователя " + sender.owner(), note));

        Wallet receiverWallet = wallets.load(receiver).orElseGet(() -> new Wallet(receiver));
        receiverWallet.ensureCategory(INCOMING_CATEGORY, TransactionType.INCOME);
        sender.ensureCategory(OUTGOING_CATEGORY, TransactionType.EXPENSE);
        receiverWallet.addTransaction(incoming);
        sender.addTransaction(outgoing);
        wallets.save(receiverWallet);
        wallets.save(sender);

        return new TransferResult(
                receiver, outgoing, incoming, notifications.afterTransaction(sender, outgoing));
    }

    private static String describe(String base, String note) {
        return note.isEmpty() ? base : base + ": " + note;
    }
}
