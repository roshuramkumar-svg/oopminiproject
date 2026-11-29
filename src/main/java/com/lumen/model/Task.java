package com.lumen.model;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
public class Task extends PlannerItem implements Trackable, Searchable, Reminder {
    private Priority priority = Priority.MEDIUM;
    private LocalDate dueDate;
    private boolean completed;
    private LocalDateTime completedAt;
    private Set<String> tags = new LinkedHashSet<>();
    private List<Subtask> subtasks = new ArrayList<>();
    private LocalDateTime remindAt;
    public Task() {}
    public Task(String title) { super(title); }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; touch(); }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; touch(); }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) {
        this.completed = completed;
        this.completedAt = completed ? (completedAt == null ? LocalDateTime.now() : completedAt) : null;
        touch();
    }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public Set<String> getTags() { return tags; }
    public void setTags(Set<String> tags) { this.tags = tags == null ? new LinkedHashSet<>() : tags; }
    public List<Subtask> getSubtasks() { return subtasks; }
    public void setSubtasks(List<Subtask> subtasks) { this.subtasks = subtasks == null ? new ArrayList<>() : subtasks; }
    public LocalDateTime getRemindAt() { return remindAt; }
    public void setRemindAt(LocalDateTime remindAt) { this.remindAt = remindAt; }
    @Override public Optional<LocalDateTime> reminderAt() { return Optional.ofNullable(remindAt); }
    @Override public double progress() { return subtasks.isEmpty() ? (completed ? 1 : 0) : subtasks.stream().mapToDouble(Subtask::progress).average().orElse(0); }
    @Override public boolean matches(String query) {
        String q = query == null ? "" : query.toLowerCase();
        return getTitle().toLowerCase().contains(q) || tags.stream().anyMatch(t -> t.toLowerCase().contains(q));
    }
    @Override public String exportType() { return "task"; }
}
