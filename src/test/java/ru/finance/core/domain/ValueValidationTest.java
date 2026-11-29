package ru.finance.core.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

class ValueValidationTest {

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "1000000000000.01"})
    void rejectsInvalidAmounts(String amount) {
        assertThatThrownBy(() -> Money.requirePositive(new BigDecimal(amount)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void normalizesAmountToTwoDecimals() {
        assertThat(Money.requirePositive(new BigDecimal("15.5")))
                .isEqualTo(new BigDecimal("15.50"));
    }

    @Test
    void formatsAmountWithThousandsSeparator() {
        assertThat(Money.format(new BigDecimal("63000"))).isEqualTo("63,000.00");
        assertThat(Money.format(new BigDecimal("-500"))).isEqualTo("-500.00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "Еда,Такси", "Еда;", "a\"b"})
    void rejectsInvalidCategoryNames(String name) {
        assertThatThrownBy(() -> CategoryNames.validate(name))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void rejectsTooLongCategoryName() {
        assertThatThrownBy(() -> CategoryNames.validate("x".repeat(CategoryNames.MAX_LENGTH + 1)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("слишком длинное");
    }

    @Test
    void normalizesCategoryWhitespace() {
        assertThat(CategoryNames.validate("  Коммунальные   услуги "))
                .isEqualTo("Коммунальные услуги");
    }

    @Test
    void loginIsNormalizedToLowerCase() {
        assertThat(User.validateLogin(" Alice ")).isEqualTo("alice");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ab", "with space", "пользователь", "../etc"})
    void rejectsInvalidLogins(String login) {
        assertThatThrownBy(() -> User.validateLogin(login)).isInstanceOf(ValidationException.class);
    }

    @Test
    void transactionRejectsTooLongDescription() {
        String description = "x".repeat(Transaction.MAX_DESCRIPTION_LENGTH + 1);
        assertThatThrownBy(() ->
                        Transaction.create(
                                TransactionType.EXPENSE,
                                "Еда",
                                BigDecimal.ONE,
                                LocalDateTime.now(),
                                description))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void transactionTypeParsesEnglishAndRussianNames() {
        assertThat(TransactionType.parse("income")).contains(TransactionType.INCOME);
        assertThat(TransactionType.parse("Расход")).contains(TransactionType.EXPENSE);
        assertThat(TransactionType.parse("other")).isEmpty();
    }
}
