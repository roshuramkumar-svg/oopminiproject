package com.lumen.nlp;
import com.lumen.exception.ParseException;
import com.lumen.model.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public class NaturalLanguageParser {
    private static final Pattern MONEY = Pattern.compile("(?i)spent\\s+([0-9]+(?:\\.[0-9]{1,2})?)\\s+on\\s+(.+)");
    private static final Pattern SLEEP = Pattern.compile("(?i)slept\\s+([0-9]+(?:\\.[0-9]+)?)\\s+hours?");
    private static final Pattern TIME = Pattern.compile("(?i)\\b(1[0-2]|0?[1-9])(?::([0-5][0-9]))?\\s*(am|pm)\\b");
    private static final Pattern PRIORITY = Pattern.compile("(?i)\\b(low|medium|med|high|urgent)\\s+priority\\b");
    public CaptureResult parse(String input) throws ParseException {
        if (input == null || input.isBlank()) throw new ParseException("Say or type something you would like to capture.");
        String text = input.trim(); Matcher money = MONEY.matcher(text);
        if (money.matches()) {
            Expense item = new Expense(money.group(2).trim(), new BigDecimal(money.group(1))); item.setCategory(money.group(2).trim());
            return new CaptureResult("expense", item, "Expense of " + money.group(1) + " for " + money.group(2).trim());
        }
        Matcher sleep = SLEEP.matcher(text);
        if (sleep.matches()) {
            HealthEntry item = new HealthEntry("Sleep"); item.setSleepHours(Double.parseDouble(sleep.group(1)));
            return new CaptureResult("health", item, "Sleep entry: " + sleep.group(1) + " hours");
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.startsWith("remind me to ") || lower.startsWith("todo ") || lower.startsWith("task ")) {
            String title = lower.startsWith("remind me to ") ? text.substring(13).trim() : text.substring(text.indexOf(' ') + 1).trim();
            Task task = new Task(title);
            Matcher priority = PRIORITY.matcher(title);
            if (priority.find()) { task.setPriority(switch (priority.group(1).toLowerCase(Locale.ROOT)) { case "low" -> Priority.LOW; case "medium", "med" -> Priority.MEDIUM; case "urgent" -> Priority.URGENT; default -> Priority.HIGH; }); title = priority.replaceAll("").replaceAll("[, ]+$", "").trim(); task.setTitle(title); }
            LocalDate day = LocalDate.now();
            if (lower.contains("tomorrow")) { day = day.plusDays(1); title = title.replaceAll("(?i)\\btomorrow\\b", "").trim(); }
            Matcher time = TIME.matcher(title);
            if (time.find()) {
                int hour = Integer.parseInt(time.group(1)) % 12 + (time.group(3).equalsIgnoreCase("pm") ? 12 : 0);
                int minute = time.group(2) == null ? 0 : Integer.parseInt(time.group(2));
                task.setRemindAt(LocalDateTime.of(day, LocalTime.of(hour, minute)));
                title = time.replaceAll("").trim();
            }
            title = title.replaceAll("(?i)\\b(tomorrow|today)\\b", "").replaceAll("(?i)\\bat\\s*$", "").replaceAll("[, ]+$", "").trim();
            if (!title.isBlank()) task.setTitle(title);
            if (lower.contains("tomorrow") || task.getRemindAt() != null) task.setDueDate(day);
            return new CaptureResult("task", task, "Task: " + task.getTitle() + (task.getDueDate() == null ? "" : " ? " + task.getDueDate()) + " ? " + task.getPriority().name().toLowerCase(Locale.ROOT));
        }
        if (lower.startsWith("drink water") || lower.startsWith("practice ") || lower.startsWith("do ")) {
            Habit habit = new Habit(text);
            return new CaptureResult("habit", habit, "Habit: " + text);
        }
        throw new ParseException("I couldn't recognize that yet. Try a task, expense, sleep entry, or habit.");
    }
}
