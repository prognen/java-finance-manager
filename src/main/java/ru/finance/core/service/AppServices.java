package ru.finance.core.service;

import java.util.Objects;

public record AppServices(
        SessionService sessions,
        FinanceService finance,
        CategoryService categories,
        StatisticsService statistics,
        NotificationService notifications,
        TransferService transfers,
        ImportExportService exchange) {

    public AppServices {
        Objects.requireNonNull(sessions, "sessions");
        Objects.requireNonNull(finance, "finance");
        Objects.requireNonNull(categories, "categories");
        Objects.requireNonNull(statistics, "statistics");
        Objects.requireNonNull(notifications, "notifications");
        Objects.requireNonNull(transfers, "transfers");
        Objects.requireNonNull(exchange, "exchange");
    }
}
