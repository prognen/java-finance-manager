package ru.finance.cli.command;

import ru.finance.cli.ParsedArgs;

public interface Command {

    CommandSpec spec();

    void execute(CommandContext context, ParsedArgs args);
}
