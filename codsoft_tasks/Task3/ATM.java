import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

class BankAccount {
    private long balance = 10000; // whole rupees, demo balance
    synchronized long balance() { return balance; }
    synchronized String deposit(long amount) {
        if (amount <= 0 || amount > 1000000 || balance > 1000000000L - amount) return "Invalid deposit amount.";
        balance += amount;
        return "Deposit successful.";
    }
    synchronized String withdraw(long amount) {
        if (amount <= 0) return "Enter a positive amount.";
        if (amount > balance) return "Insufficient balance.";
        balance -= amount;
        return "Withdrawal successful.";
    }
}

public class ATM {
    private static final Map<String, BankAccount> accounts = new ConcurrentHashMap<>();
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8082), 0);
        server.createContext("/api/atm", ATM::api);
        server.createContext("/", ATM::page);
        server.start();
        System.out.println("ATM demo running at http://localhost:8082");
    }
    private static void page(HttpExchange e) throws java.io.IOException {
        String path = e.getRequestURI().getPath();
        String file = path.equals("/") ? "index.html" : path.substring(1);
        if (!e.getRequestMethod().equals("GET") || !(file.equals("index.html") || file.equals("style.css") || file.equals("script.js"))) {
            send(e, 404, "text/plain", "Not found"); return;
        }
        Path p = Path.of("web", file);
        if (!Files.exists(p)) { send(e, 404, "text/plain", "File not found. Run from Task3 folder."); return; }
        String type = file.endsWith(".html") ? "text/html" : file.endsWith(".css") ? "text/css" : "text/javascript";
        send(e, 200, type, Files.readString(p));
    }
    private static void api(HttpExchange e) throws java.io.IOException {
        if (!e.getRequestMethod().equals("POST")) { send(e, 405, "application/json", "{\"message\":\"POST required\"}"); return; }
        String id = "";
        String cookie = e.getRequestHeaders().getFirst("Cookie");
        if (cookie != null) for (String part : cookie.split(";")) {
            String s = part.trim(); if (s.startsWith("atmSession=")) id = s.substring(11);
        }
        if (!accounts.containsKey(id)) {
            id = UUID.randomUUID().toString(); accounts.put(id, new BankAccount());
            e.getResponseHeaders().add("Set-Cookie", "atmSession=" + id + "; HttpOnly; SameSite=Strict; Path=/");
        }
        BankAccount account = accounts.get(id);
        Map<String,String> form = new HashMap<>();
        String body = new String(e.getRequestBody().readNBytes(4096), StandardCharsets.UTF_8);
        try {
            for (String pair : body.split("&")) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2) form.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
            }
            String action = form.getOrDefault("action", "");
            String message;
            if (action.equals("balance")) message = "Balance checked.";
            else if (action.equals("deposit") || action.equals("withdraw")) {
                long amount = Long.parseLong(form.getOrDefault("amount", ""));
                message = action.equals("deposit") ? account.deposit(amount) : account.withdraw(amount);
            } else message = "Invalid action.";
            send(e, 200, "application/json", "{\"message\":\"" + message + "\",\"balance\":" + account.balance() + "}");
        } catch (IllegalArgumentException ex) {
            send(e, 400, "application/json", "{\"message\":\"Enter a valid whole number.\"}");
        }
    }
    private static void send(HttpExchange e, int status, String type, String body) throws java.io.IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        e.getResponseHeaders().set("Cache-Control", "no-store");
        e.sendResponseHeaders(status, bytes.length);
        try (java.io.OutputStream out = e.getResponseBody()) { out.write(bytes); }
    }
}
