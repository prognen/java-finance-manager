package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Wallet;
import ru.finance.core.service.Alert;
import ru.finance.core.service.Session;

import java.util.List;

public final class LoginCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("login")
                    .aliases("signin")
                    .group(CommandGroup.ACCOUNT)
                    .usage("login <логин> <пароль>")
                    .description("Вход в систему и загрузка кошелька из файла")
                    .example("login alice secret123")
                    .anonymous()
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(2, SPEC.usage());
        signIn(context, args.require(0, "логин"), args.require(1, "пароль"));
    }

    void signIn(CommandContext context, String login, String password) {
        Session session = context.services().sessions().login(login, password);
        Wallet wallet = session.wallet();
        context.console()
                .success(
                        "Добро пожаловать, "
                                + session.login()
                                + "! Баланс: "
                                + Money.format(wallet.balance())
                                + ", операций: "
                                + wallet.transactions().size()
                                + ", категорий: "
                                + wallet.categories().size());
        List<Alert> alerts = context.services().notifications().overview(wallet);
        context.showAlerts(alerts);
    }
}
