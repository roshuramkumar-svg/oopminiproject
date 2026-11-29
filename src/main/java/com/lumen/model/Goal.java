package com.lumen.model;
import java.util.ArrayList;
import java.util.List;
public class Goal extends PlannerItem implements Trackable {
    private String horizon = "SHORT_TERM";
    private List<String> milestones = new ArrayList<>();
    private List<String> linkedItemIds = new ArrayList<>();
    private double manualProgress;
    public Goal() {}
    public Goal(String title) { super(title); }
    public String getHorizon() { return horizon; }
    public void setHorizon(String value) { horizon = value; }
    public List<String> getMilestones() { return milestones; }
    public void setMilestones(List<String> value) { milestones = value == null ? new ArrayList<>() : value; }
    public List<String> getLinkedItemIds() { return linkedItemIds; }
    public void setLinkedItemIds(List<String> value) { linkedItemIds = value == null ? new ArrayList<>() : value; }
    public double getManualProgress() { return manualProgress; }
    public void setManualProgress(double value) { manualProgress = value; }
    @Override public double progress() { return Math.max(0, Math.min(1, manualProgress)); }
    @Override public String exportType() { return "goal"; }
}
