package ru.finance.cli;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import ru.finance.core.service.Alert;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

class StreamConsoleTest {

    @Test
    void readsLinesUntilEndOfInputAndFormatsMessages() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        StreamConsole console =
                new StreamConsole(new BufferedReader(new StringReader("help\n")), out);

        assertThat(console.readLine("> ")).contains("help");
        assertThat(console.readLine("> ")).isEmpty();
        console.success("готово");
        console.warning("осторожно");
        console.error("сбой");
        console.alert(Alert.critical("перерасход"));
        console.alert(Alert.warning("80%"));
        console.alert(Alert.info("подсказка"));

        assertThat(buffer.toString(StandardCharsets.UTF_8))
                .contains("[OK] готово")
                .contains("[!] осторожно")
                .contains("[Ошибка] сбой")
                .contains("[!!!] ТРЕВОГА: перерасход")
                .contains("[!] Внимание: 80%")
                .contains("[i] подсказка");
    }
}
