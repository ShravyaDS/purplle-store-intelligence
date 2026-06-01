package com.example.purplle.dto;

public record ZoneAnalyticsResponse(
        String zoneName,
        long totalEvents,
        long uniqueVisitors,
        double averageDwellSeconds,
        int maxQueueLength
) {
}
