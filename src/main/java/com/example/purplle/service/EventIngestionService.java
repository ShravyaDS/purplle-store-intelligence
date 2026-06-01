package com.example.purplle.service;

import com.example.purplle.dto.BoundingBox;
import com.example.purplle.dto.StoreEventRequest;
import com.example.purplle.entity.StoreEvent;
import com.example.purplle.repository.StoreEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class EventIngestionService {
    private final StoreEventRepository repository;
    private final ObjectMapper objectMapper;

    public EventIngestionService(StoreEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public StoreEvent ingest(StoreEventRequest request) {
        String eventId = request.getEventId() == null || request.getEventId().isBlank()
                ? UUID.randomUUID().toString()
                : request.getEventId();

        return repository.findByEventId(eventId).orElseGet(() -> repository.save(toEntity(eventId, request)));
    }

    private StoreEvent toEntity(String eventId, StoreEventRequest request) {
        StoreEvent event = new StoreEvent();
        event.setEventId(eventId);
        event.setStoreId(request.getStoreId());
        event.setCameraId(request.getCameraId());
        event.setTrackId(request.getTrackId());
        event.setEventType(request.getEventType());
        event.setZoneName(request.getZoneName() == null || request.getZoneName().isBlank() ? "ENTRY_EXIT" : request.getZoneName());
        event.setEventTimestamp(request.getTimestamp() == null ? Instant.now() : request.getTimestamp());
        event.setConfidence(request.getConfidence());
        event.setDwellSeconds(request.getDwellSeconds());
        event.setQueueLength(request.getQueueLength() == null ? intFromMetadata(request, "queue_depth") : request.getQueueLength());
        event.setStaff(Boolean.TRUE.equals(request.getStaff()));
        event.setSessionSeq(request.getSessionSeq() == null ? intFromMetadata(request, "session_seq") : request.getSessionSeq());

        BoundingBox box = request.getBoundingBox();
        if (box != null) {
            event.setBboxX(box.getX());
            event.setBboxY(box.getY());
            event.setBboxWidth(box.getWidth());
            event.setBboxHeight(box.getHeight());
        }

        if (request.getMetadata() != null && !request.getMetadata().isEmpty()) {
            try {
                event.setMetadataJson(objectMapper.writeValueAsString(request.getMetadata()));
            } catch (JsonProcessingException ex) {
                event.setMetadataJson("{\"metadata_error\":\"unserializable\"}");
            }
        }
        return event;
    }

    private Integer intFromMetadata(StoreEventRequest request, String key) {
        if (request.getMetadata() == null || !request.getMetadata().containsKey(key)) {
            return null;
        }
        Object value = request.getMetadata().get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
