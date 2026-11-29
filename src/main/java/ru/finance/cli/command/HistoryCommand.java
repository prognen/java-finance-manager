package ru.finance.cli.command;

import ru.finance.cli.InputParser;
import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Transaction;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.service.HistoryResult;
import ru.finance.core.service.TransactionFilter;

import java.util.List;

public final class HistoryCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("history")
                    .aliases("list", "операции")
                    .group(CommandGroup.OPERATIONS)
                    .usage(
                            "history [категории] [--type income|expense] [--from ДАТА] [--to ДАТА]"
                                    + " [--month ГГГГ-ММ] [--last N]")
                    .description("История операций с фильтрами")
                    .detail("Несколько категорий перечисляются через пробел или запятую")
                    .example("history")
                    .example("history Еда Такси")
                    .example("history --type expense --month 2026-11")
                    .example("history --last 5")
                    .options("type", "from", "to", "month", "last")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        TransactionFilter filter = InputParser.parseFilter(args, args.positional());
        HistoryResult result = context.services().statistics().history(context.wallet(), filter);
        result.missingCategories()
                .forEach(name -> context.console().warning("Категория «" + name + "» не найдена"));
        List<Transaction> transactions = limit(result.transactions(), args);
        if (transactions.isEmpty()) {
            context.console().info("Операции не найдены");
            return;
        }
        context.console().print(context.renderer().transactions(transactions));
        context.console().info("Показано операций: " + transactions.size());
    }

    private static List<Transaction> limit(List<Transaction> transactions, ParsedArgs args) {
        if (args.option("last").isEmpty()) {
            return transactions;
        }
        String raw = args.option("last").orElseThrow();
        int count;
        try {
            count = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Параметр --last должен быть целым числом: " + raw);
        }
        if (count <= 0) {
            throw new ValidationException("Параметр --last должен быть больше нуля");
        }
        int from = Math.max(0, transactions.size() - count);
        return transactions.subList(from, transactions.size());
    }
}
