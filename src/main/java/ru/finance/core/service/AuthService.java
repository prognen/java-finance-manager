package ru.finance.core.service;

import ru.finance.core.domain.User;
import ru.finance.core.exception.AuthenticationException;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.port.PasswordHasher;
import ru.finance.core.port.UserRepository;

public final class AuthService {

    public static final int MIN_PASSWORD_LENGTH = 4;
    public static final int MAX_PASSWORD_LENGTH = 64;

    private final UserRepository users;
    private final PasswordHasher hasher;

    public AuthService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    public User register(String login, String password) {
        String validLogin = User.validateLogin(login);
        validatePassword(password);
        if (users.exists(validLogin)) {
            throw new ValidationException("Пользователь «" + validLogin + "» уже существует");
        }
        User user = new User(validLogin, hasher.hash(password));
        users.save(user);
        return user;
    }

    public User authenticate(String login, String password) {
        if (login == null || login.isBlank() || password == null || password.isEmpty()) {
            throw new ValidationException("Укажите логин и пароль");
        }
        String validLogin = User.validateLogin(login);
        return users.findByLogin(validLogin)
                .filter(user -> hasher.matches(password, user.passwordHash()))
                .orElseThrow(() -> new AuthenticationException("Неверный логин или пароль"));
    }

    public boolean exists(String login) {
        return users.exists(User.validateLogin(login));
    }

    private static void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Пароль не может быть пустым");
        }
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Длина пароля должна быть от "
                            + MIN_PASSWORD_LENGTH
                            + " до "
                            + MAX_PASSWORD_LENGTH
                            + " символов");
        }
        if (password.chars().anyMatch(Character::isWhitespace)) {
            throw new ValidationException("Пароль не должен содержать пробелов");
        }
    }
}
