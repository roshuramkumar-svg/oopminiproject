package com.lumen.service;
import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.model.*;
import java.time.LocalDate;
import java.util.List;
public final class SeedData {
    private SeedData() {}
    public static void seedIfEmpty(JdbcPlannerItemDao dao) {
        if (dao.hasAnyItems()) return;
        Task task = new Task("Plan a slower week"); task.setPriority(Priority.HIGH); task.setDueDate(LocalDate.now()); task.setTags(java.util.Set.of("mindful", "planning"));
        task.setSubtasks(List.of(new Subtask("Choose three priorities"), new Subtask("Leave room to rest")));
        dao.save(task);
        Habit habit = new Habit("Take a short walk"); habit.setCheckIns(java.util.Set.of(LocalDate.now().minusDays(1), LocalDate.now().minusDays(2), LocalDate.now().minusDays(3))); dao.save(habit);
        Note note = new Note("A little reflection"); note.setMarkdown("What felt good today?\n\nGive yourself credit for showing up."); note.setMood("calm"); dao.save(note);
        Goal goal = new Goal("Make space for what matters"); goal.setManualProgress(.35); goal.setMilestones(List.of("Set a gentle routine", "Protect an evening for rest")); dao.save(goal);
    }
}
