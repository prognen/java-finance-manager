package ru.finance.core.domain;

import ru.finance.core.exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Money {

    public static final int SCALE = 2;
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000000");

    private Money() {}

    public static BigDecimal requirePositive(BigDecimal amount) {
        if (amount == null) {
            throw new ValidationException("Сумма не указана");
        }
        if (amount.signum() <= 0) {
            throw new ValidationException("Сумма должна быть больше нуля");
        }
        if (amount.stripTrailingZeros().scale() > SCALE) {
            throw new ValidationException(
                    "Сумма может содержать не более двух знаков после запятой");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException("Сумма слишком большая: максимум 1 000 000 000 000");
        }
        return normalize(amount);
    }

    public static BigDecimal normalize(BigDecimal amount) {
        return amount.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal zero() {
        return normalize(BigDecimal.ZERO);
    }

    public static String format(BigDecimal amount) {
        DecimalFormat format =
                new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return format.format(normalize(amount));
    }
}
