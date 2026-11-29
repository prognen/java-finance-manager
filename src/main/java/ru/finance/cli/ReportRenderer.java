package ru.finance.cli;

import ru.finance.core.domain.Category;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.service.BudgetStatus;
import ru.finance.core.service.Summary;
import ru.finance.core.service.TransactionFilter;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public final class ReportRenderer {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BigDecimal warningRatio;

    public ReportRenderer(BigDecimal warningRatio) {
        this.warningRatio = warningRatio;
    }

    public String summary(String owner, Summary summary) {
        StringBuilder out = new StringBuilder();
        out.append("Статистика пользователя: ").append(owner).append('\n');
        out.append("Период: ").append(describePeriod(summary.filter())).append('\n');
        out.append("Категории: ").append(describeCategories(summary.filter())).append('\n');
        if (summary.isEmpty()) {
            out.append("Нет операций, удовлетворяющих выбранным условиям").append('\n');
        }
        out.append('\n');
        out.append("Общий доход: ").append(Money.format(summary.totalIncome())).append('\n');
        appendCategoryTotals(out, "Доходы по категориям:", summary.incomeByCategory());
        out.append("Общие расходы: ").append(Money.format(summary.totalExpense())).append('\n');
        appendCategoryTotals(out, "Расходы по категориям:", summary.expenseByCategory());
        out.append("Бюджет по категориям:").append('\n');
        if (summary.budgets().isEmpty()) {
            out.append("  бюджеты не установлены").append('\n');
        } else {
            out.append(budgets(summary.budgets())).append('\n');
        }
        out.append('\n');
        out.append("Итог за период (доходы - расходы): ")
                .append(Money.format(summary.periodBalance()))
                .append('\n');
        out.append("Текущий баланс кошелька: ").append(Money.format(summary.walletBalance()));
        return out.toString();
    }

    public String budgets(List<BudgetStatus> statuses) {
        Table table =
                new Table("Категория", "Бюджет", "Потрачено", "Оставшийся бюджет", "Исп.", "Статус")
                        .alignRight(1, 2, 3, 4);
        for (BudgetStatus status : statuses) {
            table.row(
                    status.category(),
                    Money.format(status.limit()),
                    Money.format(status.spent()),
                    Money.format(status.remaining()),
                    status.usedPercent() + "%",
                    stateLabel(status));
        }
        return table.render();
    }

    public String transactions(List<Transaction> transactions) {
        Table table =
                new Table("ID", "Дата", "Тип", "Категория", "Сумма", "Описание").alignRight(4);
        BigDecimal income = Money.zero();
        BigDecimal expense = Money.zero();
        for (Transaction transaction : transactions) {
            String sign = transaction.isIncome() ? "+" : "-";
            table.row(
                    transaction.shortId(),
                    transaction.timestamp().format(DATE_TIME),
                    transaction.type().singular(),
                    transaction.category(),
                    sign + Money.format(transaction.amount()),
                    transaction.description());
            if (transaction.isIncome()) {
                income = income.add(transaction.amount());
            } else {
                expense = expense.add(transaction.amount());
            }
        }
        table.footer("", "", "", "Доходы", "+" + Money.format(income), "");
        table.footer("", "", "", "Расходы", "-" + Money.format(expense), "");
        return table.render();
    }

    public String categories(Wallet wallet) {
        Table table =
                new Table("Категория", "Тип", "Бюджет", "Операций", "Сумма").alignRight(2, 3, 4);
        for (Category category : wallet.categories()) {
            long count =
                    wallet.transactions().stream()
                            .filter(transaction -> transaction.inCategory(category.name()))
                            .count();
            BigDecimal total = wallet.sum(transaction -> transaction.inCategory(category.name()));
            table.row(
                    category.name(),
                    category.type() == TransactionType.INCOME ? "доход" : "расход",
                    category.budget().map(Money::format).orElse("-"),
                    Long.toString(count),
                    Money.format(total));
        }
        return table.render();
    }

    private void appendCategoryTotals(
            StringBuilder out, String title, Map<String, BigDecimal> totals) {
        out.append(title).append('\n');
        if (totals.isEmpty()) {
            out.append("  нет данных").append('\n');
            return;
        }
        totals.forEach((category, amount) ->
                out.append("  ")
                        .append(category)
                        .append(": ")
                        .append(Money.format(amount))
                        .append('\n'));
    }

    private String stateLabel(BudgetStatus status) {
        return switch (status.state(warningRatio)) {
            case OK -> "в норме";
            case NEAR_LIMIT -> "близко к лимиту";
            case EXHAUSTED -> "исчерпан";
            case EXCEEDED -> "ПРЕВЫШЕН";
        };
    }

    private static String describePeriod(TransactionFilter filter) {
        if (!filter.hasPeriod()) {
            return "всё время";
        }
        String from = filter.fromDate().map(Object::toString).orElse("начала");
        String to = filter.toDate().map(Object::toString).orElse("сегодня");
        return "с " + from + " по " + to;
    }

    private static String describeCategories(TransactionFilter filter) {
        return filter.hasCategories() ? String.join(", ", filter.categories()) : "все";
    }
}
