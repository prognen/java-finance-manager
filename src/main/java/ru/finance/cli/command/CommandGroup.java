package ru.finance.cli.command;

public enum CommandGroup {
    ACCOUNT("Учётная запись"),
    OPERATIONS("Доходы и расходы"),
    PLANNING("Категории и бюджеты"),
    REPORTS("Статистика и оповещения"),
    DATA("Переводы и данные"),
    GENERAL("Общие");

    private final String title;

    CommandGroup(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
