package ru.finance.cli;

import ru.finance.core.exception.StorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FileOutput {

    private FileOutput() {}

    public static Path write(Path file, String content) {
        try {
            Path absolute = file.toAbsolutePath();
            if (absolute.getParent() != null) {
                Files.createDirectories(absolute.getParent());
            }
            Files.writeString(absolute, content + System.lineSeparator(), StandardCharsets.UTF_8);
            return absolute;
        } catch (IOException e) {
            throw new StorageException(
                    "Не удалось записать файл " + file + ": " + e.getMessage(), e);
        }
    }
}
