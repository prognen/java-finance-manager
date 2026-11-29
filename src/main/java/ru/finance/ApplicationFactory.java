package ru.finance;

import com.fasterxml.jackson.databind.ObjectMapper;

import ru.finance.cli.CommandLoop;
import ru.finance.cli.Console;
import ru.finance.cli.ReportRenderer;
import ru.finance.cli.command.AlertsCommand;
import ru.finance.cli.command.BalanceCommand;
import ru.finance.cli.command.BudgetCommand;
import ru.finance.cli.command.CategoryCommand;
import ru.finance.cli.command.CommandContext;
import ru.finance.cli.command.CommandRegistry;
import ru.finance.cli.command.DeleteCommand;
import ru.finance.cli.command.ExitCommand;
import ru.finance.cli.command.ExportCommand;
import ru.finance.cli.command.HelpCommand;
import ru.finance.cli.command.HistoryCommand;
import ru.finance.cli.command.ImportCommand;
import ru.finance.cli.command.LoginCommand;
import ru.finance.cli.command.LogoutCommand;
import ru.finance.cli.command.OperationCommand;
import ru.finance.cli.command.RegisterCommand;
import ru.finance.cli.command.SaveCommand;
import ru.finance.cli.command.StatsCommand;
import ru.finance.cli.command.TransferCommand;
import ru.finance.core.port.PasswordHasher;
import ru.finance.core.port.UserRepository;
import ru.finance.core.port.WalletRepository;
import ru.finance.core.service.AppServices;
import ru.finance.core.service.AuthService;
import ru.finance.core.service.CategoryService;
import ru.finance.core.service.FinanceService;
import ru.finance.core.service.ImportExportService;
import ru.finance.core.service.NotificationService;
import ru.finance.core.service.SessionService;
import ru.finance.core.service.StatisticsService;
import ru.finance.core.service.TransferService;
import ru.finance.infra.exchange.CsvExchangeFormat;
import ru.finance.infra.exchange.JsonExchangeFormat;
import ru.finance.infra.json.JsonFileUserRepository;
import ru.finance.infra.json.JsonFileWalletRepository;
import ru.finance.infra.json.JsonMappers;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

public final class ApplicationFactory {

    private ApplicationFactory() {}

    public static Application create(
            Path dataDirectory, Console console, Clock clock, PasswordHasher hasher) {
        ObjectMapper mapper = JsonMappers.create();
        UserRepository users =
                new JsonFileUserRepository(dataDirectory.resolve("users.json"), mapper);
        WalletRepository wallets =
                new JsonFileWalletRepository(dataDirectory.resolve("wallets"), mapper);
        return create(users, wallets, mapper, console, clock, hasher);
    }

    public static Application create(
            UserRepository users,
            WalletRepository wallets,
            ObjectMapper mapper,
            Console console,
            Clock clock,
            PasswordHasher hasher) {
        NotificationService notifications = new NotificationService();
        SessionService sessions = new SessionService(new AuthService(users, hasher), wallets);
        AppServices services =
                new AppServices(
                        sessions,
                        new FinanceService(clock, notifications),
                        new CategoryService(notifications),
                        new StatisticsService(),
                        notifications,
                        new TransferService(users, wallets, clock, notifications),
                        new ImportExportService(
                                List.of(new JsonExchangeFormat(mapper), new CsvExchangeFormat())));
        CommandRegistry registry = registry();
        CommandContext context =
                new CommandContext(
                        services,
                        console,
                        new ReportRenderer(notifications.warningRatio()),
                        registry);
        return new Application(new CommandLoop(context), sessions);
    }

    private static CommandRegistry registry() {
        LoginCommand login = new LoginCommand();
        return new CommandRegistry()
                .register(new RegisterCommand(login))
                .register(login)
                .register(new LogoutCommand())
                .register(OperationCommand.income())
                .register(OperationCommand.expense())
                .register(new HistoryCommand())
                .register(new DeleteCommand())
                .register(new CategoryCommand())
                .register(new BudgetCommand())
                .register(new StatsCommand())
                .register(new BalanceCommand())
                .register(new AlertsCommand())
                .register(new TransferCommand())
                .register(new ExportCommand())
                .register(new ImportCommand())
                .register(new SaveCommand())
                .register(new HelpCommand())
                .register(new ExitCommand());
    }

    public record Application(CommandLoop loop, SessionService sessions) {}
}
