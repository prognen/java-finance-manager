package ru.finance.cli;

import ru.finance.core.exception.ValidationException;

import java.util.ArrayList;
import java.util.List;

public final class Tokenizer {

    private Tokenizer() {}

    public static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char quote = 0;
        boolean inToken = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                if (c == quote) {
                    quote = 0;
                } else {
                    current.append(c);
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
                inToken = true;
            } else if (Character.isWhitespace(c)) {
                if (inToken) {
                    tokens.add(current.toString());
                    current.setLength(0);
                    inToken = false;
                }
            } else {
                current.append(c);
                inToken = true;
            }
        }
        if (quote != 0) {
            throw new ValidationException("Незакрытая кавычка " + quote + " в команде");
        }
        if (inToken) {
            tokens.add(current.toString());
        }
        return tokens;
    }
}
