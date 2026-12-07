package com.futuredrivers.config;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

@ApplicationScoped
public class MetricsConfig {

    private final Map<String, LongAdder> counters = new ConcurrentHashMap<>();

    public void increment(String metricName) {
        if (metricName == null || metricName.isBlank()) {
            return;
        }
        counters.computeIfAbsent(metricName.trim(), k -> new LongAdder()).increment();
    }

    public long getCount(String metricName) {
        if (metricName == null || metricName.isBlank()) {
            return 0L;
        }
        LongAdder adder = counters.get(metricName.trim());
        return adder != null ? adder.sum() : 0L;
    }

    public String renderPrometheusFormat() {
        StringBuilder sb = new StringBuilder();
        counters.forEach((name, adder) -> {
            String safeName = sanitizeMetricName(name);
            sb.append("# TYPE ").append(safeName).append(" counter\n");
            sb.append(safeName).append(" ").append(adder.sum()).append("\n");
        });
        return sb.toString();
    }

    private String sanitizeMetricName(String raw) {
        String normalized = raw.replaceAll("[^a-zA-Z0-9_:]", "_");
        if (normalized.isEmpty() || Character.isDigit(normalized.charAt(0))) {
            return "fd_" + normalized;
        }
        return normalized;
    }
}