package ru.finance.infra.exchange;

import ru.finance.core.domain.Category;
import ru.finance.core.domain.CategoryNames;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.domain.WalletSnapshot;
import ru.finance.core.exception.FinanceException;
import ru.finance.core.exception.StorageException;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.port.ExchangeFormat;
import ru.finance.infra.json.AtomicFiles;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class CsvExchangeFormat implements ExchangeFormat {

    public static final List<String> HEADER =
            List.of("id", "timestamp", "type", "category", "amount", "description");

    private static final int MAX_REPORTED_ERRORS = 5;

    @Override
    public String id() {
        return "csv";
    }

    @Override
    public void write(Wallet wallet, Path file) {
        StringBuilder content = new StringBuilder(Csv.line(HEADER)).append('\n');
        for (Transaction transaction : wallet.transactions()) {
            content.append(
                            Csv.line(
                                    List.of(
                                            transaction.id().toString(),
                                            transaction.timestamp().toString(),
                                            transaction.type().name(),
                                            transaction.category(),
                                            transaction.amount().toPlainString(),
                                            transaction.description())))
                    .append('\n');
        }
        AtomicFiles.write(file, content.toString());
    }

    @Override
    public WalletSnapshot read(Path file) {
        List<List<String>> rows = Csv.parse(readContent(file));
        if (rows.isEmpty()) {
            throw new ValidationException("CSV-файл " + file + " пуст");
        }
        List<String> header =
                rows.get(0).stream().map(value -> value.trim().toLowerCase(Locale.ROOT)).toList();
        if (!header.equals(HEADER)) {
            throw new ValidationException(
                    "Неверный заголовок CSV. Ожидается: " + String.join(",", HEADER));
        }
        Map<String, Category> categories = new LinkedHashMap<>();
        List<Transaction> transactions = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            try {
                Transaction transaction = parseRow(rows.get(i));
                categories.putIfAbsent(
                        CategoryNames.key(transaction.category()),
                        new Category(transaction.category(), transaction.type()));
                transactions.add(transaction);
            } catch (FinanceException | IllegalArgumentException | DateTimeParseException e) {
                errors.add("строка " + (i + 1) + ": " + e.getMessage());
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(
                    "Импорт отменён, найдено ошибок: "
                            + errors.size()
                            + ". "
                            + String.join(
                                    "; ",
                                    errors.subList(
                                            0, Math.min(MAX_REPORTED_ERRORS, errors.size()))));
        }
        return new WalletSnapshot(List.copyOf(categories.values()), transactions);
    }

    private static Transaction parseRow(List<String> row) {
        if (row.size() != HEADER.size()) {
            throw new ValidationException(
                    "ожидается " + HEADER.size() + " столбцов, найдено " + row.size());
        }
        UUID id = row.get(0).isBlank() ? UUID.randomUUID() : UUID.fromString(row.get(0).trim());
        LocalDateTime timestamp = parseTimestamp(row.get(1).trim());
        TransactionType type =
                TransactionType.parse(row.get(2))
                        .orElseThrow(() ->
                                new ValidationException("неизвестный тип «" + row.get(2) + "»"));
        BigDecimal amount = parseAmount(row.get(4));
        return new Transaction(id, type, row.get(3), amount, timestamp, row.get(5));
    }

    private static LocalDateTime parseTimestamp(String value) {
        if (value.length() == 10) {
            return LocalDate.parse(value).atStartOfDay();
        }
        return LocalDateTime.parse(value);
    }

    private static BigDecimal parseAmount(String value) {
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("некорректная сумма «" + value + "»");
        }
    }

    private static String readContent(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new ValidationException("Файл не найден: " + file);
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException(
                    "Не удалось прочитать файл " + file + ": " + e.getMessage(), e);
        }
    }
}
