package ru.finance.infra.memory;

import ru.finance.core.domain.User;
import ru.finance.core.port.UserRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryUserRepository implements UserRepository {

    private final Map<String, User> users = new ConcurrentHashMap<>();

    @Override
    public Optional<User> findByLogin(String login) {
        return Optional.ofNullable(users.get(User.validateLogin(login)));
    }

    @Override
    public boolean exists(String login) {
        return users.containsKey(User.validateLogin(login));
    }

    @Override
    public void save(User user) {
        users.put(user.login(), user);
    }
}
