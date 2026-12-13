import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Main entry point for the Student Expense Tracker backend.
 * Uses Java's built-in com.sun.net.httpserver.HttpServer on port 8080
 * to serve both the REST API (/api/*) and static frontend files (web/*).
 */
public class WebServer {

    private static final int DEFAULT_PORT = 8080;
    private static final String DATA_FILE = "expenses.csv";
    private static final Path WEB_ROOT = Paths.get("web").toAbsolutePath().normalize();

    public static void main(String[] args) throws IOException {
        // OOP Concept: POLYMORPHISM — FileStorage referenced through Storage interface
        Storage storage = new FileStorage(DATA_FILE);
        ExpenseManager manager = new ExpenseManager(storage);

        int port = getPort();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // REST API endpoints
        server.createContext("/api/expenses", exchange -> handleExpenses(exchange, manager));
        server.createContext("/api/summary", exchange -> handleSummary(exchange, manager));

        // Static frontend files (index.html, style.css, script.js)
        server.createContext("/", WebServer::handleStaticFiles);

        server.setExecutor(null); // Use default executor
        server.start();

        System.out.println("Student Expense Tracker is running at http://localhost:" + port);
        System.out.println("Loaded " + manager.getAll().size() + " expense(s) from " + DATA_FILE);
    }

    private static int getPort() {
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try {
                return Integer.parseInt(envPort.trim());
            } catch (NumberFormatException e) {
                System.err.println("Invalid PORT environment variable '" + envPort + "', falling back to " + DEFAULT_PORT);
            }
        }
        return DEFAULT_PORT;
    }

    private static void handleExpenses(HttpExchange exchange, ExpenseManager manager) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        String path = exchange.getRequestURI().getPath();

        if (path.equals("/api/expenses") || path.equals("/api/expenses/")) {
            if ("GET".equals(method)) {
                String json = expensesToJson(manager.getAll());
                sendJson(exchange, 200, json);
            } else if ("POST".equals(method)) {
                handleAddExpense(exchange, manager);
            } else {
                sendJson(exchange, 405, errorJson("Method not allowed."));
            }
            return;
        }

        // Handle DELETE /api/expenses/{index}
        if (path.startsWith("/api/expenses/")) {
            if (!"DELETE".equals(method)) {
                sendJson(exchange, 405, errorJson("Method not allowed."));
                return;
            }
            String indexPart = path.substring("/api/expenses/".length());
            int index;
            try {
                index = Integer.parseInt(indexPart);
            } catch (NumberFormatException e) {
                sendJson(exchange, 400, errorJson("Invalid expense index."));
                return;
            }

            if (manager.remove(index)) {
                sendJson(exchange, 200, "{\"message\":\"Expense deleted.\"}");
            } else {
                sendJson(exchange, 404, errorJson("Expense not found at index " + index + "."));
            }
            return;
        }

        sendJson(exchange, 404, errorJson("Endpoint not found."));
    }

    private static void handleAddExpense(HttpExchange exchange, ExpenseManager manager) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> params = parseFormUrlEncoded(body);

        String title = params.get("title");
        String amountStr = params.get("amount");
        String dateStr = params.get("date");
        String categoryStr = params.get("category");

        try {
            if (title == null || title.trim().isEmpty()) {
                throw new IllegalArgumentException("Title is required.");
            }
            if (amountStr == null || amountStr.trim().isEmpty()) {
                throw new InvalidAmountException("Amount is required.");
            }

            double amount;
            try {
                amount = Double.parseDouble(amountStr.trim());
            } catch (NumberFormatException e) {
                throw new InvalidAmountException("Amount must be a valid number.");
            }

            if (dateStr == null || dateStr.trim().isEmpty()) {
                throw new IllegalArgumentException("Date is required.");
            }
            try {
                LocalDate.parse(dateStr.trim());
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Date must be in YYYY-MM-DD format.");
            }

            if (categoryStr == null || categoryStr.trim().isEmpty()) {
                throw new IllegalArgumentException("Category is required.");
            }
            Category category;
            try {
                category = Category.valueOf(categoryStr.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid category. Choose FOOD, TRAVEL, BOOKS, ENTERTAINMENT, or OTHER.");
            }

            Expense expense = new Expense(title, amount, dateStr.trim(), category);
            manager.add(expense);
            sendJson(exchange, 201, expenseToJson(expense));

        } catch (InvalidAmountException | IllegalArgumentException e) {
            sendJson(exchange, 400, errorJson(e.getMessage()));
        }
    }

    private static void handleSummary(HttpExchange exchange, ExpenseManager manager) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, errorJson("Method not allowed."));
            return;
        }

        double total = manager.getTotal();
        Map<Category, Double> byCategory = manager.totalByCategory();

        StringBuilder json = new StringBuilder();
        json.append("{\"total\":").append(String.format(Locale.US, "%.2f", total));
        json.append(",\"byCategory\":{");

        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            Category cat = categories[i];
            double value = byCategory.getOrDefault(cat, 0.0);
            json.append("\"").append(cat.name()).append("\":")
                .append(String.format(Locale.US, "%.2f", value));
            if (i < categories.length - 1) {
                json.append(",");
            }
        }
        json.append("}}");

        sendJson(exchange, 200, json.toString());
    }

    private static void handleStaticFiles(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        String rawPath = exchange.getRequestURI().getRawPath();
        if (rawPath == null || rawPath.equals("/")) {
            rawPath = "/index.html";
        }

        String decodedPath;
        try {
            decodedPath = URLDecoder.decode(rawPath, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            sendText(exchange, 400, "Bad Request");
            return;
        }

        // Remove leading slash so Path.resolve treats it as relative to WEB_ROOT
        String relativePath = decodedPath.startsWith("/") ? decodedPath.substring(1) : decodedPath;
        Path targetPath;
        try {
            targetPath = WEB_ROOT.resolve(relativePath).normalize();
        } catch (InvalidPathException e) {
            sendText(exchange, 400, "Bad Request");
            return;
        }

        // Security: block path traversal attempts (e.g., /../src/WebServer.java)
        if (!targetPath.startsWith(WEB_ROOT)) {
            sendText(exchange, 403, "Forbidden");
            return;
        }

        if (!Files.exists(targetPath) || Files.isDirectory(targetPath)) {
            sendText(exchange, 404, "Not Found");
            return;
        }

        byte[] content = Files.readAllBytes(targetPath);
        exchange.getResponseHeaders().set("Content-Type", getContentType(targetPath));
        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(content);
        }
    }

    private static Map<String, String> parseFormUrlEncoded(String body) {
        Map<String, String> params = new HashMap<>();
        if (body == null || body.isEmpty()) {
            return params;
        }
        String[] pairs = body.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, val);
            }
        }
        return params;
    }

    private static String expensesToJson(List<Expense> expenses) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < expenses.size(); i++) {
            sb.append(expenseToJson(expenses.get(i)));
            if (i < expenses.size() - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private static String expenseToJson(Expense e) {
        return String.format(
                Locale.US,
                "{\"title\":\"%s\",\"amount\":%.2f,\"date\":\"%s\",\"category\":\"%s\"}",
                escapeJson(e.getTitle()),
                e.getAmount(),
                escapeJson(e.getDate()),
                e.getCategory().name()
        );
    }

    private static String errorJson(String message) {
        return "{\"error\":\"" + escapeJson(message) + "\"}";
    }

    private static String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"':  sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static String getContentType(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".html")) return "text/html; charset=UTF-8";
        if (name.endsWith(".css"))  return "text/css; charset=UTF-8";
        if (name.endsWith(".js"))   return "application/javascript; charset=UTF-8";
        if (name.endsWith(".json")) return "application/json; charset=UTF-8";
        if (name.endsWith(".svg"))  return "image/svg+xml";
        if (name.endsWith(".png"))  return "image/png";
        return "application/octet-stream";
    }

    private static void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendText(HttpExchange exchange, int statusCode, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
