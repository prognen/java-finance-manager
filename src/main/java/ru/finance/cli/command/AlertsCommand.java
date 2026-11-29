package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;
import ru.finance.core.service.Alert;

import java.util.List;

public final class AlertsCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("alerts")
                    .aliases("notifications", "оповещения")
                    .group(CommandGroup.REPORTS)
                    .usage("alerts")
                    .description("Все активные оповещения: бюджеты и баланс")
                    .detail("Бюджет использован на 80% и более, исчерпан или превышен")
                    .detail("Расходы превысили доходы, баланс равен нулю")
                    .example("alerts")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(0, SPEC.usage());
        List<Alert> alerts = context.services().notifications().overview(context.wallet());
        if (alerts.isEmpty()) {
            context.console().success("Активных оповещений нет, финансы в порядке");
            return;
        }
        context.showAlerts(alerts);
    }
}
