package com.lumen.model;
import java.util.ArrayList;
import java.util.List;
/** Nested subtasks are recursive, so the task tree has no fixed depth limit. */
public class Subtask implements Trackable {
    private String title = "";
    private boolean completed;
    private List<Subtask> subtasks = new ArrayList<>();
    public Subtask() {}
    public Subtask(String title) { this.title = title; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
    public List<Subtask> getSubtasks() { return subtasks; }
    public void setSubtasks(List<Subtask> subtasks) { this.subtasks = subtasks == null ? new ArrayList<>() : subtasks; }
    @Override public double progress() { return subtasks.isEmpty() ? (completed ? 1 : 0) : subtasks.stream().mapToDouble(Subtask::progress).average().orElse(0); }
}
