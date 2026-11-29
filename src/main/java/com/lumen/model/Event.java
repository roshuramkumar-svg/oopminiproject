package com.lumen.model;
import java.time.LocalDateTime;
import java.util.Optional;
public class Event extends PlannerItem implements Reminder {
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private LocalDateTime remindAt;
    public Event() {}
    public Event(String title, LocalDateTime startsAt, LocalDateTime endsAt) { super(title); this.startsAt = startsAt; this.endsAt = endsAt; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public void setStartsAt(LocalDateTime value) { startsAt = value; touch(); }
    public LocalDateTime getEndsAt() { return endsAt; }
    public void setEndsAt(LocalDateTime value) { endsAt = value; touch(); }
    public LocalDateTime getRemindAt() { return remindAt; }
    public void setRemindAt(LocalDateTime value) { remindAt = value; }
    @Override public Optional<LocalDateTime> reminderAt() { return Optional.ofNullable(remindAt); }
    @Override public String exportType() { return "event"; }
}
