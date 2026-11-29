package com.lumen.analytics;
import java.util.List;
import java.util.Optional;
public class CorrelationEngine {
    public record Correlation(double coefficient, int sampleSize, String confidence) {}
    public Optional<Correlation> pearson(List<Double> x, List<Double> y) {
        if (x == null || y == null || x.size() != y.size() || x.size() < 5) return Optional.empty();
        int n = x.size(); double mx = x.stream().mapToDouble(Double::doubleValue).average().orElse(0), my = y.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double covariance = 0, vx = 0, vy = 0;
        for (int i = 0; i < n; i++) { double dx = x.get(i) - mx, dy = y.get(i) - my; covariance += dx * dy; vx += dx * dx; vy += dy * dy; }
        if (vx == 0 || vy == 0) return Optional.empty();
        double r = Math.max(-1, Math.min(1, covariance / Math.sqrt(vx * vy)));
        return Optional.of(new Correlation(r, n, n >= 30 ? "higher" : n >= 10 ? "moderate" : "early"));
    }
}
