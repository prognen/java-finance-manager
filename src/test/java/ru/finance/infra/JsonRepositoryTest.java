package ru.finance.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.User;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.StorageException;
import ru.finance.infra.json.JsonFileUserRepository;
import ru.finance.infra.json.JsonFileWalletRepository;
import ru.finance.infra.json.JsonMappers;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

class JsonRepositoryTest {

    private final ObjectMapper mapper = JsonMappers.create();

    @TempDir private Path directory;

    @Test
    void walletRoundTripKeepsCategoriesBudgetsAndTransactions() {
        JsonFileWalletRepository repository = new JsonFileWalletRepository(directory, mapper);
        Wallet wallet = new Wallet("alice");
        wallet.addCategory("Еда", TransactionType.EXPENSE);
        wallet.setBudget("Еда", new BigDecimal("4000"));
        Transaction transaction =
                Transaction.create(
                        TransactionType.EXPENSE,
                        "Еда",
                        new BigDecimal("300.50"),
                        LocalDateTime.of(2026, 11, 1, 12, 30),
                        "обед, \"кафе\"");
        wallet.addTransaction(transaction);

        repository.save(wallet);
        Wallet loaded = repository.load("alice").orElseThrow();

        assertThat(loaded.transactions()).containsExactly(transaction);
        assertThat(loaded.requireCategory("Еда").budget())
                .get()
                .isEqualTo(new BigDecimal("4000.00"));
        assertThat(repository.fileFor("alice")).exists();
    }

    @Test
    void missingWalletFileReturnsEmpty() {
        JsonFileWalletRepository repository = new JsonFileWalletRepository(directory, mapper);

        assertThat(repository.load("ghost")).isEmpty();
    }

    @Test
    void corruptedWalletFileIsReportedWithoutCrash() throws IOException {
        JsonFileWalletRepository repository = new JsonFileWalletRepository(directory, mapper);
        Files.writeString(repository.fileFor("alice"), "{ not json");

        assertThatThrownBy(() -> repository.load("alice"))
                .isInstanceOf(StorageException.class)
                .hasMessageContaining("повреждён");
    }

    @Test
    void walletWithInvalidAmountIsRejected() throws IOException {
        JsonFileWalletRepository repository = new JsonFileWalletRepository(directory, mapper);
        Files.writeString(
                repository.fileFor("alice"),
                """
                {"version":1,"owner":"alice","categories":[{"name":"Еда","type":"EXPENSE"}],
                 "transactions":[{"id":"8f3e63de-1242-4821-bf6e-4e242aa716f2","type":"EXPENSE",
                 "category":"Еда","amount":-5,"timestamp":"2026-11-01T10:00:00"}]}
                """);

        assertThatThrownBy(() -> repository.load("alice")).isInstanceOf(StorageException.class);
    }

    @Test
    void usersArePersistedBetweenInstances() {
        Path file = directory.resolve("users.json");
        new JsonFileUserRepository(file, mapper).save(new User("alice", "hash"));

        JsonFileUserRepository reloaded = new JsonFileUserRepository(file, mapper);

        assertThat(reloaded.exists("ALICE")).isTrue();
        assertThat(reloaded.findByLogin("alice"))
                .get()
                .extracting(User::passwordHash)
                .isEqualTo("hash");
    }
}
