package ru.finance.cli.command;

import ru.finance.cli.FileOutput;
import ru.finance.cli.InputParser;
import ru.finance.cli.ParsedArgs;
import ru.finance.core.service.Summary;
import ru.finance.core.service.TransactionFilter;

import java.nio.file.Path;

public final class StatsCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("stats")
                    .aliases("report", "summary", "статистика")
                    .group(CommandGroup.REPORTS)
                    .usage(
                            "stats [категории] [--from ДАТА] [--to ДАТА] [--month ГГГГ-ММ]"
                                    + " [--out файл]")
                    .description("Общие доходы и расходы, суммы по категориям, бюджеты и остатки")
                    .detail("Без параметров - статистика по всем категориям за всё время")
                    .detail("Несколько категорий: через пробел или через запятую")
                    .detail("Если категория не найдена, выводится предупреждение")
                    .detail("--out сохраняет отчёт в текстовый файл вместо вывода в терминал")
                    .example("stats")
                    .example("stats Еда Такси")
                    .example("stats Коммунальные услуги, Еда")
                    .example("stats --from 2026-11-01 --to 2026-11-30")
                    .example("stats --month 2026-11 --out report.txt")
                    .options("from", "to", "month", "out")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        TransactionFilter filter = InputParser.parseFilter(args, args.positional());
        Path out = args.option("out").map(InputParser::parsePath).orElse(null);
        Summary summary = context.services().statistics().summarize(context.wallet(), filter);
        summary.missingCategories()
                .forEach(name ->
                        context.console()
                                .warning("Категория «" + name + "» не найдена и пропущена"));
        String report = context.renderer().summary(context.session().login(), summary);
        if (out == null) {
            context.console().print(report);
            return;
        }
        Path written = FileOutput.write(out, report);
        context.console().success("Отчёт сохранён в файл " + written);
    }
}
