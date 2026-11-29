package ru.finance.infra.memory;

import ru.finance.core.domain.User;
import ru.finance.core.domain.Wallet;
import ru.finance.core.port.WalletRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryWalletRepository implements WalletRepository {

    private final Map<String, Wallet> wallets = new ConcurrentHashMap<>();

    @Override
    public Optional<Wallet> load(String owner) {
        return Optional.ofNullable(wallets.get(User.validateLogin(owner)))
                .map(InMemoryWalletRepository::copy);
    }

    @Override
    public void save(Wallet wallet) {
        wallets.put(wallet.owner(), copy(wallet));
    }

    private static Wallet copy(Wallet wallet) {
        return Wallet.restore(wallet.owner(), wallet.categories(), wallet.transactions());
    }
}
