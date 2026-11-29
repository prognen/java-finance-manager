package ru.finance.infra.exchange;

import com.fasterxml.jackson.databind.ObjectMapper;

import ru.finance.core.domain.Wallet;
import ru.finance.core.domain.WalletSnapshot;
import ru.finance.core.exception.StorageException;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.port.ExchangeFormat;
import ru.finance.infra.json.AtomicFiles;
import ru.finance.infra.json.WalletDocument;
import ru.finance.infra.json.WalletDocumentMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JsonExchangeFormat implements ExchangeFormat {

    private final ObjectMapper mapper;

    public JsonExchangeFormat(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String id() {
        return "json";
    }

    @Override
    public void write(Wallet wallet, Path file) {
        try {
            AtomicFiles.write(
                    file, mapper.writeValueAsString(WalletDocumentMapper.toDocument(wallet)));
        } catch (IOException e) {
            throw new StorageException("Не удалось экспортировать данные: " + e.getMessage(), e);
        }
    }

    @Override
    public WalletSnapshot read(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new ValidationException("Файл не найден: " + file);
        }
        try {
            WalletDocument document = mapper.readValue(file.toFile(), WalletDocument.class);
            return WalletDocumentMapper.toSnapshot(document);
        } catch (IOException | RuntimeException e) {
            throw new ValidationException(
                    "Файл " + file + " не является корректным снимком кошелька: " + e.getMessage());
        }
    }
}
