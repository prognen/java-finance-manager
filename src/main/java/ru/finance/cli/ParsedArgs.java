package ru.finance.cli;

import ru.finance.core.exception.ValidationException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class ParsedArgs {

    private final List<String> positional;
    private final Map<String, String> options;

    private ParsedArgs(List<String> positional, Map<String, String> options) {
        this.positional = List.copyOf(positional);
        this.options = Map.copyOf(options);
    }

    public static ParsedArgs of(String... positional) {
        return new ParsedArgs(List.of(positional), Map.of());
    }

    public static ParsedArgs parse(
            List<String> tokens, Set<String> valueOptions, Set<String> flags) {
        List<String> positional = new ArrayList<>();
        Map<String, String> options = new LinkedHashMap<>();
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (!token.startsWith("--") || token.length() == 2) {
                positional.add(token);
                continue;
            }
            String body = token.substring(2).toLowerCase(Locale.ROOT);
            int equals = body.indexOf('=');
            String name = equals >= 0 ? body.substring(0, equals) : body;
            if (options.containsKey(name)) {
                throw new ValidationException("Параметр --" + name + " указан несколько раз");
            }
            if (flags.contains(name)) {
                options.put(name, "true");
            } else if (valueOptions.contains(name)) {
                String value;
                if (equals >= 0) {
                    value = token.substring(equals + 3);
                } else if (i + 1 < tokens.size() && !tokens.get(i + 1).startsWith("--")) {
                    value = tokens.get(++i);
                } else {
                    value = "";
                }
                if (value.isBlank()) {
                    throw new ValidationException(
                            "Для параметра --" + name + " не указано значение");
                }
                options.put(name, value);
            } else {
                throw new ValidationException("Неизвестный параметр --" + name);
            }
        }
        return new ParsedArgs(positional, options);
    }

    public int size() {
        return positional.size();
    }

    public boolean isEmpty() {
        return positional.isEmpty();
    }

    public List<String> positional() {
        return positional;
    }

    public String require(int index, String description) {
        if (index >= positional.size() || positional.get(index).isBlank()) {
            throw new ValidationException("Не указан параметр: " + description);
        }
        return positional.get(index);
    }

    public Optional<String> get(int index) {
        return index < positional.size() ? Optional.of(positional.get(index)) : Optional.empty();
    }

    public List<String> from(int index) {
        return index >= positional.size()
                ? List.of()
                : positional.subList(index, positional.size());
    }

    public String joinFrom(int index) {
        return String.join(" ", from(index));
    }

    public Optional<String> option(String name) {
        return Optional.ofNullable(options.get(name));
    }

    public boolean flag(String name) {
        return options.containsKey(name);
    }

    public void requireMaxPositional(int max, String usage) {
        if (positional.size() > max) {
            throw new ValidationException("Слишком много аргументов. Использование: " + usage);
        }
    }
}
