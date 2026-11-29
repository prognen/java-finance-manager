package ru.finance.cli.command;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class CommandRegistry {

    private static final int MAX_SUGGESTION_DISTANCE = 2;

    private final List<Command> commands = new ArrayList<>();
    private final Map<String, Command> lookup = new LinkedHashMap<>();

    public CommandRegistry register(Command command) {
        CommandSpec spec = command.spec();
        List<String> names = new ArrayList<>(spec.aliases());
        names.add(0, spec.name());
        for (String name : names) {
            String key = name.toLowerCase(Locale.ROOT);
            if (lookup.containsKey(key)) {
                throw new IllegalStateException("Команда уже зарегистрирована: " + name);
            }
            lookup.put(key, command);
        }
        commands.add(command);
        return this;
    }

    public Optional<Command> find(String name) {
        return Optional.ofNullable(lookup.get(name.toLowerCase(Locale.ROOT)));
    }

    public List<Command> all() {
        return List.copyOf(commands);
    }

    public Optional<String> suggest(String name) {
        String input = name.toLowerCase(Locale.ROOT);
        return lookup.keySet().stream()
                .map(candidate -> Map.entry(candidate, distance(input, candidate)))
                .filter(entry -> entry.getValue() <= MAX_SUGGESTION_DISTANCE)
                .min(Comparator.comparingInt(Map.Entry::getValue))
                .map(entry -> lookup.get(entry.getKey()).spec().name());
    }

    static int distance(String left, String right) {
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int j = 0; j <= right.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= left.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= right.length(); j++) {
                int cost = left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1;
                current[j] =
                        Math.min(
                                Math.min(current[j - 1] + 1, previous[j] + 1),
                                previous[j - 1] + cost);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }
}
