package com.example.purplle.dto;

import java.time.Instant;
import java.util.List;

public record HeatmapResponse(
        String storeId,
        Instant from,
        Instant to,
        List<HeatmapZoneResponse> zones
) {
}
