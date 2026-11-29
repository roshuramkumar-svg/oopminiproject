package com.lumen.analytics;
import com.lumen.model.Expense;
import com.lumen.model.Meal;
import com.lumen.model.Task;
import com.lumen.model.HealthEntry;
import java.util.List;
import java.time.LocalDate;
public class SustainabilityEngine {
    public record EcoSummary(long plantBasedMeals, double estimatedKgSaved, double purchaseScore, String suggestion) {}
    public record Pace(double risk, String level, String message) {}
    public EcoSummary ecoSummary(List<Meal> meals, List<Expense> purchases) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);
        long plant = meals.stream().filter(Meal::isPlantBased).filter(m -> m.getDate() != null && !m.getDate().isBefore(weekStart) && !m.getDate().isAfter(today)).count();
        double saved = plant * 0.8;
        double score = purchases.stream().filter(p -> p.getUpdatedAt().toLocalDate().isAfter(weekStart)).mapToDouble(Expense::getEcoScore).sum();
        return new EcoSummary(plant, saved, score, plant < 3 ? "Try adding one more plant-based dinner this week." : "Your meals are making room for lighter choices.");
    }
    public Pace sustainablePace(List<Task> tasks, List<HealthEntry> health, int restDays) {
        double avgSleep = health.stream().filter(h -> h.getSleepHours() > 0).mapToDouble(HealthEntry::getSleepHours).average().orElse(7);
        double workload = Math.min(1, tasks.stream().filter(t -> !t.isCompleted()).count() / 15.0);
        double sleepRisk = Math.max(0, Math.min(1, (7 - avgSleep) / 4));
        double risk = Math.min(1, workload * .55 + sleepRisk * .35 + (restDays == 0 ? .2 : 0));
        String level = risk >= .65 ? "high" : risk >= .35 ? "moderate" : "gentle";
        return new Pace(risk, level, risk >= .65 ? "Your plan looks full. Consider moving one thing and protecting a rest window." : "Your pace has some breathing room.");
    }
}
