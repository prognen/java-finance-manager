package ru.finance.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.service.ImportExportService;
import ru.finance.core.service.ImportResult;
import ru.finance.infra.exchange.Csv;
import ru.finance.infra.exchange.CsvExchangeFormat;
import ru.finance.infra.exchange.JsonExchangeFormat;
import ru.finance.infra.json.JsonMappers;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

class ExchangeFormatTest {

    private final ImportExportService exchange =
            new ImportExportService(
                    List.of(new JsonExchangeFormat(JsonMappers.create()), new CsvExchangeFormat()));

    @TempDir private Path directory;

    private Wallet source;

    @BeforeEach
    void setUp() {
        source = new Wallet("alice");
        source.addCategory("Еда", TransactionType.EXPENSE);
        source.addCategory("Зарплата", TransactionType.INCOME);
        source.setBudget("Еда", new BigDecimal("4000"));
        source.addTransaction(transaction(TransactionType.EXPENSE, "Еда", "300", "обед, кафе"));
        source.addTransaction(transaction(TransactionType.INCOME, "Зарплата", "20000", ""));
    }

    @Test
    void jsonExportAndImportRestoresFullSnapshot() {
        Path file = directory.resolve("backup.json");
        exchange.export(source, "json", file);
        Wallet target = new Wallet("bob");

        ImportResult result = exchange.importInto(target, "JSON", file);

        assertThat(result.transactionsAdded()).isEqualTo(2);
        assertThat(result.categoriesCreated()).isEqualTo(2);
        assertThat(result.budgetsUpdated()).isEqualTo(1);
        assertThat(target.balance()).isEqualByComparingTo(source.balance());
        assertThat(target.requireCategory("Еда").hasBudget()).isTrue();
    }

    @Test
    void csvRoundTripSkipsDuplicatesOnSecondImport() {
        Path file = directory.resolve("ops.csv");
        exchange.export(source, "csv", file);
        Wallet target = new Wallet("bob");

        ImportResult first = exchange.importInto(target, "csv", file);
        ImportResult second = exchange.importInto(target, "csv", file);

        assertThat(first.transactionsAdded()).isEqualTo(2);
        assertThat(second.transactionsAdded()).isZero();
        assertThat(second.duplicatesSkipped()).isEqualTo(2);
        assertThat(target.transactions())
                .extracting(Transaction::description)
                .contains("обед, кафе");
    }

    @Test
    void invalidCsvRowCancelsWholeImport() throws IOException {
        Path file = directory.resolve("bad.csv");
        Files.writeString(
                file,
                String.join(
                        "\n",
                        String.join(",", CsvExchangeFormat.HEADER),
                        ",2026-11-01,EXPENSE,Еда,100,",
                        ",2026-11-02,EXPENSE,Еда,abc,",
                        ""));
        Wallet target = new Wallet("bob");

        assertThatThrownBy(() -> exchange.importInto(target, "csv", file))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("строка 3");
        assertThat(target.transactions()).isEmpty();
    }

    @Test
    void conflictingCategoryTypeCancelsImportWithoutPartialChanges() {
        Path file = directory.resolve("ops.csv");
        exchange.export(source, "csv", file);
        Wallet target = new Wallet("bob");
        target.addCategory("Зарплата", TransactionType.EXPENSE);

        assertThatThrownBy(() -> exchange.importInto(target, "csv", file))
                .isInstanceOf(ValidationException.class);
        assertThat(target.transactions()).isEmpty();
        assertThat(target.findCategory("Еда")).isEmpty();
    }

    @Test
    void unknownFormatAndMissingFileAreReported() {
        assertThatThrownBy(() -> exchange.export(source, "xml", directory.resolve("a.xml")))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("json, csv");
        assertThatThrownBy(
                        () -> exchange.importInto(source, "json", directory.resolve("none.json")))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("не найден");
    }

    @Test
    void csvParserHandlesQuotesCommasAndNewLines() {
        String line = Csv.line(List.of("a,b", "say \"hi\"", "multi\nline", "plain"));

        List<List<String>> rows = Csv.parse(line + "\r\nx,,z\n");

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0)).containsExactly("a,b", "say \"hi\"", "multi\nline", "plain");
        assertThat(rows.get(1)).containsExactly("x", "", "z");
    }

    @Test
    void csvParserRejectsUnclosedQuote() {
        assertThatThrownBy(() -> Csv.parse("\"open,field\n"))
                .isInstanceOf(ValidationException.class);
    }

    private static Transaction transaction(
            TransactionType type, String category, String amount, String description) {
        return Transaction.create(
                type,
                category,
                new BigDecimal(amount),
                LocalDateTime.of(2026, 11, 1, 12, 0),
                description);
    }
}
