package ru.finance.core.service;

import ru.finance.core.domain.Category;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.Wallet;
import ru.finance.core.domain.WalletSnapshot;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.port.ExchangeFormat;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ImportExportService {

    private final Map<String, ExchangeFormat> formats = new LinkedHashMap<>();

    public ImportExportService(List<ExchangeFormat> supported) {
        supported.forEach(format -> formats.put(format.id(), format));
    }

    public Set<String> supportedFormats() {
        return formats.keySet();
    }

    public void export(Wallet wallet, String formatId, Path file) {
        format(formatId).write(wallet, file);
    }

    public ImportResult importInto(Wallet wallet, String formatId, Path file) {
        WalletSnapshot snapshot = format(formatId).read(file);
        Wallet trial = Wallet.restore(wallet.owner(), wallet.categories(), wallet.transactions());
        apply(trial, snapshot);
        return apply(wallet, snapshot);
    }

    private ImportResult apply(Wallet wallet, WalletSnapshot snapshot) {
        int categoriesCreated = 0;
        int budgetsUpdated = 0;
        for (Category category : snapshot.categories()) {
            if (wallet.ensureCategory(category.name(), category.type())) {
                categoriesCreated++;
            }
            if (category.hasBudget()) {
                wallet.setBudget(category.name(), category.budget().orElseThrow());
                budgetsUpdated++;
            }
        }
        int added = 0;
        int skipped = 0;
        for (Transaction transaction : snapshot.transactions()) {
            if (wallet.containsTransaction(transaction.id())) {
                skipped++;
                continue;
            }
            if (wallet.ensureCategory(transaction.category(), transaction.type())) {
                categoriesCreated++;
            }
            wallet.addTransaction(transaction);
            added++;
        }
        return new ImportResult(added, skipped, categoriesCreated, budgetsUpdated);
    }

    private ExchangeFormat format(String formatId) {
        String key = formatId == null ? "" : formatId.trim().toLowerCase(Locale.ROOT);
        ExchangeFormat format = formats.get(key);
        if (format == null) {
            throw new ValidationException(
                    "Неизвестный формат «"
                            + formatId
                            + "». Поддерживаются: "
                            + String.join(", ", formats.keySet()));
        }
        return format;
    }
}
