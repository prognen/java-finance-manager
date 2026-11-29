package ru.finance.cli.command;

import ru.finance.cli.InputParser;
import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Money;
import ru.finance.core.domain.Wallet;
import ru.finance.core.service.TransferResult;

public final class TransferCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("transfer")
                    .aliases("send", "перевод")
                    .group(CommandGroup.DATA)
                    .usage("transfer <логин получателя> <сумма> [описание]")
                    .description("Перевод другому пользователю")
                    .detail("У отправителя фиксируется расход «Переводы исходящие»")
                    .detail("У получателя фиксируется доход «Переводы входящие»")
                    .detail("Сумма перевода не может превышать текущий баланс")
                    .example("transfer bob 1500")
                    .example("transfer bob 500 возврат долга")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        Wallet wallet = context.wallet();
        String receiver = args.require(0, "логин получателя");
        var amount = InputParser.parseAmount(args.require(1, "сумма"));
        TransferResult result =
                context.services().transfers().transfer(wallet, receiver, amount, args.joinFrom(2));
        context.console()
                .success(
                        "Перевод "
                                + Money.format(amount)
                                + " пользователю «"
                                + result.receiver()
                                + "» выполнен. Баланс: "
                                + Money.format(wallet.balance()));
        context.showAlerts(result.alerts());
    }
}
