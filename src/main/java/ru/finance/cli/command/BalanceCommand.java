package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Wallet;

public final class BalanceCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("balance")
                    .aliases("bal", "баланс")
                    .group(CommandGroup.REPORTS)
                    .usage("balance")
                    .description("Текущий баланс кошелька")
                    .example("balance")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(0, SPEC.usage());
        Wallet wallet = context.wallet();
        context.console()
                .print(
                        "Баланс: "
                                + Money.format(wallet.balance())
                                + " (доходы: "
                                + Money.format(wallet.totalIncome())
                                + ", расходы: "
                                + Money.format(wallet.totalExpense())
                                + ")");
    }
}
