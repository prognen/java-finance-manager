package ru.finance.cli.command;

import ru.finance.cli.InputParser;
import ru.finance.cli.InputParser.CategoryAmount;
import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Category;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.service.BudgetChange;
import ru.finance.core.service.BudgetStatus;
import ru.finance.core.service.TransactionFilter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public final class BudgetCommand implements Command {

    private static final String SET_USAGE = "budget set <категория> <сумма>";

    private static final CommandSpec SPEC =
            CommandSpec.builder("budget")
                    .aliases("budgets", "бюджет")
                    .group(CommandGroup.PLANNING)
                    .usage("budget <list|set|edit|remove> ...")
                    .description("Бюджеты (лимиты) по категориям расходов")
                    .detail("budget list - бюджеты, потрачено и оставшийся лимит")
                    .detail(SET_USAGE + " - установить или изменить бюджет")
                    .detail("budget edit <категория> <сумма> - изменить существующий бюджет")
                    .detail("budget remove <категория> - снять бюджет")
                    .detail("Предупреждение выводится при 80% лимита, при исчерпании и превышении")
                    .example("budget set Еда 4000")
                    .example("budget set Коммунальные услуги 2500")
                    .example("budget edit Еда 5000")
                    .example("budget remove Развлечения")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        String action = args.get(0).orElse("list").toLowerCase(Locale.ROOT);
        Wallet wallet = context.wallet();
        switch (action) {
            case "list", "ls" -> list(context, wallet);
            case "set" -> set(context, wallet, args, false);
            case "edit", "update" -> set(context, wallet, args, true);
            case "remove", "delete", "rm" -> {
                args.require(1, "категория");
                String name = args.joinFrom(1);
                BigDecimal previous = context.services().categories().removeBudget(wallet, name);
                context.console()
                        .success(
                                "Бюджет для «"
                                        + wallet.requireCategory(name).name()
                                        + "» снят (был "
                                        + Money.format(previous)
                                        + ")");
            }
            default ->
                    throw new ValidationException(
                            "Неизвестное действие «"
                                    + action
                                    + "». Используйте: list, set, edit, remove");
        }
    }

    private static void set(
            CommandContext context, Wallet wallet, ParsedArgs args, boolean editOnly) {
        CategoryAmount input = InputParser.splitCategoryAndAmount(args.from(1), SET_USAGE);
        if (!input.rest().isBlank()) {
            throw new ValidationException("Лишние аргументы после суммы: " + input.rest());
        }
        if (editOnly) {
            Category category = wallet.requireCategory(input.category());
            if (!category.hasBudget()) {
                throw new ValidationException(
                        "Для категории «"
                                + category.name()
                                + "» бюджет ещё не установлен. Используйте: "
                                + SET_USAGE);
            }
        }
        BudgetChange change =
                context.services().categories().setBudget(wallet, input.category(), input.amount());
        String name = change.category().name();
        if (change.categoryCreated()) {
            context.console().info("Создана новая категория расходов «" + name + "»");
        }
        String limit = Money.format(change.category().budget().orElseThrow());
        String message =
                change.previousLimit()
                        .map(old ->
                                "Бюджет для «"
                                        + name
                                        + "» изменён: "
                                        + Money.format(old)
                                        + " -> "
                                        + limit)
                        .orElse("Бюджет для «" + name + "» установлен: " + limit);
        context.console().success(message);
        context.showAlerts(change.alerts());
    }

    private static void list(CommandContext context, Wallet wallet) {
        List<BudgetStatus> statuses =
                context.services().statistics().budgets(wallet, TransactionFilter.all());
        if (statuses.isEmpty()) {
            context.console().info("Бюджеты не установлены. Пример: " + "budget set Еда 4000");
            return;
        }
        context.console().print(context.renderer().budgets(statuses));
    }
}
