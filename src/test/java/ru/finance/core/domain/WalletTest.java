package ru.finance.core.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.finance.core.exception.NotFoundException;
import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

class WalletTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 15, 10, 0);

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet("alice");
        wallet.addCategory("Еда", TransactionType.EXPENSE);
        wallet.addCategory("Зарплата", TransactionType.INCOME);
    }

    @Test
    void calculatesTotalsAndBalance() {
        wallet.addTransaction(expense("Еда", "300"));
        wallet.addTransaction(expense("Еда", "500"));
        wallet.addTransaction(income("Зарплата", "20000"));

        assertThat(wallet.totalIncome()).isEqualByComparingTo("20000");
        assertThat(wallet.totalExpense()).isEqualByComparingTo("800");
        assertThat(wallet.balance()).isEqualByComparingTo("19200");
        assertThat(wallet.spentIn("еда")).isEqualByComparingTo("800");
    }

    @Test
    void findsCategoryIgnoringCaseAndExtraSpaces() {
        wallet.addCategory("Коммунальные услуги", TransactionType.EXPENSE);

        assertThat(wallet.findCategory("  коммунальные   УСЛУГИ "))
                .get()
                .extracting(Category::name)
                .isEqualTo("Коммунальные услуги");
    }

    @Test
    void rejectsDuplicateCategory() {
        assertThatThrownBy(() -> wallet.addCategory("ЕДА", TransactionType.EXPENSE))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    void rejectsTransactionWithMismatchedCategoryType() {
        assertThatThrownBy(() -> wallet.addTransaction(income("Еда", "100")))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("предназначена");
    }

    @Test
    void rejectsTransactionForUnknownCategory() {
        assertThatThrownBy(() -> wallet.addTransaction(expense("Кино", "100")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void ensureCategoryCreatesOnlyOnceAndChecksType() {
        assertThat(wallet.ensureCategory("Такси", TransactionType.EXPENSE)).isTrue();
        assertThat(wallet.ensureCategory("такси", TransactionType.EXPENSE)).isFalse();
        assertThatThrownBy(() -> wallet.ensureCategory("Такси", TransactionType.INCOME))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void renameMovesTransactionsAndKeepsBudget() {
        wallet.addTransaction(expense("Еда", "300"));
        wallet.setBudget("Еда", new BigDecimal("4000"));

        wallet.renameCategory("Еда", "Продукты");

        assertThat(wallet.findCategory("Еда")).isEmpty();
        Category renamed = wallet.requireCategory("Продукты");
        assertThat(renamed.budget()).get().isEqualTo(new BigDecimal("4000.00"));
        assertThat(wallet.transactions()).allMatch(t -> t.category().equals("Продукты"));
        assertThat(wallet.spentIn("Продукты")).isEqualByComparingTo("300");
    }

    @Test
    void renameToExistingNameIsRejected() {
        assertThatThrownBy(() -> wallet.renameCategory("Еда", "зарплата"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void categoryWithTransactionsCannotBeRemoved() {
        wallet.addTransaction(expense("Еда", "300"));

        assertThatThrownBy(() -> wallet.removeCategory("Еда"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("операций: 1");
    }

    @Test
    void emptyCategoryCanBeRemoved() {
        wallet.removeCategory("Еда");

        assertThat(wallet.findCategory("Еда")).isEmpty();
    }

    @Test
    void budgetIsAllowedOnlyForExpenseCategories() {
        assertThatThrownBy(() -> wallet.setBudget("Зарплата", BigDecimal.TEN))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("категории расходов");
    }

    @Test
    void setBudgetReturnsPreviousLimit() {
        assertThat(wallet.setBudget("Еда", new BigDecimal("4000"))).isEmpty();
        assertThat(wallet.setBudget("Еда", new BigDecimal("5000")))
                .get()
                .isEqualTo(new BigDecimal("4000.00"));
    }

    @Test
    void removingMissingBudgetFails() {
        assertThatThrownBy(() -> wallet.removeBudget("Еда")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void restoreCreatesIndependentCopy() {
        wallet.addTransaction(expense("Еда", "300"));
        Wallet copy = Wallet.restore("alice", wallet.categories(), wallet.transactions());

        copy.setBudget("Еда", BigDecimal.TEN);

        assertThat(wallet.requireCategory("Еда").hasBudget()).isFalse();
        assertThat(copy.transactions()).hasSize(1);
    }

    private static Transaction expense(String category, String amount) {
        return Transaction.create(
                TransactionType.EXPENSE, category, new BigDecimal(amount), NOW, "");
    }

    private static Transaction income(String category, String amount) {
        return Transaction.create(
                TransactionType.INCOME, category, new BigDecimal(amount), NOW, "");
    }
}
