package ru.finance;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class FinanceServerTest {
    private static HttpServer server;

    @BeforeAll
    static void start() throws IOException {
        server = FinanceServer.start(0);
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @ParameterizedTest
    @CsvSource({
        "/health, 200, status",
        "/balance?income=100.50&expense=20.25, 200, 80.25",
        "/balance?income=3&expense=4, 200, -1.00",
        "/balance?income=0&expense=1, 400, invalid",
        "/balance?income=1.555&expense=2, 400, invalid",
        "/balance, 400, invalid",
        "/unknown, 404, error"
    })
    void request(String path, int status, String value) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(status);
            assertThat(response.body()).contains(value);
        }
    }
}
