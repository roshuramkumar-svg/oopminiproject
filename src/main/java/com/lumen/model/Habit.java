package com.lumen.model;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
public class Habit extends PlannerItem implements Trackable {
    private Set<LocalDate> checkIns = new HashSet<>();
    private int streakFreezeDays;
    public Habit() {}
    public Habit(String title) { super(title); }
    public Set<LocalDate> getCheckIns() { return checkIns; }
    public void setCheckIns(Set<LocalDate> value) { checkIns = value == null ? new HashSet<>() : value; }
    public int getStreakFreezeDays() { return streakFreezeDays; }
    public void setStreakFreezeDays(int value) { streakFreezeDays = value; }
    public int currentStreak() {
        int count = 0;
        LocalDate day = LocalDate.now();
        if (!checkIns.contains(day)) day = day.minusDays(1);
        while (checkIns.contains(day)) { count++; day = day.minusDays(1); }
        return count;
    }
    public int longestStreak() {
        int best = 0, run = 0;
        for (LocalDate day : checkIns.stream().sorted().toList()) { run = checkIns.contains(day.minusDays(1)) ? run + 1 : 1; best = Math.max(best, run); }
        return best;
    }
    @Override public double progress() { return Math.min(1, currentStreak() / 7.0); }
    @Override public String exportType() { return "habit"; }
}
