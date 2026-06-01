package com.example.purplle.controller;

import com.example.purplle.dto.StoreEventRequest;
import com.example.purplle.dto.StoreEventResponse;
import com.example.purplle.dto.TelemetryRequest;
import com.example.purplle.model.EventType;
import com.example.purplle.service.EventIngestionService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/telemetry")
public class TelemetryController {
    private final EventIngestionService ingestionService;

    public TelemetryController(EventIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping("/event")
    public ResponseEntity<StoreEventResponse> receiveEvent(@RequestBody TelemetryRequest request) {
        StoreEventRequest eventRequest = new StoreEventRequest();
        eventRequest.setStoreId(request.getStoreId() == null ? "demo-store" : request.getStoreId());
        eventRequest.setCameraId(request.getCameraId() == null ? "legacy-camera" : request.getCameraId());
        eventRequest.setTrackId(request.getTrackId());
        eventRequest.setEventType(parseEventType(request.getEventType()));
        eventRequest.setZoneName(request.getZoneName());

        return ResponseEntity.accepted().body(StoreEventResponse.from(ingestionService.ingest(eventRequest)));
    }

    private EventType parseEventType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            return EventType.PERSON_DETECTED;
        }
        try {
            return EventType.valueOf(rawType.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return EventType.ANOMALY;
        }
    }
}
