package com.lumen.model;
import java.math.BigDecimal;
public class Expense extends PlannerItem {
    private BigDecimal amount = BigDecimal.ZERO;
    private String category = "Other";
    private boolean income;
    private boolean recurring;
    private String recurrence="MONTHLY";
    private double ecoScore;
    public Expense() {}
    public Expense(String title, BigDecimal amount) { super(title); this.amount = amount; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal value) { amount = value; }
    public String getCategory() { return category; }
    public void setCategory(String value) { category = value; }
    public boolean isIncome() { return income; }
    public void setIncome(boolean value) { income = value; }
    public boolean isRecurring() { return recurring; }
    public void setRecurring(boolean value) { recurring = value; }
    public String getRecurrence() { return recurrence; }
    public void setRecurrence(String value) { recurrence = value; }
    public double getEcoScore() { return ecoScore; }
    public void setEcoScore(double value) { ecoScore = value; }
    @Override public String exportType() { return "expense"; }
}
