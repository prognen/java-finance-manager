package ru.finance.cli;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.finance.ApplicationFactory;
import ru.finance.infra.security.Pbkdf2PasswordHasher;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class CommandLoopIntegrationTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    @TempDir private Path dataDirectory;

    @Test
    void fullSpecificationScenarioPrintsExpectedStatistics() {
        String output =
                run(
                        "register alice secret123",
                        "expense Еда 300",
                        "expense Еда 500",
                        "expense Развлечения 3000",
                        "expense Коммунальные услуги 3000",
                        "expense Такси 1500",
                        "income Зарплата 20000",
                        "income Зарплата 40000",
                        "income Бонус 3000",
                        "budget set Еда 4000",
                        "budget set Развлечения 3000",
                        "budget set Коммунальные услуги 2500",
                        "stats",
                        "exit");

        assertThat(output)
                .contains("Общий доход: 63,000.00")
                .contains("  Зарплата: 60,000.00")
                .contains("Общие расходы: 8,300.00")
                .containsPattern(
                        "\\| Коммунальные услуги \\| 2,500.00 \\| +3,000.00 \\| +-500.00 \\|")
                .containsPattern("\\| Еда +\\| 4,000.00 \\| +800.00 \\| +3,200.00 \\|")
                .containsPattern("\\| Развлечения +\\| 3,000.00 \\| +3,000.00 \\| +0.00 \\|")
                .contains("Превышен бюджет по категории «Коммунальные услуги»")
                .contains("Кошелёк пользователя «alice» сохранён");
    }

    @Test
    void walletIsSavedOnExitAndLoadedOnNextLogin() {
        run("register alice secret123", "income Зарплата 1000", "budget set Еда 500", "exit");
        assertThat(dataDirectory.resolve("wallets").resolve("alice.json")).exists();

        String output = run("login alice secret123", "balance", "budget list", "exit");

        assertThat(output)
                .contains("Добро пожаловать, alice! Баланс: 1,000.00")
                .contains("Баланс: 1,000.00 (доходы: 1,000.00, расходы: 0.00)")
                .contains("| Еда ");
    }

    @Test
    void endOfInputSavesWalletLikeExit() {
        run("register alice secret123", "income Зарплата 700");

        String output = run("login alice secret123", "exit");

        assertThat(output).contains("Баланс: 700.00");
    }

    @Test
    void invalidInputNeverStopsTheLoop() {
        String output =
                run(
                        "balance",
                        "login alice",
                        "register alice secret123",
                        "expens Еда 100",
                        "expense Еда abc",
                        "expense Еда -100",
                        "expense",
                        "budget set Еда",
                        "stats Кино",
                        "stats --from 2026-13-01",
                        "history --unknown",
                        "category rename Нет Да",
                        "exit");

        assertThat(output)
                .contains("доступна после входа")
                .contains("Не указан параметр: пароль")
                .contains("Возможно, вы имели в виду: expense?")
                .contains("Некорректная сумма «abc»")
                .contains("Сумма не может быть отрицательной")
                .contains("Не указаны категория и сумма")
                .contains("Ни одна из указанных категорий не найдена: Кино")
                .contains("Некорректная дата")
                .contains("Неизвестный параметр --unknown")
                .contains("Категория «Нет» не найдена")
                .contains("До свидания!");
    }

    @Test
    void transferBetweenUsersUpdatesBothWallets() {
        run("register bob secret456", "exit");
        String alice =
                run(
                        "register alice secret123",
                        "income Зарплата 5000",
                        "transfer bob 1500 возврат долга",
                        "exit");
        String bob = run("login bob secret456", "history", "exit");

        assertThat(alice)
                .contains("Перевод 1,500.00 пользователю «bob» выполнен. Баланс: 3,500.00");
        assertThat(bob)
                .contains("Баланс: 1,500.00")
                .contains("Переводы входящие")
                .contains("Перевод от пользователя alice: возврат долга");
    }

    @Test
    void statsCanBeWrittenToFileAndDataExportedAndImported() throws Exception {
        Path report = dataDirectory.resolve("report.txt");
        Path csv = dataDirectory.resolve("ops.csv");
        run(
                "register alice secret123",
                "expense Еда 300",
                "income Зарплата 1000",
                "stats Еда --out " + report,
                "export csv " + csv,
                "exit");

        String output = run("register bob secret456", "import csv " + csv, "balance", "exit");

        assertThat(Files.readString(report, StandardCharsets.UTF_8))
                .contains("Категории: Еда")
                .contains("Общие расходы: 300.00");
        assertThat(output).contains("добавлено операций 2").contains("Баланс: 700.00");
    }

    @Test
    void helpListsCommandsAndShowsDetails() {
        String output = run("help", "help budget", "stats --help", "exit");

        assertThat(output)
                .contains("Доступные команды:")
                .contains("register <логин> <пароль>")
                .contains("budget set Еда 4000")
                .contains("Команда: stats");
    }

    @Test
    void categoryAndBudgetEditing() {
        String output =
                run(
                        "register alice secret123",
                        "category add expense Кино",
                        "category add income Кино",
                        "budget edit Кино 100",
                        "budget set Кино 100",
                        "budget edit Кино 200",
                        "category rename Кино Театр",
                        "budget remove Театр",
                        "category remove Театр",
                        "category list",
                        "exit");

        assertThat(output)
                .contains("Категория «Кино» (расходы) создана")
                .contains("уже существует")
                .contains("бюджет ещё не установлен")
                .contains("Бюджет для «Кино» изменён: 100.00 -> 200.00")
                .contains("переименована в «Театр»")
                .contains("Бюджет для «Театр» снят")
                .contains("Категория «Театр» удалена")
                .contains("Категорий пока нет");
    }

    @Test
    void historyDeleteAlertsSaveAndLogout() {
        String first =
                run(
                        "register alice secret123",
                        "income Зарплата 1000 --date 2026-10-10",
                        "expense Еда 900 --date 2026-11-01",
                        "budget set Еда 1000",
                        "alerts",
                        "save",
                        "exit");
        Matcher id = Pattern.compile("Еда 900\\.00 \\[id ([0-9a-f]{8})]").matcher(first);
        assertThat(id.find()).isTrue();

        String second =
                run(
                        "login alice secret123",
                        "history --month 2026-10",
                        "history Еда --type expense --last 1",
                        "history --last 0",
                        "delete " + id.group(1),
                        "alerts",
                        "logout",
                        "balance",
                        "exit");

        assertThat(first)
                .contains("Использовано 90% бюджета по категории «Еда»")
                .contains("Кошелёк сохранён");
        assertThat(second)
                .contains("2026-10-10 12:00")
                .contains("Показано операций: 1")
                .contains("Параметр --last должен быть больше нуля")
                .contains("Операция удалена: расход Еда 900.00. Баланс: 1,000.00")
                .contains("Активных оповещений нет")
                .contains("Пользователь «alice» вышел из системы")
                .contains("Команда «balance» доступна после входа");
    }

    private String run(String... lines) {
        TestConsole console = new TestConsole(lines);
        ApplicationFactory.create(dataDirectory, console, CLOCK, new Pbkdf2PasswordHasher(1_000))
                .loop()
                .run();
        return console.text();
    }
}
