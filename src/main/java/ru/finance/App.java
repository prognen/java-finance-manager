package ru.finance;

import ru.finance.ApplicationFactory.Application;
import ru.finance.cli.StreamConsole;
import ru.finance.core.exception.FinanceException;
import ru.finance.infra.security.Pbkdf2PasswordHasher;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;

public final class App {

    private static final String DATA_DIR_OPTION = "--data-dir";
    private static final Path DEFAULT_DATA_DIR = Path.of("data");

    private App() {}

    public static void main(String[] args) throws java.io.IOException {
        if (args.length == 1 && "--serve".equals(args[0])) {
            FinanceServer.start(8080);
            return;
        }
        Path dataDirectory = dataDirectory(args);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, inputCharset()));
        StreamConsole console = new StreamConsole(in, System.out);
        Application application;
        try {
            application =
                    ApplicationFactory.create(
                            dataDirectory,
                            console,
                            Clock.systemDefaultZone(),
                            new Pbkdf2PasswordHasher());
        } catch (FinanceException e) {
            console.error(e.getMessage());
            System.exit(1);
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> saveQuietly(application)));
        application.loop().run();
    }

    private static void saveQuietly(Application application) {
        try {
            application.sessions().save();
        } catch (FinanceException e) {
            System.err.println("Не удалось сохранить данные при завершении: " + e.getMessage());
        }
    }

    private static Path dataDirectory(String[] args) {
        for (int i = 0; i < args.length - 1; i++) {
            if (DATA_DIR_OPTION.equals(args[i])) {
                return Path.of(args[i + 1]);
            }
        }
        return DEFAULT_DATA_DIR;
    }

    private static Charset inputCharset() {
        String encoding = System.getProperty("stdin.encoding");
        if (encoding != null && Charset.isSupported(encoding)) {
            return Charset.forName(encoding);
        }
        if (System.console() != null) {
            return System.console().charset();
        }
        return StandardCharsets.UTF_8;
    }
}
