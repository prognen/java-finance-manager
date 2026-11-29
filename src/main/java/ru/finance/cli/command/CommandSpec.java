package ru.finance.cli.command;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class CommandSpec {

    private final String name;
    private final List<String> aliases;
    private final CommandGroup group;
    private final String usage;
    private final String description;
    private final List<String> details;
    private final List<String> examples;
    private final boolean requiresLogin;
    private final Set<String> valueOptions;
    private final Set<String> flags;

    private CommandSpec(Builder builder) {
        this.name = builder.name;
        this.aliases = List.copyOf(builder.aliases);
        this.group = Objects.requireNonNull(builder.group, "group");
        this.usage = Objects.requireNonNull(builder.usage, "usage");
        this.description = Objects.requireNonNull(builder.description, "description");
        this.details = List.copyOf(builder.details);
        this.examples = List.copyOf(builder.examples);
        this.requiresLogin = builder.requiresLogin;
        this.valueOptions = Set.copyOf(builder.valueOptions);
        this.flags = Set.copyOf(builder.flags);
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    public String name() {
        return name;
    }

    public List<String> aliases() {
        return aliases;
    }

    public CommandGroup group() {
        return group;
    }

    public String usage() {
        return usage;
    }

    public String description() {
        return description;
    }

    public List<String> details() {
        return details;
    }

    public List<String> examples() {
        return examples;
    }

    public boolean requiresLogin() {
        return requiresLogin;
    }

    public Set<String> valueOptions() {
        return valueOptions;
    }

    public Set<String> flags() {
        return flags;
    }

    public static final class Builder {

        private final String name;
        private final List<String> aliases = new ArrayList<>();
        private final List<String> details = new ArrayList<>();
        private final List<String> examples = new ArrayList<>();
        private final Set<String> valueOptions = new LinkedHashSet<>();
        private final Set<String> flags = new LinkedHashSet<>();
        private CommandGroup group = CommandGroup.GENERAL;
        private String usage;
        private String description;
        private boolean requiresLogin = true;

        private Builder(String name) {
            this.name = Objects.requireNonNull(name, "name");
        }

        public Builder aliases(String... values) {
            aliases.addAll(List.of(values));
            return this;
        }

        public Builder group(CommandGroup value) {
            this.group = value;
            return this;
        }

        public Builder usage(String value) {
            this.usage = value;
            return this;
        }

        public Builder description(String value) {
            this.description = value;
            return this;
        }

        public Builder detail(String value) {
            details.add(value);
            return this;
        }

        public Builder example(String value) {
            examples.add(value);
            return this;
        }

        public Builder options(String... values) {
            valueOptions.addAll(List.of(values));
            return this;
        }

        public Builder flags(String... values) {
            flags.addAll(List.of(values));
            return this;
        }

        public Builder anonymous() {
            this.requiresLogin = false;
            return this;
        }

        public CommandSpec build() {
            return new CommandSpec(this);
        }
    }
}
