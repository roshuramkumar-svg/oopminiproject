package com.lumen.model;
import java.time.LocalDate;
public class HealthEntry extends PlannerItem {
    private LocalDate date = LocalDate.now();
    private double sleepHours, waterLitres;
    private int mood;
    private String workout = "";
    public HealthEntry() {}
    public HealthEntry(String title) { super(title); }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate value) { date = value; }
    public double getSleepHours() { return sleepHours; }
    public void setSleepHours(double value) { sleepHours = value; }
    public double getWaterLitres() { return waterLitres; }
    public void setWaterLitres(double value) { waterLitres = value; }
    public int getMood() { return mood; }
    public void setMood(int value) { mood = value; }
    public String getWorkout() { return workout; }
    public void setWorkout(String value) { workout = value; }
    @Override public String exportType() { return "health"; }
}
