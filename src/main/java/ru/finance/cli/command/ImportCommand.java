package ru.finance.cli.command;

import ru.finance.cli.InputParser;
import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Wallet;
import ru.finance.core.service.ImportResult;

import java.nio.file.Path;

public final class ImportCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("import")
                    .group(CommandGroup.DATA)
                    .usage("import <json|csv> <файл>")
                    .description("Импорт операций, категорий и бюджетов из файла")
                    .detail("Операции с уже существующим id пропускаются, дубликатов не будет")
                    .detail("При любой ошибке в файле импорт отменяется целиком")
                    .detail("CSV: id,timestamp,type,category,amount,description")
                    .example("import json backup.json")
                    .example("import csv operations.csv")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(2, SPEC.usage());
        String format = args.require(0, "формат: json или csv");
        Path file = InputParser.parsePath(args.require(1, "файл"));
        Wallet wallet = context.wallet();
        ImportResult result = context.services().exchange().importInto(wallet, format, file);
        context.console()
                .success(
                        "Импорт завершён: добавлено операций "
                                + result.transactionsAdded()
                                + ", пропущено дубликатов "
                                + result.duplicatesSkipped()
                                + ", создано категорий "
                                + result.categoriesCreated()
                                + ", обновлено бюджетов "
                                + result.budgetsUpdated());
        context.showAlerts(context.services().notifications().overview(wallet));
    }
}
