package ru.finance;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import ru.finance.core.domain.Money;
import ru.finance.core.exception.ValidationException;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Stateless balance preview. No access to users or stored wallets. */
final class FinanceServer {
    private static final String AMOUNT = "([0-9]{1,13}(?:[.][0-9]{1,2})?)";
    private static final Pattern QUERY = Pattern.compile("income=" + AMOUNT + "&expense=" + AMOUNT);

    private FinanceServer() {}

    static HttpServer start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 16);
        server.createContext("/", FinanceServer::handle);
        server.start();
        return server;
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                send(exchange, 405, "{\"error\":\"GET required\"}");
                return;
            }
            switch (exchange.getRequestURI().getPath()) {
                case "/health" -> send(exchange, 200, "{\"status\":\"ok\"}");
                case "/balance" -> balance(exchange);
                default -> send(exchange, 404, "{\"error\":\"not found\"}");
            }
        }
    }

    private static void balance(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getRawQuery();
        Matcher values = QUERY.matcher(query == null ? "" : query);
        if (values.matches()) {
            try {
                BigDecimal income = Money.requirePositive(new BigDecimal(values.group(1)));
                BigDecimal expense = Money.requirePositive(new BigDecimal(values.group(2)));
                String result = income.subtract(expense).toPlainString();
                send(exchange, 200, "{\"balance\":" + result + "}");
                return;
            } catch (ValidationException invalidAmount) {
                // Map domain validation errors to the same response as malformed requests.
            }
        }
        send(exchange, 400, "{\"error\":\"invalid income or expense\"}");
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
