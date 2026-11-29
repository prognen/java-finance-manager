package ru.finance.infra.json;

import com.fasterxml.jackson.databind.ObjectMapper;

import ru.finance.core.domain.User;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.StorageException;
import ru.finance.core.port.WalletRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public final class JsonFileWalletRepository implements WalletRepository {

    private final Path directory;
    private final ObjectMapper mapper;

    public JsonFileWalletRepository(Path directory, ObjectMapper mapper) {
        this.directory = directory;
        this.mapper = mapper;
    }

    @Override
    public Optional<Wallet> load(String owner) {
        Path file = fileFor(owner);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        Wallet wallet;
        try {
            WalletDocument document = mapper.readValue(file.toFile(), WalletDocument.class);
            wallet = WalletDocumentMapper.toWallet(document);
        } catch (IOException | RuntimeException e) {
            throw corrupted(file, e);
        }
        if (!wallet.owner().equals(User.validateLogin(owner))) {
            throw new StorageException(
                    "Файл " + file + " принадлежит другому пользователю: " + wallet.owner(), null);
        }
        return Optional.of(wallet);
    }

    @Override
    public void save(Wallet wallet) {
        try {
            String json = mapper.writeValueAsString(WalletDocumentMapper.toDocument(wallet));
            AtomicFiles.write(fileFor(wallet.owner()), json);
        } catch (IOException e) {
            throw new StorageException("Не удалось сохранить кошелёк: " + e.getMessage(), e);
        }
    }

    public Path fileFor(String owner) {
        return directory.resolve(User.validateLogin(owner) + ".json");
    }

    private static StorageException corrupted(Path file, Exception cause) {
        return new StorageException(
                "Файл кошелька "
                        + file
                        + " повреждён и не может быть загружен: "
                        + cause.getMessage(),
                cause);
    }
}
