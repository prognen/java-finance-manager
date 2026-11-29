package ru.finance.core.service;

import ru.finance.core.domain.User;
import ru.finance.core.domain.Wallet;

import java.util.Objects;

public record Session(User user, Wallet wallet) {

    public Session {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(wallet, "wallet");
    }

    public String login() {
        return user.login();
    }
}
