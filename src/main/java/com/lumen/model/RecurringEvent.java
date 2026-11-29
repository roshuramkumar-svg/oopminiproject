package com.lumen.model;
public class RecurringEvent extends Event {
    private String recurrenceRule = "FREQ=WEEKLY";
    public RecurringEvent() {}
    public String getRecurrenceRule() { return recurrenceRule; }
    public void setRecurrenceRule(String recurrenceRule) { this.recurrenceRule = recurrenceRule; }
    @Override public String exportType() { return "recurring-event"; }
}
