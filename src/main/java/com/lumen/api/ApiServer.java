package com.lumen.api;
import com.fasterxml.jackson.databind.JsonNode;
import com.lumen.auth.Account;
import com.lumen.auth.AuthService;
import com.lumen.auth.EmailDeliveryException;
import com.lumen.analytics.SustainabilityEngine;
import com.lumen.analytics.CorrelationEngine;
import com.lumen.analytics.LifeBalanceEngine;
import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.exception.ParseException;
import com.lumen.exception.ValidationException;
import com.lumen.io.ExportService;
import com.lumen.model.PlannerItem;
import com.lumen.model.HealthEntry;
import com.lumen.model.Meal;
import com.lumen.model.Expense;
import com.lumen.model.Event;
import com.lumen.model.Habit;
import java.time.LocalDate;
import com.lumen.model.Task;
import com.lumen.nlp.CaptureResult;
import com.lumen.nlp.NaturalLanguageParser;
import com.lumen.service.PlannerService;
import com.lumen.service.GamificationService;
import com.lumen.util.Json;
import com.lumen.util.ItemJson;
import com.lumen.util.AppLog;
import java.util.logging.Level;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;
public final class ApiServer implements AutoCloseable {
    private final Javalin app;
    private final PlannerService service;
    private final JdbcPlannerItemDao dao;
    private final AuthService auth;
    private final GamificationService gamification;
    private final NaturalLanguageParser parser = new NaturalLanguageParser();
    public ApiServer(int port, PlannerService service, JdbcPlannerItemDao dao, AuthService auth,
                     GamificationService gamification) {
        this.service = service; this.dao = dao; this.auth = auth; this.gamification = gamification;
        app = Javalin.create();
        app.before(ctx -> {
            if (ctx.path().startsWith("/api/")) ctx.header("Cache-Control", "no-store");
            if (ctx.path().startsWith("/api/") && isMutation(ctx.method().name())) {
                String origin = ctx.header("Origin");
                if (origin != null && !origin.equalsIgnoreCase(ctx.scheme() + "://" + ctx.host())) {
                    ctx.status(403).json(Map.of("error", "Cross-origin requests are not allowed."));
                    ctx.skipRemainingHandlers();
                    return;
                }
            }
            if (isPublicPath(ctx.path())) return;
            var account = auth.authenticate(ctx.cookie("lumen_session"));
            if (account.isEmpty()) {
                if (ctx.path().startsWith("/api/")) {
                    ctx.status(401).json(Map.of("error", "Please sign in to continue."));
                } else {
                    ctx.redirect("/login.html");
                }
                ctx.skipRemainingHandlers();
                return;
            }
            ctx.attribute("account", account.get());
        });
        app.get("/", ctx -> staticFile(ctx, "index.html"));
        app.get("/login.html", ctx -> staticFile(ctx, "login.html"));
        app.get("/signup.html", ctx -> staticFile(ctx, "signup.html"));
        app.get("/forgot-password.html", ctx -> staticFile(ctx, "forgot-password.html"));
        app.get("/logout.html", ctx -> staticFile(ctx, "logout.html"));
        app.get("/app.html", ctx -> staticFile(ctx, "app.html"));
        app.get("/boosters.html", ctx -> staticFile(ctx, "boosters.html"));
        app.get("/badges.html", ctx -> staticFile(ctx, "badges.html"));
        Map.ofEntries(
                Map.entry("tasks", "/tasks.html"),
                Map.entry("schedule", "/schedule.html"),
                Map.entry("habits", "/habits.html"),
                Map.entry("wellbeing", "/wellbeing.html"),
                Map.entry("journal", "/journal.html"),
                Map.entry("finance", "/finance.html"),
                Map.entry("meals", "/meals.html"),
                Map.entry("goals", "/goals.html"),
                Map.entry("insights", "/insights.html"),
                Map.entry("daily-log", "/daily-log.html")
        ).forEach((resource, route) -> app.get(route, ctx -> staticFile(ctx, resource + ".html")));
        app.get("/assets/{file}", ctx -> staticFile(ctx, "assets/" + ctx.pathParam("file")));
        app.get("/api/health", ctx -> json(ctx, java.util.Map.of("status", "ok", "app", "Lumen")));
        app.post("/api/auth/register", ctx -> {
            try {
                JsonNode request = Json.MAPPER.readTree(ctx.body());
                AuthService.Login login = auth.register(request.path("email").asText(),
                        request.path("displayName").asText(), request.path("password").asText().toCharArray());
                setSessionCookie(ctx, login);
                json(ctx, Map.of("account", login.account()));
                ctx.status(201);
            } catch (ValidationException e) {
                ctx.status(400).json(Map.of("error", e.getMessage()));
            }
        });
        app.post("/api/auth/login", ctx -> {
            try {
                JsonNode request = Json.MAPPER.readTree(ctx.body());
                AuthService.Login login = auth.login(request.path("email").asText(),
                        request.path("password").asText().toCharArray());
                setSessionCookie(ctx, login);
                json(ctx, Map.of("account", login.account()));
            } catch (ValidationException e) {
                ctx.status(401).json(Map.of("error", e.getMessage()));
            }
        });
        app.post("/api/auth/request-password-reset", ctx -> {
            try {
                JsonNode request = Json.MAPPER.readTree(ctx.body());
                auth.requestPasswordReset(request.path("email").asText());
                ctx.status(202).json(Map.of("message",
                        "If an account exists for that email, a verification code will be sent."));
            } catch (EmailDeliveryException e) {
                ctx.status(503).json(Map.of("error", e.getMessage()));
            }
        });
        app.post("/api/auth/reset-password", ctx -> {
            try {
                JsonNode request = Json.MAPPER.readTree(ctx.body());
                auth.resetPassword(request.path("email").asText(), request.path("code").asText(),
                        request.path("newPassword").asText().toCharArray());
                ctx.status(204);
            } catch (ValidationException e) {
                ctx.status(400).json(Map.of("error", e.getMessage()));
            }
        });
        app.get("/api/auth/session", ctx -> {
            var current = auth.authenticate(ctx.cookie("lumen_session"));
            if (current.isEmpty()) { ctx.status(401).json(Map.of("error", "Please sign in to continue.")); return; }
            json(ctx, Map.of("account", current.get()));
        });
        app.post("/api/auth/logout", ctx -> {
            auth.logout(ctx.cookie("lumen_session"));
            ctx.header("Set-Cookie", "lumen_session=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0");
            ctx.status(204);
        });
        app.get("/api/items", ctx -> json(ctx, service.timeline(account(ctx).id())));
        app.post("/api/items", ctx -> {
            PlannerItem item = ItemJson.readItem(Json.MAPPER.readTree(ctx.body()));
            if (item instanceof Event event) {
                if (event.getStartsAt() == null || event.getEndsAt() == null || !event.getEndsAt().isAfter(event.getStartsAt())) { ctx.status(400).json(Map.of("error", "An event needs a valid start and end time.")); return; }
                if (hasEventConflict(event, account(ctx).id())) { ctx.status(409).json(Map.of("error", "This event overlaps another scheduled event.")); return; }
            }
            String ownerId = account(ctx).id();
            json(ctx, item instanceof Task task ? service.createTask(task, ownerId) : dao.save(item, ownerId)); ctx.status(201);
        });
        app.post("/api/habits/{id}/check-in", ctx -> {
            String ownerId = account(ctx).id();
            var found = dao.findById(ctx.pathParam("id"), ownerId);
            if (found.isEmpty() || !(found.get() instanceof Habit habit)) { ctx.status(404).json(Map.of("error", "Habit was not found.")); return; }
            habit.getCheckIns().add(LocalDate.now()); json(ctx, dao.save(habit, ownerId));
        });
        app.get("/api/tasks", ctx -> json(ctx, service.tasks(account(ctx).id())));
        app.post("/api/tasks", ctx -> {
            try { Task task = Json.MAPPER.readValue(ctx.body(), Task.class); json(ctx, service.createTask(task, account(ctx).id())); ctx.status(201); }
            catch (ValidationException e) { ctx.status(400).json(java.util.Map.of("error", e.getMessage())); }
        });
        app.patch("/api/tasks/{id}/complete", ctx -> {
            try { json(ctx, service.complete(ctx.pathParam("id"), account(ctx).id())); }
            catch (ValidationException e) { ctx.status(404).json(java.util.Map.of("error", e.getMessage())); }
        });
        app.delete("/api/items/{id}", ctx -> { service.delete(ctx.pathParam("id"), account(ctx).id()); ctx.status(204); });
        app.post("/api/capture/preview", ctx -> {
            try { CaptureResult result = parser.parse(Json.MAPPER.readTree(ctx.body()).path("text").asText()); json(ctx, result); }
            catch (ParseException e) { ctx.status(422).json(java.util.Map.of("error", e.getMessage())); }
        });
        app.post("/api/capture", ctx -> {
            try {
                CaptureResult result = parser.parse(Json.MAPPER.readTree(ctx.body()).path("text").asText());
                String ownerId = account(ctx).id();
                if (result.item() instanceof Task task) json(ctx, service.createTask(task, ownerId));
                else json(ctx, dao.save(result.item(), ownerId));
                ctx.status(201);
            } catch (ParseException e) { ctx.status(422).json(java.util.Map.of("error", e.getMessage())); }
        });
        app.get("/api/boosters", ctx -> json(ctx, gamification.boosters(account(ctx).id())));
        app.post("/api/boosters/{id}/use", ctx -> {
            try {
                gamification.useBooster(account(ctx).id(), ctx.pathParam("id"));
                json(ctx, Map.of("message", "A small pause counts. Take this moment at your own pace."));
            } catch (IllegalArgumentException e) {
                ctx.status(404).json(Map.of("error", e.getMessage()));
            }
        });
        app.get("/api/badges", ctx -> json(ctx, gamification.badges(account(ctx).id())));
        app.get("/api/analytics/correlation", ctx -> correlation(ctx));
        app.get("/api/analytics/balance", ctx -> balance(ctx));
        app.get("/api/analytics/pace", ctx -> { List<PlannerItem> all = service.timeline(account(ctx).id()); List<HealthEntry> health = all.stream().filter(HealthEntry.class::isInstance).map(HealthEntry.class::cast).toList(); long activeDays = health.stream().filter(h -> h.getWorkout() != null && !h.getWorkout().isBlank()).map(HealthEntry::getDate).distinct().count(); int restDays = (int) Math.max(0, 7 - Math.min(7, activeDays)); json(ctx, new SustainabilityEngine().sustainablePace(service.tasks(account(ctx).id()), health, restDays)); });
        app.get("/api/analytics/eco", ctx -> { List<PlannerItem> all = service.timeline(account(ctx).id()); json(ctx, new SustainabilityEngine().ecoSummary(all.stream().filter(com.lumen.model.Meal.class::isInstance).map(com.lumen.model.Meal.class::cast).toList(), all.stream().filter(com.lumen.model.Expense.class::isInstance).map(com.lumen.model.Expense.class::cast).toList())); });
        app.get("/api/export/backup", ctx -> { Path p = java.nio.file.Files.createTempFile("lumen-backup-", ".zip"); try { new ExportService(dao, account(ctx).id()).backup(p); ctx.contentType("application/zip").header("Content-Disposition", "attachment; filename=\"lumen-backup.zip\"").result(java.nio.file.Files.readAllBytes(p)); } finally { java.nio.file.Files.deleteIfExists(p); } });
        app.get("/api/export/json", ctx -> { Path p = java.nio.file.Files.createTempFile("lumen-export-", ".json"); try { new ExportService(dao, account(ctx).id()).exportJson(p); ctx.contentType("application/json").result(java.nio.file.Files.readString(p)); } finally { java.nio.file.Files.deleteIfExists(p); } });
        app.get("/api/export/csv", ctx -> { Path p = java.nio.file.Files.createTempFile("lumen-export-", ".csv"); try { new ExportService(dao, account(ctx).id()).exportCsv(p); ctx.contentType("text/csv").result(java.nio.file.Files.readString(p)); } finally { java.nio.file.Files.deleteIfExists(p); } });
        app.post("/api/sync", ctx -> sync(ctx));
        app.exception(Exception.class, (e, ctx) -> { AppLog.LOG.log(Level.SEVERE, "HTTP request failed: " + ctx.method() + " " + ctx.path(), e); ctx.status(500).json(java.util.Map.of("error", "The request could not be completed.")); });
        app.start(port);
    }
    private boolean hasEventConflict(Event candidate, String ownerId) {
        return service.timeline(ownerId).stream().filter(Event.class::isInstance).map(Event.class::cast)
                .filter(existing -> !existing.getId().equals(candidate.getId()))
                .anyMatch(existing -> existing.getStartsAt() != null && existing.getEndsAt() != null
                        && candidate.getStartsAt().isBefore(existing.getEndsAt())
                        && candidate.getEndsAt().isAfter(existing.getStartsAt()));
    }
    private void correlation(Context ctx) throws IOException {
        List<HealthEntry> entries = service.timeline(account(ctx).id()).stream().filter(HealthEntry.class::isInstance).map(HealthEntry.class::cast).filter(h -> h.getSleepHours() > 0 && h.getMood() >= 1 && h.getMood() <= 5).toList();
        List<Double> sleep = entries.stream().map(HealthEntry::getSleepHours).toList();
        List<Double> mood = entries.stream().map(h -> (double) h.getMood()).toList();
        var result = new CorrelationEngine().pearson(sleep, mood);
        if (result.isEmpty()) { json(ctx, Map.of("sampleSize", entries.size(), "minimumSampleSize", 5, "insight", "Log sleep and mood together on five days to uncover a personal pattern.")); return; }
        double rested = entries.stream().filter(h -> h.getSleepHours() >= 7).mapToInt(HealthEntry::getMood).average().orElse(Double.NaN);
        double shortSleep = entries.stream().filter(h -> h.getSleepHours() < 7).mapToInt(HealthEntry::getMood).average().orElse(Double.NaN);
        var correlation = result.get();
        String insight = Double.isNaN(rested) || Double.isNaN(shortSleep) ? String.format(Locale.ROOT, "Sleep and mood move together (r=%.2f) across %d days; confidence is %s.", correlation.coefficient(), correlation.sampleSize(), correlation.confidence()) : String.format(Locale.ROOT, "On days you sleep 7+ hours, your mood averages %.1f points %s.", Math.abs(rested - shortSleep), rested >= shortSleep ? "higher" : "lower");
        json(ctx, Map.of("sampleSize", correlation.sampleSize(), "minimumSampleSize", 5, "coefficient", correlation.coefficient(), "confidence", correlation.confidence(), "insight", insight));
    }
    private void balance(Context ctx) throws IOException {
        List<PlannerItem> items = service.timeline(account(ctx).id());
        double health = items.stream().filter(HealthEntry.class::isInstance).count();
        double career = items.stream().filter(com.lumen.model.Task.class::isInstance).map(com.lumen.model.Task.class::cast).filter(com.lumen.model.Task::isCompleted).count();
        double finance = items.stream().filter(Expense.class::isInstance).count();
        double relationships = items.stream().filter(com.lumen.model.Event.class::isInstance).count();
        double growth = items.stream().filter(com.lumen.model.Goal.class::isInstance).map(com.lumen.model.Goal.class::cast).mapToDouble(com.lumen.model.Goal::progress).average().orElse(0) * 10;
        double fun = items.stream().filter(Meal.class::isInstance).count();
        double environment = items.stream().filter(Meal.class::isInstance).map(Meal.class::cast).filter(Meal::isPlantBased).count();
        double rest = items.stream().filter(HealthEntry.class::isInstance).map(HealthEntry.class::cast).mapToDouble(HealthEntry::getSleepHours).filter(h -> h > 0).average().orElse(0) * 10 / 8;
        Map<String, Double> activity = Map.of("Health", Math.min(10, health * 2), "Career", Math.min(10, career * 2), "Finance", Math.min(10, finance * 2), "Relationships", Math.min(10, relationships * 2), "Growth", growth, "Fun", Math.min(10, fun * 2), "Environment", Math.min(10, environment * 2), "Rest", Math.min(10, rest));
        var engine = new LifeBalanceEngine(); Map<String, Double> scores = engine.score(activity); json(ctx, Map.of("scores", scores, "nudge", engine.nudge(scores)));
    }
    private void sync(Context ctx) {
        try {
            List<PlannerItem> incoming = ItemJson.readList(ctx.body());
            String ownerId = account(ctx).id();
            List<String> conflicts = new ArrayList<>(); int applied = 0;
            for (PlannerItem candidate : incoming) {
                var local = dao.findById(candidate.getId(), ownerId);
                if (local.isPresent() && local.get().getUpdatedAt().isAfter(candidate.getUpdatedAt())) { conflicts.add(candidate.getId()); continue; }
                try { dao.save(candidate, ownerId); applied++; }
                catch (RuntimeException e) { conflicts.add(candidate.getId()); }
            }
            json(ctx, java.util.Map.of("applied", applied, "conflicts", conflicts, "strategy", "last-write-wins"));
        } catch (Exception e) { ctx.status(400).json(java.util.Map.of("error", "Sync payload is invalid.")); }
    }
    private static boolean isPublicPath(String path) {
        return path.equals("/") || path.equals("/login.html") || path.equals("/signup.html")
                || path.equals("/logout.html") || path.equals("/api/health")
                || path.equals("/forgot-password.html") || path.startsWith("/api/auth/")
                || path.startsWith("/assets/");
    }
    private static boolean isMutation(String method) {
        return method.equals("POST") || method.equals("PUT") || method.equals("PATCH") || method.equals("DELETE");
    }
    private static Account account(Context ctx) {
        return ctx.attribute("account");
    }
    private static void setSessionCookie(Context ctx, AuthService.Login login) {
        long maxAge = Math.max(0, (login.expiresAt() - System.currentTimeMillis()) / 1000);
        String secure = ctx.scheme().equalsIgnoreCase("https") ? "; Secure" : "";
        ctx.header("Set-Cookie", "lumen_session=" + login.token()
                + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=" + maxAge + secure);
    }
    private void staticFile(Context ctx, String name) throws IOException {
        if (name.contains("..") || name.startsWith("/")) { ctx.status(400); return; }
        try (InputStream in = ApiServer.class.getResourceAsStream("/web/" + name)) {
            if (in == null) { ctx.status(404).result("Not found"); return; }
            if (name.endsWith(".css")) ctx.contentType("text/css"); else if (name.endsWith(".js")) ctx.contentType("text/javascript"); else ctx.contentType("text/html; charset=utf-8");
            ctx.result(in.readAllBytes());
        }
    }
    private void json(Context ctx, Object value) throws IOException { ctx.contentType("application/json").result(Json.MAPPER.writeValueAsString(value)); }
    @Override public void close() { app.stop(); }
}
