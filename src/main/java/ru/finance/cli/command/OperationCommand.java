package ru.finance.cli.command;

import ru.finance.cli.InputParser;
import ru.finance.cli.InputParser.CategoryAmount;
import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.service.OperationRequest;
import ru.finance.core.service.OperationResult;

import java.time.LocalDate;

public final class OperationCommand implements Command {

    private final TransactionType type;
    private final CommandSpec spec;

    private OperationCommand(TransactionType type, CommandSpec spec) {
        this.type = type;
        this.spec = spec;
    }

    public static OperationCommand income() {
        return new OperationCommand(
                TransactionType.INCOME,
                CommandSpec.builder("income")
                        .aliases("доход")
                        .group(CommandGroup.OPERATIONS)
                        .usage("income <категория> <сумма> [описание] [--date ГГГГ-ММ-ДД]")
                        .description("Добавить доход")
                        .detail("Если категории нет, она будет создана автоматически")
                        .detail(
                                "Сумма: положительное число, до двух знаков после точки или"
                                        + " запятой")
                        .detail("--date позволяет указать дату операции в прошлом")
                        .example("income Зарплата 40000")
                        .example("income Бонус 3000 премия за квартал")
                        .example("income Зарплата 20000 --date 2026-10-25")
                        .options("date")
                        .build());
    }

    public static OperationCommand expense() {
        return new OperationCommand(
                TransactionType.EXPENSE,
                CommandSpec.builder("expense")
                        .aliases("расход", "spend")
                        .group(CommandGroup.OPERATIONS)
                        .usage("expense <категория> <сумма> [описание] [--date ГГГГ-ММ-ДД]")
                        .description("Добавить расход (с проверкой бюджета и баланса)")
                        .detail("Если категории нет, она будет создана автоматически")
                        .detail("Категорию из нескольких слов можно писать без кавычек")
                        .example("expense Еда 300")
                        .example("expense Коммунальные услуги 3000 за ноябрь")
                        .example("expense Такси 1500 --date 2026-11-01")
                        .options("date")
                        .build());
    }

    @Override
    public CommandSpec spec() {
        return spec;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        Wallet wallet = context.wallet();
        CategoryAmount input = InputParser.splitCategoryAndAmount(args.positional(), spec.usage());
        LocalDate date = args.option("date").map(InputParser::parseDate).orElse(null);
        OperationRequest request =
                new OperationRequest(type, input.category(), input.amount(), input.rest(), date);
        OperationResult result = context.services().finance().add(wallet, request);
        Transaction transaction = result.transaction();
        if (result.categoryCreated()) {
            context.console()
                    .info(
                            "Создана новая категория "
                                    + (type == TransactionType.INCOME ? "доходов" : "расходов")
                                    + " «"
                                    + transaction.category()
                                    + "»");
        }
        context.console()
                .success(
                        (type == TransactionType.INCOME ? "Доход" : "Расход")
                                + " добавлен: "
                                + transaction.category()
                                + " "
                                + Money.format(transaction.amount())
                                + " [id "
                                + transaction.shortId()
                                + "]. Баланс: "
                                + Money.format(wallet.balance()));
        context.showAlerts(result.alerts());
    }
}
