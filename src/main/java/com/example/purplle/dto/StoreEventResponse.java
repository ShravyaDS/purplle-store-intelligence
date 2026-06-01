package com.example.purplle.dto;

import com.example.purplle.entity.StoreEvent;
import com.example.purplle.model.EventType;
import java.time.Instant;

public record StoreEventResponse(
        String eventId,
        String storeId,
        String cameraId,
        String trackId,
        EventType eventType,
        String zoneName,
        Instant timestamp,
        Double confidence,
        Integer dwellSeconds,
        Integer queueLength
) {
    public static StoreEventResponse from(StoreEvent event) {
        return new StoreEventResponse(
                event.getEventId(),
                event.getStoreId(),
                event.getCameraId(),
                event.getTrackId(),
                event.getEventType(),
                event.getZoneName(),
                event.getEventTimestamp(),
                event.getConfidence(),
                event.getDwellSeconds(),
                event.getQueueLength()
        );
    }
}
