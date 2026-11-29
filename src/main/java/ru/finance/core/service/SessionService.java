package ru.finance.core.service;

import ru.finance.core.domain.User;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.AuthenticationException;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.port.WalletRepository;

import java.util.Optional;

public final class SessionService {

    private final AuthService auth;
    private final WalletRepository wallets;
    private Session current;

    public SessionService(AuthService auth, WalletRepository wallets) {
        this.auth = auth;
        this.wallets = wallets;
    }

    public synchronized User register(String login, String password) {
        requireNoSession();
        return auth.register(login, password);
    }

    public synchronized Session login(String login, String password) {
        requireNoSession();
        User user = auth.authenticate(login, password);
        Wallet wallet = wallets.load(user.login()).orElseGet(() -> new Wallet(user.login()));
        current = new Session(user, wallet);
        return current;
    }

    public synchronized Optional<Session> logout() {
        Optional<Session> session = Optional.ofNullable(current);
        session.ifPresent(active -> wallets.save(active.wallet()));
        current = null;
        return session;
    }

    public synchronized void save() {
        if (current != null) {
            wallets.save(current.wallet());
        }
    }

    public synchronized Optional<Session> current() {
        return Optional.ofNullable(current);
    }

    public synchronized Session requireCurrent() {
        if (current == null) {
            throw new AuthenticationException(
                    "Команда доступна только после входа: login <логин> <пароль>");
        }
        return current;
    }

    public synchronized boolean isActive() {
        return current != null;
    }

    private void requireNoSession() {
        if (current != null) {
            throw new ValidationException(
                    "Вы уже вошли как «" + current.login() + "». Сначала выполните logout");
        }
    }
}
