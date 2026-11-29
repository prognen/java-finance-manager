package ru.finance.core.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static ru.finance.core.service.Fixtures.money;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.NotFoundException;
import ru.finance.core.exception.ValidationException;

import java.time.LocalDate;
import java.util.List;

class StatisticsServiceTest {

    private final NotificationService notifications = new NotificationService();
    private final FinanceService finance = new FinanceService(Fixtures.CLOCK, notifications);
    private final CategoryService categories = new CategoryService(notifications);
    private final StatisticsService statistics = new StatisticsService();

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = Fixtures.specificationExample(finance, categories);
    }

    @Test
    void reproducesSpecificationExample() {
        Summary summary = statistics.summarize(wallet, TransactionFilter.all());

        assertThat(summary.totalIncome()).isEqualByComparingTo("63000");
        assertThat(summary.totalExpense()).isEqualByComparingTo("8300");
        assertThat(summary.incomeByCategory())
                .containsEntry("Зарплата", money("60000.00"))
                .containsEntry("Бонус", money("3000.00"));
        assertThat(summary.budgets())
                .extracting(BudgetStatus::category, status -> status.remaining().toPlainString())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Еда", "3200.00"),
                        org.assertj.core.groups.Tuple.tuple("Коммунальные услуги", "-500.00"),
                        org.assertj.core.groups.Tuple.tuple("Развлечения", "0.00"));
        assertThat(summary.walletBalance()).isEqualByComparingTo("54700");
    }

    @Test
    void summarizesSeveralSelectedCategories() {
        TransactionFilter filter = TransactionFilter.all().withCategories(List.of("еда", "Такси"));

        Summary summary = statistics.summarize(wallet, filter);

        assertThat(summary.totalExpense()).isEqualByComparingTo("2300");
        assertThat(summary.totalIncome()).isEqualByComparingTo("0");
        assertThat(summary.expenseByCategory()).containsOnlyKeys("Еда", "Такси");
        assertThat(summary.budgets()).extracting(BudgetStatus::category).containsExactly("Еда");
        assertThat(summary.missingCategories()).isEmpty();
    }

    @Test
    void reportsMissingCategoriesButKeepsFoundOnes() {
        TransactionFilter filter = TransactionFilter.all().withCategories(List.of("Еда", "Кино"));

        Summary summary = statistics.summarize(wallet, filter);

        assertThat(summary.missingCategories()).containsExactly("Кино");
        assertThat(summary.totalExpense()).isEqualByComparingTo("800");
    }

    @Test
    void failsWhenNoneOfCategoriesExist() {
        TransactionFilter filter = TransactionFilter.all().withCategories(List.of("Кино", "Спорт"));

        assertThatThrownBy(() -> statistics.summarize(wallet, filter))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Кино, Спорт");
    }

    @Test
    void filtersByPeriodIncludingBudgetSpending() {
        finance.add(
                wallet,
                new OperationRequest(
                        TransactionType.EXPENSE,
                        "Еда",
                        money("1000"),
                        "",
                        LocalDate.of(2026, 10, 3)));

        TransactionFilter october =
                TransactionFilter.all()
                        .withPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        Summary summary = statistics.summarize(wallet, october);

        assertThat(summary.transactionCount()).isEqualTo(1);
        assertThat(summary.totalExpense()).isEqualByComparingTo("1000");
        assertThat(summary.budgets())
                .filteredOn(status -> status.category().equals("Еда"))
                .singleElement()
                .satisfies(status -> assertThat(status.spent()).isEqualByComparingTo("1000"));
    }

    @Test
    void emptyPeriodProducesEmptySummary() {
        TransactionFilter filter =
                TransactionFilter.all()
                        .withPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 31));

        Summary summary = statistics.summarize(wallet, filter);

        assertThat(summary.isEmpty()).isTrue();
        assertThat(summary.totalIncome()).isEqualByComparingTo("0");
    }

    @Test
    void rejectsInvertedPeriod() {
        assertThatThrownBy(() ->
                        TransactionFilter.all()
                                .withPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void historyFiltersByType() {
        HistoryResult result =
                statistics.history(
                        wallet, TransactionFilter.all().withType(TransactionType.INCOME));

        assertThat(result.transactions()).hasSize(3).allMatch(t -> t.isIncome());
    }
}
