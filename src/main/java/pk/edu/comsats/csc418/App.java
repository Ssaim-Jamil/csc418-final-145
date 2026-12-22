
package pk.edu.comsats.csc418;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public class App {

    private static final Calculator CALC = new Calculator();
    private static final AtomicLong REQUESTS = new AtomicLong(0);

    public static void main(String[] args) throws IOException {

        String regNo = System.getenv().getOrDefault(
                "REG_NO", "SP23-BSE-145-C"
        );

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0
        );

        server.createContext("/", exchange ->
                send(exchange, 200,
                        "ShopCalc Application | Registration: " + regNo));

        server.createContext("/health", exchange ->
                send(exchange, 200, "UP"));

        server.createContext("/add", exchange ->
                calc(exchange, "add"));

        server.createContext("/subtract", exchange ->
                calc(exchange, "subtract"));

        server.createContext("/multiply", exchange ->
                calc(exchange, "multiply"));

        server.createContext("/divide", exchange ->
                calc(exchange, "divide"));

        server.createContext("/score", exchange -> {
            try {
                Map<String, String> params = query(exchange);
                String value = params.get("x");

                if (value == null || value.trim().isEmpty()) {
                    send(exchange, 400, "Missing parameter: x");
                    return;
                }

                int x = Integer.parseInt(value.trim());
                int result = CALC.score(x);

                send(exchange, 200, String.valueOf(result));

            } catch (NumberFormatException e) {
                send(exchange, 400,
                        "Invalid parameter: x must be numeric");
            } catch (Exception e) {
                send(exchange, 400, "Invalid request");
            }
        });

        server.createContext("/metrics", App::metrics);

        server.start();
        System.out.println("ShopCalc started on port 8080");
    }

    private static void calc(
            HttpExchange exchange, String operation
    ) throws IOException {

        try {
            Map<String, String> params = query(exchange);

            int a = Integer.parseInt(params.get("a"));
            int b = Integer.parseInt(params.get("b"));

            int result;

            switch (operation) {
                case "add":
                    result = CALC.add(a, b);
                    break;
                case "subtract":
                    result = CALC.subtract(a, b);
                    break;
                case "multiply":
                    result = CALC.multiply(a, b);
                    break;
                case "divide":
                    result = CALC.divide(a, b);
                    break;
                default:
                    send(exchange, 400, "Unknown operation");
                    return;
            }

            send(exchange, 200, String.valueOf(result));

        } catch (Exception e) {
            send(exchange, 400,
                    "Invalid calculation parameters");
        }
    }

    private static void metrics(HttpExchange exchange)
            throws IOException {

        REQUESTS.incrementAndGet();

        String response =
                "# HELP shopcalc_requests_total Total HTTP requests\n" +
                "# TYPE shopcalc_requests_total counter\n" +
                "shopcalc_requests_total " + REQUESTS.get() + "\n";

        exchange.getResponseHeaders().set(
                "Content-Type",
                "text/plain; version=0.0.4; charset=utf-8"
        );

        sendWithoutIncrement(exchange, 200, response);
    }

    private static Map<String, String> query(
            HttpExchange exchange
    ) {

        Map<String, String> result = new HashMap<>();

        String rawQuery = exchange.getRequestURI().getRawQuery();

        if (rawQuery == null || rawQuery.isEmpty()) {
            return result;
        }

        for (String pair : rawQuery.split("&")) {
            String[] parts = pair.split("=", 2);

            if (parts.length == 2) {
                result.put(parts[0], parts[1]);
            }
        }

        return result;
    }

    private static void send(
            HttpExchange exchange, int status, String response
    ) throws IOException {

        REQUESTS.incrementAndGet();
        sendWithoutIncrement(exchange, status, response);
    }

    private static void sendWithoutIncrement(
            HttpExchange exchange, int status, String response
    ) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
