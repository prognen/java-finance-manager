package ru.finance.infra.json;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import ru.finance.core.domain.User;
import ru.finance.core.exception.StorageException;
import ru.finance.core.port.UserRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class JsonFileUserRepository implements UserRepository {

    private static final TypeReference<List<UserDocument>> USERS_TYPE = new TypeReference<>() {};

    private final Path file;
    private final ObjectMapper mapper;
    private final Map<String, User> users = new LinkedHashMap<>();

    public JsonFileUserRepository(Path file, ObjectMapper mapper) {
        this.file = file;
        this.mapper = mapper;
        load();
    }

    @Override
    public synchronized Optional<User> findByLogin(String login) {
        return Optional.ofNullable(users.get(User.validateLogin(login)));
    }

    @Override
    public synchronized boolean exists(String login) {
        return users.containsKey(User.validateLogin(login));
    }

    @Override
    public synchronized void save(User user) {
        users.put(user.login(), user);
        List<UserDocument> documents =
                users.values().stream()
                        .map(stored -> new UserDocument(stored.login(), stored.passwordHash()))
                        .toList();
        try {
            AtomicFiles.write(file, mapper.writeValueAsString(documents));
        } catch (IOException e) {
            throw new StorageException("Не удалось сохранить пользователей: " + e.getMessage(), e);
        }
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            List<UserDocument> documents = mapper.readValue(file.toFile(), USERS_TYPE);
            for (UserDocument document : documents) {
                User user = new User(document.login(), document.passwordHash());
                users.put(user.login(), user);
            }
        } catch (IOException | RuntimeException e) {
            throw new StorageException(
                    "Файл пользователей " + file + " повреждён: " + e.getMessage(), e);
        }
    }

    public record UserDocument(String login, String passwordHash) {}
}
