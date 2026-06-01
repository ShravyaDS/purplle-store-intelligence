package com.example.purplle.dto;

public record HeatmapZoneResponse(
        String zoneId,
        long visitFrequency,
        double avgDwellSeconds,
        int heatScore,
        String dataConfidence
) {
}
