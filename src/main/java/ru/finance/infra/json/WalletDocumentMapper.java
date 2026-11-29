package ru.finance.infra.json;

import ru.finance.core.domain.Category;
import ru.finance.core.domain.Transaction;
import ru.finance.core.domain.Wallet;
import ru.finance.core.domain.WalletSnapshot;
import ru.finance.infra.json.WalletDocument.CategoryDocument;
import ru.finance.infra.json.WalletDocument.TransactionDocument;

import java.util.List;

public final class WalletDocumentMapper {

    private WalletDocumentMapper() {}

    public static WalletDocument toDocument(Wallet wallet) {
        List<CategoryDocument> categories =
                wallet.categories().stream()
                        .map(category ->
                                new CategoryDocument(
                                        category.name(),
                                        category.type(),
                                        category.budget().orElse(null)))
                        .toList();
        List<TransactionDocument> transactions =
                wallet.transactions().stream().map(WalletDocumentMapper::toDocument).toList();
        return new WalletDocument(
                WalletDocument.CURRENT_VERSION,
                wallet.owner(),
                wallet.balance(),
                categories,
                transactions);
    }

    public static Wallet toWallet(WalletDocument document) {
        WalletSnapshot snapshot = toSnapshot(document);
        return Wallet.restore(document.owner(), snapshot.categories(), snapshot.transactions());
    }

    public static WalletSnapshot toSnapshot(WalletDocument document) {
        List<Category> categories =
                document.categories().stream()
                        .map(category ->
                                new Category(category.name(), category.type(), category.budget()))
                        .toList();
        List<Transaction> transactions =
                document.transactions().stream().map(WalletDocumentMapper::toTransaction).toList();
        return new WalletSnapshot(categories, transactions);
    }

    private static TransactionDocument toDocument(Transaction transaction) {
        return new TransactionDocument(
                transaction.id(),
                transaction.type(),
                transaction.category(),
                transaction.amount(),
                transaction.timestamp(),
                transaction.description());
    }

    private static Transaction toTransaction(TransactionDocument document) {
        return new Transaction(
                document.id(),
                document.type(),
                document.category(),
                document.amount(),
                document.timestamp(),
                document.description());
    }
}
