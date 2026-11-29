package ru.finance.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import ru.finance.cli.InputParser.CategoryAmount;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.service.TransactionFilter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

class InputParsingTest {

    @Test
    void tokenizerSupportsQuotedArguments() {
        assertThat(Tokenizer.tokenize("  expense \"Коммунальные услуги\"  3000 'за ноябрь' "))
                .containsExactly("expense", "Коммунальные услуги", "3000", "за ноябрь");
    }

    @Test
    void tokenizerRejectsUnclosedQuote() {
        assertThatThrownBy(() -> Tokenizer.tokenize("expense \"Еда 300"))
                .isInstanceOf(ValidationException.class);
    }

    @ParameterizedTest
    @CsvSource({
        "1500,1500.00",
        "1500.5,1500.50",
        "'1500,25',1500.25",
        "1_000,1000.00",
        "+10,10.00"
    })
    void parsesAmountFormats(String raw, String expected) {
        assertThat(InputParser.parseAmount(raw)).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "-100", "0", "1.234", "12a", "1e5"})
    void rejectsInvalidAmounts(String raw) {
        assertThatThrownBy(() -> InputParser.parseAmount(raw))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void parsesIsoAndRussianDates() {
        assertThat(InputParser.parseDate("2026-11-05")).isEqualTo(LocalDate.of(2026, 11, 5));
        assertThat(InputParser.parseDate("05.11.2026")).isEqualTo(LocalDate.of(2026, 11, 5));
        assertThatThrownBy(() -> InputParser.parseDate("31.02.2026"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void splitsMultiWordCategoryFromAmountAndDescription() {
        CategoryAmount parsed =
                InputParser.splitCategoryAndAmount(
                        List.of("Коммунальные", "услуги", "3000", "за", "ноябрь"), "usage");

        assertThat(parsed.category()).isEqualTo("Коммунальные услуги");
        assertThat(parsed.amount()).isEqualByComparingTo("3000");
        assertThat(parsed.rest()).isEqualTo("за ноябрь");
    }

    @Test
    void missingOrBadAmountProducesClearError() {
        assertThatThrownBy(() -> InputParser.splitCategoryAndAmount(List.of("Еда"), "usage"))
                .hasMessageContaining("Не указана сумма");
        assertThatThrownBy(() -> InputParser.splitCategoryAndAmount(List.of("Еда", "abc"), "usage"))
                .hasMessageContaining("Некорректная сумма «abc»");
    }

    @Test
    void categoryListSupportsSpacesAndCommas() {
        assertThat(InputParser.parseCategoryList(List.of("Еда", "Такси")))
                .containsExactly("Еда", "Такси");
        assertThat(InputParser.parseCategoryList(List.of("Коммунальные", "услуги,", "Еда")))
                .containsExactly("Коммунальные услуги", "Еда");
    }

    @Test
    void parsedArgsSeparatesOptionsFromPositional() {
        ParsedArgs args =
                ParsedArgs.parse(
                        List.of("Еда", "--from", "2026-11-01", "Такси", "--to=2026-11-30"),
                        Set.of("from", "to"),
                        Set.of());

        assertThat(args.positional()).containsExactly("Еда", "Такси");
        assertThat(args.option("from")).contains("2026-11-01");
        assertThat(args.option("to")).contains("2026-11-30");
    }

    @Test
    void parsedArgsRejectsUnknownAndEmptyOptions() {
        assertThatThrownBy(() -> ParsedArgs.parse(List.of("--force"), Set.of(), Set.of()))
                .hasMessageContaining("Неизвестный параметр --force");
        assertThatThrownBy(() -> ParsedArgs.parse(List.of("--from"), Set.of("from"), Set.of()))
                .hasMessageContaining("не указано значение");
    }

    @Test
    void monthOptionBuildsPeriod() {
        ParsedArgs args =
                ParsedArgs.parse(List.of("--month", "2026-02"), Set.of("month"), Set.of());

        TransactionFilter filter = InputParser.parseFilter(args, List.of());

        assertThat(filter.from()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(filter.to()).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void tableAlignsColumns() {
        String table = new Table("Категория", "Сумма").alignRight(1).row("Еда", "800.00").render();

        assertThat(table.lines())
                .containsExactly(
                        "+-----------+--------+",
                        "| Категория | Сумма  |",
                        "+-----------+--------+",
                        "| Еда       | 800.00 |",
                        "+-----------+--------+");
    }
}
