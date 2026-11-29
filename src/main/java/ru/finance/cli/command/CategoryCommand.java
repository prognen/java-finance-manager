package ru.finance.cli.command;

import ru.finance.cli.InputParser;
import ru.finance.cli.ParsedArgs;
import ru.finance.core.domain.Category;
import ru.finance.core.domain.TransactionType;
import ru.finance.core.domain.Wallet;
import ru.finance.core.exception.ValidationException;
import ru.finance.core.service.CategoryService;

import java.util.Locale;

public final class CategoryCommand implements Command {

    private static final CommandSpec SPEC =
            CommandSpec.builder("category")
                    .aliases("categories", "cat")
                    .group(CommandGroup.PLANNING)
                    .usage("category <list|add|rename|remove> ...")
                    .description("Управление категориями доходов и расходов")
                    .detail("category list - список категорий с бюджетами и суммами")
                    .detail("category add <income|expense> <название> - создать категорию")
                    .detail(
                            "category rename <старое> <новое> - переименовать (операции и бюджет"
                                    + " сохраняются)")
                    .detail("category remove <название> - удалить категорию без операций")
                    .detail("Названия из нескольких слов в rename пишите в кавычках")
                    .example("category add expense Кино")
                    .example("category add income Подработка")
                    .example("category rename \"Коммунальные услуги\" ЖКХ")
                    .example("category remove Кино")
                    .build();

    @Override
    public CommandSpec spec() {
        return SPEC;
    }

    @Override
    public void execute(CommandContext context, ParsedArgs args) {
        String action = args.get(0).orElse("list").toLowerCase(Locale.ROOT);
        Wallet wallet = context.wallet();
        CategoryService service = context.services().categories();
        switch (action) {
            case "list", "ls" -> list(context, wallet);
            case "add", "create" -> {
                TransactionType type =
                        InputParser.parseType(args.require(1, "тип: income или expense"));
                Category category = service.addCategory(wallet, requireName(args, 2), type);
                context.console()
                        .success(
                                "Категория «"
                                        + category.name()
                                        + "» ("
                                        + category.type().plural()
                                        + ") создана");
            }
            case "rename" -> {
                args.requireMaxPositional(3, "category rename <старое> <новое>");
                String current = args.require(1, "текущее название");
                Category renamed =
                        service.renameCategory(wallet, current, args.require(2, "новое название"));
                context.console()
                        .success(
                                "Категория «"
                                        + current
                                        + "» переименована в «"
                                        + renamed.name()
                                        + "»");
            }
            case "remove", "delete", "rm" -> {
                Category removed = service.removeCategory(wallet, requireName(args, 1));
                context.console().success("Категория «" + removed.name() + "» удалена");
            }
            default ->
                    throw new ValidationException(
                            "Неизвестное действие «"
                                    + action
                                    + "». Используйте: list, add, rename, remove");
        }
    }

    private static void list(CommandContext context, Wallet wallet) {
        if (wallet.categories().isEmpty()) {
            context.console()
                    .info(
                            "Категорий пока нет. Создайте: category add expense Еда или добавьте"
                                    + " операцию");
            return;
        }
        context.console().print(context.renderer().categories(wallet));
    }

    private static String requireName(ParsedArgs args, int index) {
        args.require(index, "название категории");
        return args.joinFrom(index);
    }
}
