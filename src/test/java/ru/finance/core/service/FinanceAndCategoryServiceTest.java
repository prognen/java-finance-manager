package ru.finance.core.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static ru.finance.core.service.Fixtures.money;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.NotFoundException;
import ru.finance.core.exception.ValidationException;

import java.time.LocalDate;

class FinanceAndCategoryServiceTest {

    private final NotificationService notifications = new NotificationService();
    private final FinanceService finance = new FinanceService(Fixtures.CLOCK, notifications);
    private final CategoryService categories = new CategoryService(notifications);

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet("alice");
    }

    @Test
    void addingOperationCreatesMissingCategory() {
        OperationResult result = finance.addExpense(wallet, "Такси", money("1500"), "в аэропорт");

        assertThat(result.categoryCreated()).isTrue();
        assertThat(result.transaction().description()).isEqualTo("в аэропорт");
        assertThat(wallet.requireCategory("Такси").type()).isEqualTo(TransactionType.EXPENSE);
    }

    @Test
    void invalidAmountDoesNotCreateCategory() {
        assertThatThrownBy(() -> finance.addExpense(wallet, "Такси", money("-1"), ""))
                .isInstanceOf(ValidationException.class);

        assertThat(wallet.findCategory("Такси")).isEmpty();
    }

    @Test
    void operationInCategoryOfOtherTypeIsRejected() {
        finance.addIncome(wallet, "Зарплата", money("100"), "");

        assertThatThrownBy(() -> finance.addExpense(wallet, "Зарплата", money("10"), ""))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("доходы");
    }

    @Test
    void operationCanBeDatedInThePast() {
        OperationResult result =
                finance.add(
                        wallet,
                        new OperationRequest(
                                TransactionType.INCOME,
                                "Зарплата",
                                money("100"),
                                "",
                                LocalDate.of(2026, 10, 1)));

        assertThat(result.transaction().timestamp().toLocalDate())
                .isEqualTo(LocalDate.of(2026, 10, 1));
    }

    @Test
    void futureDateIsRejected() {
        OperationRequest request =
                new OperationRequest(
                        TransactionType.INCOME,
                        "Зарплата",
                        money("100"),
                        "",
                        LocalDate.of(2027, 1, 1));

        assertThatThrownBy(() -> finance.add(wallet, request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("будущем");
    }

    @Test
    void deletesTransactionByIdPrefix() {
        Transaction transaction = finance.addExpense(wallet, "Еда", money("300"), "").transaction();

        finance.deleteTransaction(wallet, transaction.shortId());

        assertThat(wallet.transactions()).isEmpty();
    }

    @Test
    void deleteRequiresKnownAndLongEnoughId() {
        assertThatThrownBy(() -> finance.deleteTransaction(wallet, "ab"))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> finance.deleteTransaction(wallet, "ffffffff"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void setBudgetCreatesExpenseCategoryWhenMissing() {
        BudgetChange change = categories.setBudget(wallet, "Развлечения", money("3000"));

        assertThat(change.categoryCreated()).isTrue();
        assertThat(change.previousLimit()).isEmpty();
        assertThat(change.category().budget()).get().isEqualTo(money("3000.00"));
    }

    @Test
    void editingBudgetReportsPreviousValueAndAlerts() {
        finance.addExpense(wallet, "Еда", money("900"), "");
        categories.setBudget(wallet, "Еда", money("4000"));

        BudgetChange change = categories.setBudget(wallet, "Еда", money("1000"));

        assertThat(change.previousLimit()).get().isEqualTo(money("4000.00"));
        assertThat(change.alerts())
                .singleElement()
                .extracting(Alert::level)
                .isEqualTo(Alert.Level.WARNING);
    }

    @Test
    void budgetForIncomeCategoryIsRejected() {
        finance.addIncome(wallet, "Зарплата", money("100"), "");

        assertThatThrownBy(() -> categories.setBudget(wallet, "Зарплата", money("50")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void invalidBudgetAmountDoesNotCreateCategory() {
        assertThatThrownBy(() -> categories.setBudget(wallet, "Кино", money("0")))
                .isInstanceOf(ValidationException.class);

        assertThat(wallet.findCategory("Кино")).isEmpty();
    }

    @Test
    void removesBudget() {
        categories.setBudget(wallet, "Еда", money("4000"));

        assertThat(categories.removeBudget(wallet, "Еда")).isEqualByComparingTo("4000");
        assertThat(wallet.requireCategory("Еда").hasBudget()).isFalse();
    }

    @Test
    void renamesAndRemovesCategories() {
        categories.addCategory(wallet, "Кино", TransactionType.EXPENSE);

        categories.renameCategory(wallet, "Кино", "Театр");
        categories.removeCategory(wallet, "Театр");

        assertThat(categories.categories(wallet)).isEmpty();
    }
}
