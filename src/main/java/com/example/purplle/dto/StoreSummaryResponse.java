package com.example.purplle.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record StoreSummaryResponse(
        String storeId,
        Instant from,
        Instant to,
        long totalEvents,
        long uniqueVisitors,
        Map<String, Long> eventsByType,
        List<ZoneAnalyticsResponse> zones
) {
}
