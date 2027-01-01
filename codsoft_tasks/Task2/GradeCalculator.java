import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class GradeCalculator {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8081), 0);
        server.createContext("/api/calculate", exchange -> {
            try {
                if (!exchange.getRequestMethod().equals("POST")) {
                    send(exchange, 405, "Method not allowed", "text/plain");
                    return;
                }
                String body = new String(exchange.getRequestBody().readNBytes(8193), StandardCharsets.UTF_8);
                if (body.length() > 8192)
                    throw new IllegalArgumentException();
                String[] parts = body.split("&");
                if (parts.length < 1 || parts.length > 30)
                    throw new IllegalArgumentException();
                double total = 0;
                boolean pass = true;
                for (String part : parts) {
                    String[] pair = part.split("=", 2);
                    if (pair.length != 2 || !pair[0].equals("mark"))
                        throw new IllegalArgumentException();
                    double mark = Double.parseDouble(URLDecoder.decode(pair[1], "UTF-8"));
                    if (!Double.isFinite(mark) || mark < 0 || mark > 100)
                        throw new IllegalArgumentException();
                    total += mark;
                    if (mark < 35)
                        pass = false;
                }
                double percent = total / parts.length;
                String grade = !pass ? "F"
                        : percent >= 90 ? "A+"
                                : percent >= 80 ? "A"
                                        : percent >= 70 ? "B" : percent >= 60 ? "C" : percent >= 50 ? "D" : "E";
                String json = String.format(Locale.US,
                        "{\"total\":%.2f,\"maximum\":%d,\"percentage\":%.2f,\"grade\":\"%s\",\"status\":\"%s\"}", total,
                        parts.length * 100, percent, grade, pass ? "Pass" : "Fail");
                send(exchange, 200, json, "application/json");
            } catch (IllegalArgumentException e) {
                send(exchange, 400, "{\"error\":\"Enter valid marks from 0 to 100.\"}", "application/json");
            }
        });
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String file = path.equals("/") ? "index.html" : path.substring(1);
            if (!Arrays.asList("index.html", "style.css", "script.js").contains(file)) {
                send(exchange, 404, "Not found", "text/plain");
                return;
            }
            String type = file.endsWith(".html") ? "text/html"
                    : file.endsWith(".css") ? "text/css" : "application/javascript";
            send(exchange, 200, Files.readString(Paths.get("web", file)), type);
        });
        server.start();
        System.out.println("Grade calculator running at http://localhost:8081");
    }

    static void send(HttpExchange e, int status, String body, String type) throws java.io.IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        e.sendResponseHeaders(status, bytes.length);
        try (java.io.OutputStream out = e.getResponseBody()) {
            out.write(bytes);
        }
    }
}
