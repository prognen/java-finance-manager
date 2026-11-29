package ru.finance.core.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static ru.finance.core.service.Fixtures.money;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.util.List;

class NotificationServiceTest {

    private final NotificationService notifications = new NotificationService();
    private final FinanceService finance = new FinanceService(Fixtures.CLOCK, notifications);
    private final CategoryService categories = new CategoryService(notifications);

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet("alice");
        finance.addIncome(wallet, "Зарплата", money("10000"), "");
        categories.setBudget(wallet, "Еда", money("1000"));
    }

    @Test
    void noAlertsBelowWarningThreshold() {
        OperationResult result = finance.addExpense(wallet, "Еда", money("500"), "");

        assertThat(result.alerts()).isEmpty();
    }

    @Test
    void warnsAtEightyPercentOfBudget() {
        OperationResult result = finance.addExpense(wallet, "Еда", money("800"), "");

        assertThat(result.alerts())
                .singleElement()
                .satisfies(alert -> {
                    assertThat(alert.level()).isEqualTo(Alert.Level.WARNING);
                    assertThat(alert.message()).contains("80%").contains("200.00");
                });
    }

    @Test
    void warnsWhenBudgetExhausted() {
        OperationResult result = finance.addExpense(wallet, "Еда", money("1000"), "");

        assertThat(result.alerts())
                .extracting(Alert::message)
                .anyMatch(m -> m.contains("исчерпан"));
    }

    @Test
    void criticalAlertWhenBudgetExceeded() {
        OperationResult result = finance.addExpense(wallet, "Еда", money("1200"), "");

        assertThat(result.alerts())
                .singleElement()
                .satisfies(alert -> {
                    assertThat(alert.level()).isEqualTo(Alert.Level.CRITICAL);
                    assertThat(alert.message()).contains("перерасход 200.00");
                });
    }

    @Test
    void criticalAlertWhenExpensesExceedIncome() {
        finance.addExpense(wallet, "Аренда", money("9000"), "");
        OperationResult result = finance.addExpense(wallet, "Аренда", money("2000"), "");

        assertThat(result.alerts())
                .extracting(Alert::message)
                .anyMatch(message -> message.contains("превысили доходы"));
    }

    @Test
    void warnsAboutZeroBalance() {
        OperationResult result = finance.addExpense(wallet, "Аренда", money("10000"), "");

        assertThat(result.alerts())
                .extracting(Alert::message)
                .anyMatch(message -> message.contains("равен нулю"));
    }

    @Test
    void overviewCollectsAllActiveAlerts() {
        categories.setBudget(wallet, "Такси", money("100"));
        finance.addExpense(wallet, "Еда", money("900"), "");
        finance.addExpense(wallet, "Такси", money("150"), "");

        List<Alert> alerts = notifications.overview(wallet);

        assertThat(alerts).hasSize(2);
    }

    @Test
    void warningRatioMustBeBetweenZeroAndOne() {
        assertThatThrownBy(() -> new NotificationService(BigDecimal.ONE))
                .isInstanceOf(ValidationException.class);
    }
}
