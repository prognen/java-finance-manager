package ru.finance.core.port;

import ru.finance.core.domain.Wallet;

import java.util.Optional;

public interface WalletRepository {

    Optional<Wallet> load(String owner);

    void save(Wallet wallet);
}
