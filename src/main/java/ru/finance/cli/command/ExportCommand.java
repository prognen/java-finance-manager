package ru.finance.cli.command;

import ru.finance.cli.InputParser;
import ru.finance.cli.ParsedArgs;

import java.nio.file.Path;

public final class ExportCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("export")
                    .group(CommandGroup.DATA)
                    .usage("export <json|csv> <файл>")
                    .description(
                            "Экспорт данных кошелька в JSON (полный снимок) или CSV (операции)")
                    .example("export json backup.json")
                    .example("export csv operations.csv")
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
        context.services().exchange().export(context.wallet(), format, file);
        context.console().success("Данные экспортированы в " + file.toAbsolutePath());
    }
}
