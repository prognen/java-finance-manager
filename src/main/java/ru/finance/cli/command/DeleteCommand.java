package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.Wallet;

public final class DeleteCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("delete")
                    .aliases("undo")
                    .group(CommandGroup.OPERATIONS)
                    .usage("delete <id>")
                    .description("Удалить ошибочную операцию по id (из команды history)")
                    .detail("Достаточно первых 4-8 символов id")
                    .example("delete 1a2b3c4d")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(1, SPEC.usage());
        Wallet wallet = context.wallet();
        Transaction removed =
                context.services()
                        .finance()
                        .deleteTransaction(wallet, args.require(0, "id операции"));
        context.console()
                .success(
                        "Операция удалена: "
                                + removed.type().singular()
                                + " "
                                + removed.category()
                                + " "
                                + Money.format(removed.amount())
                                + ". Баланс: "
                                + Money.format(wallet.balance()));
    }
}
