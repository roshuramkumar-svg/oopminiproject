package com.lumen.service;

import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.dao.ProgressDao;
import com.lumen.model.Goal;
import com.lumen.model.Habit;
import com.lumen.model.Meal;
import com.lumen.model.Note;
import com.lumen.model.PlannerItem;
import com.lumen.model.Task;

import java.util.List;
import java.util.Map;

public final class GamificationService {
    public record BoosterCard(String id, String title, String prompt, int minutes, int usesToday) {}
    public record BadgeCard(String id, String title, String description, boolean earned,
                            String earnedAt, int progress, int target) {}

    private record BoosterDefinition(String id, String title, String prompt, int minutes) {}
    private record BadgeDefinition(String id, String title, String description, int progress, int target) {}

    private static final List<BoosterDefinition> BOOSTERS = List.of(
            new BoosterDefinition("breathe", "Take a breathing pause", "Unclench your jaw. Take five slow breaths, with a longer exhale.", 2),
            new BoosterDefinition("stretch", "Reset your shoulders", "Stand, stretch gently, and let your eyes rest away from a screen.", 3),
            new BoosterDefinition("water", "Take a water break", "Pour a glass of water and enjoy a small pause before the next thing.", 2),
            new BoosterDefinition("fresh-air", "Step into fresh air", "Spend a few minutes outside or by an open window, without needing to achieve anything.", 5)
    );

    private final JdbcPlannerItemDao items;
    private final ProgressDao progress;

    public GamificationService(JdbcPlannerItemDao items, ProgressDao progress) {
        this.items = items;
        this.progress = progress;
    }

    public List<BoosterCard> boosters(String accountId) {
        return BOOSTERS.stream()
                .map(booster -> new BoosterCard(booster.id(), booster.title(), booster.prompt(),
                        booster.minutes(), progress.boosterUsesToday(accountId, booster.id())))
                .toList();
    }

    public void useBooster(String accountId, String boosterId) {
        if (BOOSTERS.stream().noneMatch(booster -> booster.id().equals(boosterId))) {
            throw new IllegalArgumentException("That booster is not available.");
        }
        progress.recordBoosterUse(accountId, boosterId);
    }

    public List<BadgeCard> badges(String accountId) {
        List<PlannerItem> ownedItems = items.findAll(accountId);
        int completedTasks = (int) ownedItems.stream().filter(Task.class::isInstance)
                .map(Task.class::cast).filter(Task::isCompleted).count();
        int habitCheckIns = ownedItems.stream().filter(Habit.class::isInstance).map(Habit.class::cast)
                .mapToInt(habit -> habit.getCheckIns().size()).sum();
        int bestStreak = ownedItems.stream().filter(Habit.class::isInstance).map(Habit.class::cast)
                .mapToInt(Habit::longestStreak).max().orElse(0);
        int journalEntries = (int) ownedItems.stream().filter(Note.class::isInstance).count();
        int plannedMeals = (int) ownedItems.stream().filter(Meal.class::isInstance).count();
        int goalCount = (int) ownedItems.stream().filter(Goal.class::isInstance).count();
        int boosterUses = BOOSTERS.stream().mapToInt(item -> totalBoosterUses(accountId, item.id())).sum();

        List<BadgeDefinition> definitions = List.of(
                new BadgeDefinition("first-finish", "One small win", "Complete your first task.", completedTasks, 1),
                new BadgeDefinition("steady-doer", "Steady doer", "Complete ten planner tasks.", completedTasks, 10),
                new BadgeDefinition("habit-beginner", "A rhythm begins", "Check in to a habit for the first time.", habitCheckIns, 1),
                new BadgeDefinition("week-of-care", "A week of care", "Build a seven-day habit streak.", bestStreak, 7),
                new BadgeDefinition("journal-pages", "Pages of reflection", "Save five journal entries.", journalEntries, 5),
                new BadgeDefinition("meal-planner", "Nourishment planned", "Plan five meals.", plannedMeals, 5),
                new BadgeDefinition("goal-setter", "Make room for a goal", "Create your first goal.", goalCount, 1),
                new BadgeDefinition("booster-breaks", "Pause, then begin", "Use five wellbeing boosters.", boosterUses, 5)
        );

        definitions.stream().filter(definition -> definition.progress() >= definition.target())
                .forEach(definition -> progress.awardBadge(accountId, definition.id()));
        Map<String, String> earned = progress.earnedBadges(accountId);
        return definitions.stream().map(definition -> new BadgeCard(definition.id(), definition.title(),
                definition.description(), earned.containsKey(definition.id()), earned.get(definition.id()),
                Math.min(definition.progress(), definition.target()), definition.target())).toList();
    }

    private int totalBoosterUses(String accountId, String boosterId) {
        return progress.totalBoosterUses(accountId, boosterId);
    }
}
