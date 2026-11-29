package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;

public final class SaveCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("save")
                    .group(CommandGroup.DATA)
                    .usage("save")
                    .description("Сохранить кошелёк в файл, не выходя из приложения")
                    .detail("Сохранение выполняется автоматически при logout и exit")
                    .example("save")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        args.requireMaxPositional(0, SPEC.usage());
        context.session();
        context.services().sessions().save();
        context.console().success("Кошелёк сохранён");
    }
}
