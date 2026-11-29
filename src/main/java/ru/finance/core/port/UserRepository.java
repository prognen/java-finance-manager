package ru.finance.core.port;

import ru.finance.core.domain.User;

import java.util.Optional;

public interface UserRepository {

    Optional<User> findByLogin(String login);

    boolean exists(String login);

    void save(User user);
}
