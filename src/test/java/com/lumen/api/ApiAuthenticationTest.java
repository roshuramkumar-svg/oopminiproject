package com.lumen.api;

import com.lumen.auth.AuthService;
import com.lumen.auth.EmailSender;
import com.lumen.dao.AccountDao;
import com.lumen.dao.Database;
import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.dao.ProgressDao;
import com.lumen.model.Task;
import com.lumen.service.GamificationService;
import com.lumen.service.PlannerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiAuthenticationTest {
    @TempDir Path temp;

    @Test
    void signUpCreatesPrivateSessionAndProtectsPlannerRoutes() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket()) {
            socket.bind(new InetSocketAddress("127.0.0.1", 0));
            port = socket.getLocalPort();
        }
        Database database = new Database(temp.resolve("accounts.db"));
        JdbcPlannerItemDao items = new JdbcPlannerItemDao(database);
        items.save(new Task("Existing local planner item"));
        CapturingEmailSender email = new CapturingEmailSender();
        ApiServer server = new ApiServer(port, new PlannerService(items), items,
                new AuthService(new AccountDao(database), email),
                new GamificationService(items, new ProgressDao(database)));
        try {
            HttpClient first = client();
            HttpClient second = client();
            URI base = URI.create("http://127.0.0.1:" + port);

            HttpResponse<String> protectedPage = get(first, base.resolve("/app.html"));
            assertEquals(302, protectedPage.statusCode());
            assertEquals("/login.html", protectedPage.headers().firstValue("location").orElseThrow());
            for (String page : new String[]{"/tasks.html", "/schedule.html", "/habits.html", "/wellbeing.html",
                    "/journal.html", "/finance.html", "/meals.html", "/goals.html", "/insights.html", "/daily-log.html"}) {
                assertEquals(302, get(first, base.resolve(page)).statusCode(), page);
            }
            assertEquals(302, get(first, base.resolve("/boosters.html")).statusCode());
            assertEquals(302, get(first, base.resolve("/badges.html")).statusCode());
            assertEquals(200, get(first, base.resolve("/login.html")).statusCode());
            assertEquals(200, get(first, base.resolve("/forgot-password.html")).statusCode());
            assertEquals(200, get(first, base.resolve("/signup.html")).statusCode());
            assertEquals(200, get(first, base.resolve("/logout.html")).statusCode());

            HttpResponse<String> crossOrigin = send(first, HttpRequest.newBuilder(base.resolve("/api/auth/register"))
                    .header("Content-Type", "application/json").header("Origin", "http://attacker.example")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"email\":\"blocked@example.test\"}")).build());
            assertEquals(403, crossOrigin.statusCode());

            HttpResponse<String> firstRegistration = post(first, base.resolve("/api/auth/register"),
                    "{\"displayName\":\"First\",\"email\":\"first@example.test\",\"password\":\"first-password-123\"}");
            assertEquals(201, firstRegistration.statusCode());
            assertTrue(firstRegistration.headers().firstValue("set-cookie").orElse("").contains("HttpOnly"));
            assertEquals(200, get(first, base.resolve("/boosters.html")).statusCode());
            assertEquals(200, get(first, base.resolve("/badges.html")).statusCode());
            for (String page : new String[]{"/tasks.html", "/schedule.html", "/habits.html", "/wellbeing.html",
                    "/journal.html", "/finance.html", "/meals.html", "/goals.html", "/insights.html", "/daily-log.html"}) {
                assertEquals(200, get(first, base.resolve(page)).statusCode(), page);
            }
            assertEquals(1, get(first, base.resolve("/api/items")).body().split("Existing local planner item", -1).length - 1);

            HttpResponse<String> secondRegistration = post(second, base.resolve("/api/auth/register"),
                    "{\"displayName\":\"Second\",\"email\":\"second@example.test\",\"password\":\"second-password-123\"}");
            assertEquals(201, secondRegistration.statusCode());
            assertEquals("[]", get(second, base.resolve("/api/items")).body());

            String resetMessage = post(first, base.resolve("/api/auth/request-password-reset"),
                    "{\"email\":\"first@example.test\"}").body();
            assertTrue(resetMessage.contains("If an account exists"));
            assertEquals(resetMessage, post(first, base.resolve("/api/auth/request-password-reset"),
                    "{\"email\":\"unknown@example.test\"}").body());
            assertEquals(1, email.sendCount.get());
            String resetCode = email.lastBody.get().replaceAll("(?s).*code is ([0-9]{6}).*", "$1");
            String wrongCode = resetCode.equals("000000") ? "000001" : "000000";
            assertEquals(400, post(first, base.resolve("/api/auth/reset-password"),
                    "{\"email\":\"first@example.test\",\"code\":\"" + wrongCode
                            + "\",\"newPassword\":\"changed-password-456\"}").statusCode());
            assertEquals(204, post(first, base.resolve("/api/auth/reset-password"),
                    "{\"email\":\"FIRST@example.test\",\"code\":\"" + resetCode
                            + "\",\"newPassword\":\"changed-password-456\"}").statusCode());
            assertEquals(400, post(first, base.resolve("/api/auth/reset-password"),
                    "{\"email\":\"first@example.test\",\"code\":\"" + resetCode
                            + "\",\"newPassword\":\"another-password-789\"}").statusCode());
            assertEquals(401, get(first, base.resolve("/api/tasks")).statusCode());
            assertEquals(401, post(first, base.resolve("/api/auth/login"),
                    "{\"email\":\"first@example.test\",\"password\":\"first-password-123\"}").statusCode());
            assertEquals(200, post(first, base.resolve("/api/auth/login"),
                    "{\"email\":\"first@example.test\",\"password\":\"changed-password-456\"}").statusCode());

            HttpResponse<String> taskResponse = post(first, base.resolve("/api/tasks"),
                    "{\"title\":\"Earn a first win\"}");
            String taskId = com.lumen.util.Json.MAPPER.readTree(taskResponse.body()).path("id").asText();
            assertEquals(201, taskResponse.statusCode());
            assertEquals(200, send(first, HttpRequest.newBuilder(base.resolve("/api/tasks/" + taskId + "/complete"))
                    .method("PATCH", HttpRequest.BodyPublishers.noBody()).build()).statusCode());
            assertTrue(get(first, base.resolve("/api/tasks")).body().contains("\"completedAt\""));
            assertTrue(get(first, base.resolve("/api/badges")).body().contains("\"earned\":true"));
            assertEquals(200, post(first, base.resolve("/api/boosters/breathe/use"), "{}").statusCode());
            assertTrue(get(first, base.resolve("/api/boosters")).body().contains("\"usesToday\":1"));
            assertTrue(get(second, base.resolve("/api/badges")).body().contains("\"earned\":false"));

            assertEquals(204, post(first, base.resolve("/api/auth/logout"), "{}").statusCode());
            assertEquals(401, get(first, base.resolve("/api/tasks")).statusCode());
            assertEquals(200, post(first, base.resolve("/api/auth/login"),
                    "{\"email\":\"first@example.test\",\"password\":\"changed-password-456\"}").statusCode());
            assertEquals(200, get(first, base.resolve("/api/tasks")).statusCode());
        } finally {
            server.close();
        }
    }

    private HttpClient client() {
        CookieManager cookies = new CookieManager();
        cookies.setCookiePolicy(CookiePolicy.ACCEPT_ALL);
        return HttpClient.newBuilder().cookieHandler(cookies)
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private HttpResponse<String> get(HttpClient client, URI uri) throws Exception {
        return client.send(HttpRequest.newBuilder(uri).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(HttpClient client, URI uri, String body) throws Exception {
        return send(client, HttpRequest.newBuilder(uri).header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    private HttpResponse<String> send(HttpClient client, HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static final class CapturingEmailSender implements EmailSender {
        private final AtomicReference<String> lastBody = new AtomicReference<>("");
        private final java.util.concurrent.atomic.AtomicInteger sendCount = new java.util.concurrent.atomic.AtomicInteger();

        @Override public boolean isConfigured() { return true; }
        @Override public void send(String recipient, String subject, String body) {
            lastBody.set(body);
            sendCount.incrementAndGet();
        }
    }
}
