package ru.finance.cli;

import ru.finance.cli.command.Command;
import ru.finance.cli.command.CommandContext;
import ru.finance.cli.command.CommandSpec;
import ru.finance.cli.command.ExitCommand;
import ru.finance.cli.command.HelpCommand;
import ru.finance.core.exception.FinanceException;

import java.util.List;
import java.util.Optional;

public final class CommandLoop {

    private final CommandContext context;

    public CommandLoop(CommandContext context) {
        this.context = context;
    }

    public void run() {
        printBanner();
        while (!context.exitRequested()) {
            Optional<String> line = context.console().readLine(prompt());
            if (line.isEmpty()) {
                ExitCommand.shutdown(context);
                break;
            }
            handle(line.get());
        }
    }

    public void handle(String line) {
        String input = line.strip();
        if (input.isEmpty() || input.startsWith("#")) {
            return;
        }
        try {
            List<String> tokens = Tokenizer.tokenize(input);
            if (tokens.isEmpty()) {
                return;
            }
            dispatch(tokens.get(0), tokens.subList(1, tokens.size()));
        } catch (FinanceException e) {
            context.console().error(e.getMessage());
        } catch (RuntimeException e) {
            context.console()
                    .error(
                            "Непредвиденная ошибка: "
                                    + e
                                    + ". Данные не потеряны, попробуйте ещё раз");
        }
    }

    private void dispatch(String name, List<String> arguments) {
        Optional<Command> found = context.registry().find(name);
        if (found.isEmpty()) {
            String hint =
                    context.registry()
                            .suggest(name)
                            .map(suggestion -> " Возможно, вы имели в виду: " + suggestion + "?")
                            .orElse("");
            context.console()
                    .error("Неизвестная команда «" + name + "»." + hint + " Список команд: help");
            return;
        }
        Command command = found.get();
        CommandSpec spec = command.spec();
        if (arguments.contains("--help") || arguments.contains("-h")) {
            HelpCommand.printDetails(context.console(), spec);
            return;
        }
        if (spec.requiresLogin() && !context.services().sessions().isActive()) {
            context.console()
                    .error(
                            "Команда «"
                                    + spec.name()
                                    + "» доступна после входа. Используйте login <логин> <пароль>"
                                    + " или register <логин> <пароль>");
            return;
        }
        ParsedArgs args = ParsedArgs.parse(arguments, spec.valueOptions(), spec.flags());
        command.execute(context, args);
    }

    private String prompt() {
        return context.services()
                .sessions()
                .current()
                .map(session -> session.login() + "> ")
                .orElse("finance> ");
    }

    private void printBanner() {
        Console console = context.console();
        console.print("=== Менеджер личных финансов ===");
        console.print("Введите help для списка команд, exit для выхода.");
        console.print("Начните с register <логин> <пароль> или login <логин> <пароль>");
    }
}
