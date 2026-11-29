package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.User;

public final class RegisterCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("register")
                    .aliases("signup")
                    .group(CommandGroup.ACCOUNT)
                    .usage("register <логин> <пароль>")
                    .description("Регистрация нового пользователя с автоматическим входом")
                    .detail("Логин: 3-32 символа, латинские буквы, цифры, _ . -")
                    .detail("Пароль: 4-64 символа без пробелов")
                    .example("register alice secret123")
                    .anonymous()
                    .build();

    private final LoginCommand login;

    public RegisterCommand(LoginCommand login) {
        this.login = login;
    }

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(2, SPEC.usage());
        String loginName = args.require(0, "логин");
        String password = args.require(1, "пароль");
        User user = context.services().sessions().register(loginName, password);
        context.console().success("Пользователь «" + user.login() + "» зарегистрирован");
        login.signIn(context, user.login(), password);
    }
}
