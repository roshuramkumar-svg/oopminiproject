package com.lumen.analytics;
import java.util.LinkedHashMap;
import java.util.Map;
public class LifeBalanceEngine {
    public Map<String, Double> score(Map<String, Double> activity) {
        Map<String, Double> result = new LinkedHashMap<>();
        for (String area : new String[]{"Health","Career","Finance","Relationships","Growth","Fun","Environment","Rest"}) result.put(area, Math.max(0, Math.min(10, activity.getOrDefault(area, 0.0))));
        return result;
    }
    public String nudge(Map<String, Double> scores) { return scores.entrySet().stream().min(Map.Entry.comparingByValue()).map(e -> "A small moment for " + e.getKey().toLowerCase() + " might feel good this week.").orElse("Keep making room for what matters."); }
}
