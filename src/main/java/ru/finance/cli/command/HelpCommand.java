package ru.finance.cli.command;

import ru.finance.cli.Console;
import ru.finance.cli.ParsedArgs;
import ru.finance.cli.Table;
import ru.finance.core.exception.NotFoundException;

import java.util.List;

public final class HelpCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("help")
                    .aliases("?", "помощь")
                    .group(CommandGroup.GENERAL)
                    .usage("help [команда]")
                    .description("Список команд или подробная справка по команде")
                    .detail("Справку по любой команде также можно получить так: <команда> --help")
                    .example("help")
                    .example("help expense")
                    .anonymous()
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(1, SPEC.usage());
        if (args.isEmpty()) {
            printOverview(context);
            return;
        }
        String name = args.require(0, "команда");
        Command command =
                context.registry()
                        .find(name)
                        .orElseThrow(() ->
                                new NotFoundException(
                                        "Команда «" + name + "» не найдена. Введите help"));
        printDetails(context.console(), command.spec());
    }

    public static void printDetails(Console console, CommandSpec spec) {
        console.print("Команда: " + spec.name());
        console.print("  " + spec.description());
        console.print("Использование:");
        console.print("  " + spec.usage());
        if (!spec.aliases().isEmpty()) {
            console.print("Синонимы: " + String.join(", ", spec.aliases()));
        }
        if (spec.requiresLogin()) {
            console.print("Требуется вход в систему");
        }
        printList(console, "Подробности:", spec.details());
        printList(console, "Примеры:", spec.examples());
    }

    private static void printOverview(CommandContext context) {
        Console console = context.console();
        console.print("Доступные команды:");
        for (CommandGroup group : CommandGroup.values()) {
            Table table = new Table("Команда", "Описание");
            context.registry().all().stream()
                    .map(Command::spec)
                    .filter(spec -> spec.group() == group)
                    .forEach(spec -> table.row(spec.usage(), spec.description()));
            if (!table.isEmpty()) {
                console.newLine();
                console.print(group.title());
                console.print(table.render());
            }
        }
        console.newLine();
        console.print("Подробнее о команде: help <команда>, например: help budget");
        console.print("Названия из нескольких слов берите в кавычки: \"Коммунальные услуги\"");
    }

    private static void printList(Console console, String title, List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        console.print(title);
        lines.forEach(line -> console.print("  " + line));
    }
}
