package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;

public final class LogoutCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("logout")
                    .group(CommandGroup.ACCOUNT)
                    .usage("logout")
                    .description("Сохранить кошелёк в файл и выйти из учётной записи")
                    .example("logout")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(0, SPEC.usage());
        context.services()
                .sessions()
                .logout()
                .ifPresent(session ->
                        context.console()
                                .success(
                                        "Данные сохранены. Пользователь «"
                                                + session.login()
                                                + "» вышел из системы"));
    }
}
