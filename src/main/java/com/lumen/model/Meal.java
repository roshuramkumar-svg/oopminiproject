package com.lumen.model;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
public class Meal extends PlannerItem {
    private LocalDate date = LocalDate.now();
    private String mealType = "Dinner";
    private boolean plantBased;
    private double ecoScore;
    private List<String> ingredients = new ArrayList<>();
    public Meal() {}
    public Meal(String title) { super(title); }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate value) { date = value; }
    public String getMealType() { return mealType; }
    public void setMealType(String value) { mealType = value; }
    public boolean isPlantBased() { return plantBased; }
    public void setPlantBased(boolean value) { plantBased = value; }
    public double getEcoScore() { return ecoScore; }
    public void setEcoScore(double value) { ecoScore = value; }
    public List<String> getIngredients() { return ingredients; }
    public void setIngredients(List<String> value) { ingredients = value == null ? new ArrayList<>() : value; }
    @Override public String exportType() { return "meal"; }
}
