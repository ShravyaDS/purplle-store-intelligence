package com.example.purplle.dto;

import com.example.purplle.model.AnomalySeverity;
import java.time.Instant;

public record AnomalyResponse(
        String anomalyType,
        AnomalySeverity severity,
        String storeId,
        String zoneName,
        String message,
        double score,
        Instant detectedAt,
        String suggestedAction
) {
    public AnomalyResponse(
            String anomalyType,
            AnomalySeverity severity,
            String storeId,
            String zoneName,
            String message,
            double score,
            Instant detectedAt
    ) {
        this(anomalyType, severity, storeId, zoneName, message, score, detectedAt, inferSuggestedAction(anomalyType));
    }

    private static String inferSuggestedAction(String anomalyType) {
        return switch (anomalyType) {
            case "QUEUE_SPIKE" -> "Open an additional billing counter and assign floor staff to queue management.";
            case "UNUSUAL_DWELL_TIME" -> "Ask a staff member to assist customers in this zone.";
            case "ZONE_CROWDING" -> "Inspect aisle congestion and temporarily redirect customer flow.";
            case "DEAD_ZONE" -> "Verify camera coverage and check merchandising visibility.";
            default -> "Review the camera feed and store operations for this zone.";
        };
    }
}
