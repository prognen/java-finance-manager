package ru.finance.core.service;

import ru.finance.core.domain.Wallet;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class Fixtures {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    private Fixtures() {}

    static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    static Wallet specificationExample(FinanceService finance, CategoryService categories) {
        Wallet wallet = new Wallet("alice");
        finance.addExpense(wallet, "Еда", money("300"), "");
        finance.addExpense(wallet, "Еда", money("500"), "");
        finance.addExpense(wallet, "Развлечения", money("3000"), "");
        finance.addExpense(wallet, "Коммунальные услуги", money("3000"), "");
        finance.addExpense(wallet, "Такси", money("1500"), "");
        finance.addIncome(wallet, "Зарплата", money("20000"), "");
        finance.addIncome(wallet, "Зарплата", money("40000"), "");
        finance.addIncome(wallet, "Бонус", money("3000"), "");
        categories.setBudget(wallet, "Еда", money("4000"));
        categories.setBudget(wallet, "Развлечения", money("3000"));
        categories.setBudget(wallet, "Коммунальные услуги", money("2500"));
        return wallet;
    }
}
