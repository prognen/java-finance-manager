package ru.finance.core.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record BudgetStatus(String category, BigDecimal limit, BigDecimal spent) {

    public enum State {
        OK,
        NEAR_LIMIT,
        EXHAUSTED,
        EXCEEDED
    }

    public BigDecimal remaining() {
        return limit.subtract(spent);
    }

    public int usedPercent() {
        return spent.multiply(BigDecimal.valueOf(100))
                .divide(limit, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public State state(BigDecimal warningRatio) {
        int comparison = spent.compareTo(limit);
        if (comparison > 0) {
            return State.EXCEEDED;
        }
        if (comparison == 0) {
            return State.EXHAUSTED;
        }
        if (spent.compareTo(limit.multiply(warningRatio)) >= 0) {
            return State.NEAR_LIMIT;
        }
        return State.OK;
    }
}
