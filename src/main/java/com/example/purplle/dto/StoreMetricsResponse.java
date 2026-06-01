package com.example.purplle.dto;

import java.time.Instant;
import java.util.Map;

public record StoreMetricsResponse(
        String storeId,
        Instant from,
        Instant to,
        long uniqueVisitors,
        long staffEventsExcluded,
        double conversionRate,
        Map<String, Double> avgDwellPerZoneSeconds,
        int queueDepth,
        double abandonmentRate
) {
}
