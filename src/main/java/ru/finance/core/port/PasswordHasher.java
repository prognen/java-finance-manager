package ru.finance.core.port;

public interface PasswordHasher {

    String hash(String password);

    boolean matches(String password, String storedHash);
}
