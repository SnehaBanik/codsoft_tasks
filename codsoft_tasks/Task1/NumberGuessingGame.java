import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class NumberGuessingGame {
    static final int MAX_ATTEMPTS = 7;
    static final Map<String, Game> games = new ConcurrentHashMap<>();
    static final Random random = new Random();

    static class Game {
        int number, attempts, score, round = 1, wins;
        boolean finished, won;
        String message;

        Game() {
            resetRound();
        }

        void resetRound() {
            number = random.nextInt(100) + 1;
            attempts = 0;
            finished = false;
            won = false;
            message = "Guess a number between 1 and 100!";
        }

        void guess(int value) {
            if (finished)
                return;
            if (value < 1 || value > 100) {
                message = "Enter a number from 1 to 100.";
                return;
            }
            attempts++;
            if (value == number) {
                int points = (MAX_ATTEMPTS - attempts + 1) * 10;
                score += points;
                wins++;
                finished = true;
                won = true;
                message = "Correct! You earned " + points + " points!";
            } else if (attempts == MAX_ATTEMPTS) {
                finished = true;
                message = "Game over! The number was " + number + ".";
            } else {
                message = value > number ? "Too high! Try a smaller number." : "Too low! Try a larger number.";
            }
        }

        String json() {
            return "{\"attempts\":" + attempts + ",\"maxAttempts\":" + MAX_ATTEMPTS + ",\"score\":" + score
                    + ",\"round\":" + round + ",\"wins\":" + wins + ",\"finished\":" + finished + ",\"won\":" + won
                    + ",\"message\":\"" + message + "\"}";
        }
    }

    static void send(HttpExchange ex, int status, String type, byte[] bytes) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    static void api(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) {
            send(ex, 405, "text/plain", new byte[0]);
            return;
        }
        String origin = ex.getRequestHeaders().getFirst("Origin");
        if (origin != null && !origin.equals("http://localhost:8080") && !origin.equals("http://127.0.0.1:8080")) {
            send(ex, 403, "text/plain", new byte[0]);
            return;
        }
        String id = null;
        String cookies = ex.getRequestHeaders().getFirst("Cookie");
        if (cookies != null)
            for (String c : cookies.split(";"))
                if (c.trim().startsWith("gameId="))
                    id = c.trim().substring(7);
        if (id == null || !games.containsKey(id)) {
            id = UUID.randomUUID().toString();
            games.put(id, new Game());
            ex.getResponseHeaders().add("Set-Cookie", "gameId=" + id + "; Path=/; HttpOnly; SameSite=Strict");
        }
        Game g = games.get(id);
        String path = ex.getRequestURI().getPath();
        String body = new String(ex.getRequestBody().readNBytes(100), StandardCharsets.UTF_8).trim();
        String result;
        synchronized (g) {
            if (path.equals("/api/guess")) {
                try {
                    g.guess(Integer.parseInt(body));
                } catch (NumberFormatException e) {
                    g.message = "Please enter a valid integer.";
                }
            } else if (path.equals("/api/next")) {
                if (g.finished) {
                    g.round++;
                    g.resetRound();
                }
            } else if (path.equals("/api/restart")) {
                g = new Game();
                games.put(id, g);
            } else if (!path.equals("/api/state")) {
                send(ex, 404, "text/plain", new byte[0]);
                return;
            }
            result = g.json();
        }
        send(ex, 200, "application/json; charset=utf-8", result.getBytes(StandardCharsets.UTF_8));
    }

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 0);
        server.createContext("/api/", NumberGuessingGame::api);
        server.createContext("/", ex -> {
            String path = ex.getRequestURI().getPath();
            String file, type;
            switch (path) {
                case "/":
                    file = "index.html";
                    type = "text/html; charset=utf-8";
                    break;
                case "/style.css":
                    file = "style.css";
                    type = "text/css; charset=utf-8";
                    break;
                case "/script.js":
                    file = "script.js";
                    type = "application/javascript; charset=utf-8";
                    break;
                default:
                    send(ex, 404, "text/plain", new byte[0]);
                    return;
            }
            send(ex, 200, type, Files.readAllBytes(Paths.get("web", file)));
        });
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        System.out.println("Game running at http://localhost:8080");
    }
}
