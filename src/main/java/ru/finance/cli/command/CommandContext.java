package ru.finance.cli.command;

import ru.finance.cli.Console;
import ru.finance.cli.ReportRenderer;
import ru.finance.core.domain.Wallet;
import ru.finance.core.service.Alert;
import ru.finance.core.service.AppServices;
import ru.finance.core.service.Session;

import java.util.List;

public final class CommandContext {

    private final AppServices services;
    private final Console console;
    private final ReportRenderer renderer;
    private final CommandRegistry registry;
    private boolean exitRequested;

    public CommandContext(
            AppServices services,
            Console console,
            ReportRenderer renderer,
            CommandRegistry registry) {
        this.services = services;
        this.console = console;
        this.renderer = renderer;
        this.registry = registry;
    }

    public AppServices services() {
        return services;
    }

    public Console console() {
        return console;
    }

    public ReportRenderer renderer() {
        return renderer;
    }

    public CommandRegistry registry() {
        return registry;
    }

    public Session session() {
        return services.sessions().requireCurrent();
    }

    public Wallet wallet() {
        return session().wallet();
    }

    public void showAlerts(List<Alert> alerts) {
        alerts.forEach(console::alert);
    }

    public void requestExit() {
        exitRequested = true;
    }

    public boolean exitRequested() {
        return exitRequested;
    }
}
