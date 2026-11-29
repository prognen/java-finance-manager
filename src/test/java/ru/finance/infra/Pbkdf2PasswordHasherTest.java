package ru.finance.infra;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import ru.finance.infra.security.Pbkdf2PasswordHasher;

class Pbkdf2PasswordHasherTest {

    private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher(1_000);

    @Test
    void matchesOriginalPasswordOnly() {
        String hash = hasher.hash("secret123");

        assertThat(hasher.matches("secret123", hash)).isTrue();
        assertThat(hasher.matches("secret124", hash)).isFalse();
        assertThat(hash).doesNotContain("secret123");
    }

    @Test
    void usesRandomSalt() {
        assertThat(hasher.hash("secret123")).isNotEqualTo(hasher.hash("secret123"));
    }

    @Test
    void malformedHashNeverMatches() {
        assertThat(hasher.matches("secret", "garbage")).isFalse();
        assertThat(hasher.matches("secret", "pbkdf2$x$y$z")).isFalse();
        assertThat(hasher.matches("secret", null)).isFalse();
    }
}
