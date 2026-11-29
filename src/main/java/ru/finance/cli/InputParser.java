package ru.finance.cli;

import ru.finance.core.domain.Money;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.service.TransactionFilter;

import java.math.BigDecimal;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public final class InputParser {

    private static final Pattern AMOUNT = Pattern.compile("[+-]?\\d+(\\.\\d+)?");
    private static final Pattern AMOUNT_CANDIDATE =
            Pattern.compile("[+-]?[\\d\\s_]*\\d([.,]\\d+)?");
    private static final DateTimeFormatter RU_DATE =
            DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);

    private InputParser() {}

    public static BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Сумма не указана");
        }
        String normalized = raw.trim().replace("_", "").replace(" ", "").replace(',', '.');
        if (!AMOUNT.matcher(normalized).matches()) {
            throw new ValidationException(
                    "Некорректная сумма «" + raw + "». Пример корректной суммы: 1500 или 1500.50");
        }
        BigDecimal amount = new BigDecimal(normalized);
        if (amount.signum() < 0) {
            throw new ValidationException("Сумма не может быть отрицательной: " + raw);
        }
        return Money.requirePositive(amount);
    }

    public static boolean looksLikeAmount(String token) {
        return token != null && AMOUNT_CANDIDATE.matcher(token.trim()).matches();
    }

    public static LocalDate parseDate(String raw) {
        String value = raw == null ? "" : raw.trim();
        try {
            if (value.contains(".")) {
                return LocalDate.parse(value, RU_DATE);
            }
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    "Некорректная дата «"
                            + raw
                            + "». Используйте формат ГГГГ-ММ-ДД или ДД.ММ.ГГГГ");
        }
    }

    public static YearMonth parseMonth(String raw) {
        try {
            return YearMonth.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(
                    "Некорректный месяц «" + raw + "». Используйте формат ГГГГ-ММ");
        }
    }

    public static TransactionType parseType(String raw) {
        return TransactionType.parse(raw)
                .orElseThrow(() ->
                        new ValidationException(
                                "Неизвестный тип «" + raw + "». Допустимо: income или expense"));
    }

    public static Path parsePath(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Не указан путь к файлу");
        }
        try {
            return Path.of(raw.trim());
        } catch (InvalidPathException e) {
            throw new ValidationException("Некорректный путь к файлу: " + raw);
        }
    }

    public static List<String> parseCategoryList(List<String> tokens) {
        if (tokens.stream().noneMatch(token -> token.contains(","))) {
            return tokens.stream().map(String::trim).filter(token -> !token.isEmpty()).toList();
        }
        List<String> names = new ArrayList<>();
        Arrays.stream(String.join(" ", tokens).split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .forEach(names::add);
        return names;
    }

    public static CategoryAmount splitCategoryAndAmount(List<String> tokens, String usage) {
        int amountIndex = -1;
        for (int i = 1; i < tokens.size(); i++) {
            if (looksLikeAmount(tokens.get(i))) {
                amountIndex = i;
                break;
            }
        }
        if (tokens.isEmpty()) {
            throw new ValidationException("Не указаны категория и сумма. Использование: " + usage);
        }
        if (amountIndex < 0) {
            if (tokens.size() > 1) {
                parseAmount(tokens.get(tokens.size() - 1));
            }
            throw new ValidationException("Не указана сумма. Использование: " + usage);
        }
        String category = String.join(" ", tokens.subList(0, amountIndex));
        BigDecimal amount = parseAmount(tokens.get(amountIndex));
        String rest = String.join(" ", tokens.subList(amountIndex + 1, tokens.size()));
        return new CategoryAmount(category, amount, rest);
    }

    public record CategoryAmount(String category, BigDecimal amount, String rest) {}

    public static TransactionFilter parseFilter(ParsedArgs args, List<String> categoryTokens) {
        LocalDate from = args.option("from").map(InputParser::parseDate).orElse(null);
        LocalDate to = args.option("to").map(InputParser::parseDate).orElse(null);
        if (args.option("month").isPresent()) {
            if (from != null || to != null) {
                throw new ValidationException("Используйте либо --month, либо --from/--to");
            }
            YearMonth month = parseMonth(args.option("month").orElseThrow());
            from = month.atDay(1);
            to = month.atEndOfMonth();
        }
        TransactionType type = args.option("type").map(InputParser::parseType).orElse(null);
        return new TransactionFilter(parseCategoryList(categoryTokens), from, to, type);
    }
}
