package com.example.purplle.controller;

import com.example.purplle.dto.AnomalyResponse;
import com.example.purplle.dto.FunnelResponse;
import com.example.purplle.dto.HeatmapResponse;
import com.example.purplle.dto.IngestBatchRequest;
import com.example.purplle.dto.IngestResultResponse;
import com.example.purplle.dto.StoreEventRequest;
import com.example.purplle.dto.StoreHealthResponse;
import com.example.purplle.dto.StoreMetricsResponse;
import com.example.purplle.repository.StoreEventRepository;
import com.example.purplle.service.AnalyticsService;
import com.example.purplle.service.EventIngestionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChallengeApiController {
    private static final int MAX_BATCH_SIZE = 500;

    private final EventIngestionService ingestionService;
    private final AnalyticsService analyticsService;
    private final StoreEventRepository repository;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public ChallengeApiController(
            EventIngestionService ingestionService,
            AnalyticsService analyticsService,
            StoreEventRepository repository,
            ObjectMapper objectMapper,
            Validator validator
    ) {
        this.ingestionService = ingestionService;
        this.analyticsService = analyticsService;
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping("/events/ingest")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public IngestResultResponse ingest(@RequestBody JsonNode payload) {
        List<StoreEventRequest> events = parseEvents(payload);
        List<String> errors = new ArrayList<>();
        int accepted = 0;
        int duplicates = 0;
        int rejected = 0;

        if (events.size() > MAX_BATCH_SIZE) {
            return new IngestResultResponse(events.size(), 0, 0, events.size(), List.of("Batch size must be <= 500"));
        }

        for (int i = 0; i < events.size(); i++) {
            StoreEventRequest event = events.get(i);
            Set<ConstraintViolation<StoreEventRequest>> violations = validator.validate(event);
            if (!violations.isEmpty()) {
                rejected++;
                errors.add("events[" + i + "]: " + violations.iterator().next().getPropertyPath() + " " + violations.iterator().next().getMessage());
                continue;
            }

            boolean alreadyExists = event.getEventId() != null && repository.findByEventId(event.getEventId()).isPresent();
            ingestionService.ingest(event);
            if (alreadyExists) {
                duplicates++;
            } else {
                accepted++;
            }
        }

        return new IngestResultResponse(events.size(), accepted, duplicates, rejected, errors);
    }

    @GetMapping({"/stores/{storeId}/metrics", "/Metrics"})
    public StoreMetricsResponse metrics(
            @PathVariable(required = false) String storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        String resolvedStore = storeId == null ? "ST1008" : storeId;
        return analyticsService.metrics(resolvedStore, fromOrDefault(from), toOrDefault(to));
    }

    @GetMapping("/stores/{storeId}/funnel")
    public FunnelResponse funnel(
            @PathVariable String storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return analyticsService.funnel(storeId, fromOrDefault(from), toOrDefault(to));
    }

    @GetMapping("/stores/{storeId}/heatmap")
    public HeatmapResponse heatmap(
            @PathVariable String storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return analyticsService.heatmap(storeId, fromOrDefault(from), toOrDefault(to));
    }

    @GetMapping("/stores/{storeId}/anomalies")
    public List<AnomalyResponse> anomalies(
            @PathVariable String storeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return analyticsService.detectAnomalies(storeId, fromOrDefault(from), toOrDefault(to));
    }

    @GetMapping("/health")
    public StoreHealthResponse health() {
        return analyticsService.health();
    }

    private List<StoreEventRequest> parseEvents(JsonNode payload) {
        if (payload == null || payload.isNull()) {
            return List.of();
        }
        if (payload.isArray()) {
            return objectMapper.convertValue(
                    payload,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, StoreEventRequest.class)
            );
        }
        if (payload.has("events")) {
            return objectMapper.convertValue(payload, IngestBatchRequest.class).getEvents();
        }
        return List.of(objectMapper.convertValue(payload, StoreEventRequest.class));
    }

    private Instant fromOrDefault(Instant from) {
        return from == null ? analyticsService.defaultFrom() : from;
    }

    private Instant toOrDefault(Instant to) {
        return to == null ? analyticsService.defaultTo() : to;
    }
}
