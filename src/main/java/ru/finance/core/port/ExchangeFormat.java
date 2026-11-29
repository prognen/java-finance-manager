package ru.finance.core.port;

import ru.finance.core.domain.Wallet;
import ru.finance.core.domain.WalletSnapshot;

import java.nio.file.Path;

public interface ExchangeFormat {

    String id();

    void write(Wallet wallet, Path file);

    WalletSnapshot read(Path file);
}
