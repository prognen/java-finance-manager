package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;

public final class ExitCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("exit")
                    .aliases("quit", "q", "выход")
                    .group(CommandGroup.GENERAL)
                    .usage("exit")
                    .description("Сохранить данные и выйти из приложения")
                    .example("exit")
                    .anonymous()
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(0, SPEC.usage());
        shutdown(context);
    }

    public static void shutdown(CommandContext context) {
        context.services()
                .sessions()
                .logout()
                .ifPresent(session ->
                        context.console()
                                .success(
                                        "Кошелёк пользователя «" + session.login() + "» сохранён"));
        context.console().info("До свидания!");
        context.requestExit();
    }
}
