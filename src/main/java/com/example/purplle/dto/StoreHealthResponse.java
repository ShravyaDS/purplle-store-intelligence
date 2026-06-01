package com.example.purplle.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record StoreHealthResponse(
        String status,
        Instant checkedAt,
        Map<String, Instant> lastEventTimestampByStore,
        List<String> warnings
) {
}
