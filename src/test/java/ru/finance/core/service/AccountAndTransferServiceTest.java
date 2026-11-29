package ru.finance.core.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static ru.finance.core.service.Fixtures.money;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.AuthenticationException;
import ru.finance.core.exception.NotFoundException;
import ru.finance.core.exception.ValidationException;
import ru.finance.infra.memory.InMemoryUserRepository;
import ru.finance.infra.memory.InMemoryWalletRepository;
import ru.finance.infra.security.Pbkdf2PasswordHasher;

class AccountAndTransferServiceTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryWalletRepository wallets = new InMemoryWalletRepository();
    private final NotificationService notifications = new NotificationService();
    private final AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(1_000));
    private final SessionService sessions = new SessionService(auth, wallets);
    private final FinanceService finance = new FinanceService(Fixtures.CLOCK, notifications);
    private final TransferService transfers =
            new TransferService(users, wallets, Fixtures.CLOCK, notifications);

    @BeforeEach
    void setUp() {
        auth.register("alice", "secret1");
        auth.register("bob", "secret2");
    }

    @Test
    void duplicateRegistrationIsRejectedIgnoringCase() {
        assertThatThrownBy(() -> auth.register("ALICE", "another"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    void passwordRulesAreEnforced() {
        assertThatThrownBy(() -> auth.register("carol", "123"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> auth.register("carol", "with space"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void wrongPasswordAndUnknownUserGiveSameError() {
        assertThatThrownBy(() -> auth.authenticate("alice", "wrong"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessage("Неверный логин или пароль");
        assertThatThrownBy(() -> auth.authenticate("nobody", "secret1"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessage("Неверный логин или пароль");
    }

    @Test
    void walletIsSavedOnLogoutAndLoadedOnLogin() {
        Session session = sessions.login("alice", "secret1");
        finance.addIncome(session.wallet(), "Зарплата", money("1000"), "");
        sessions.logout();

        Session again = sessions.login("Alice", "secret1");

        assertThat(again.wallet().balance()).isEqualByComparingTo("1000");
    }

    @Test
    void secondLoginWithoutLogoutIsRejected() {
        sessions.login("alice", "secret1");

        assertThatThrownBy(() -> sessions.login("bob", "secret2"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void requireCurrentFailsWithoutSession() {
        assertThatThrownBy(sessions::requireCurrent).isInstanceOf(AuthenticationException.class);
        assertThat(sessions.isActive()).isFalse();
    }

    @Test
    void transferRecordsExpenseForSenderAndIncomeForReceiver() {
        Wallet alice = sessions.login("alice", "secret1").wallet();
        finance.addIncome(alice, "Зарплата", money("5000"), "");

        TransferResult result = transfers.transfer(alice, "BOB", money("1500"), "долг");

        assertThat(result.receiver()).isEqualTo("bob");
        assertThat(alice.balance()).isEqualByComparingTo("3500");
        assertThat(alice.spentIn(TransferService.OUTGOING_CATEGORY)).isEqualByComparingTo("1500");
        Wallet bob = wallets.load("bob").orElseThrow();
        assertThat(bob.totalIncome()).isEqualByComparingTo("1500");
        assertThat(bob.transactions().get(0).description()).contains("alice").contains("долг");
        assertThat(wallets.load("alice").orElseThrow().balance()).isEqualByComparingTo("3500");
    }

    @Test
    void transferValidatesReceiverAndBalance() {
        Wallet alice = sessions.login("alice", "secret1").wallet();
        finance.addIncome(alice, "Зарплата", money("100"), "");

        assertThatThrownBy(() -> transfers.transfer(alice, "alice", money("10"), ""))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> transfers.transfer(alice, "nobody", money("10"), ""))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> transfers.transfer(alice, "bob", money("1000"), ""))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Недостаточно средств");
        assertThat(alice.transactions()).hasSize(1);
    }
}
