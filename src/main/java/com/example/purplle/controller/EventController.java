package com.example.purplle.controller;

import com.example.purplle.dto.StoreEventRequest;
import com.example.purplle.dto.StoreEventResponse;
import com.example.purplle.entity.StoreEvent;
import com.example.purplle.service.AnalyticsService;
import com.example.purplle.service.EventIngestionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {
    private final EventIngestionService ingestionService;
    private final AnalyticsService analyticsService;

    public EventController(EventIngestionService ingestionService, AnalyticsService analyticsService) {
        this.ingestionService = ingestionService;
        this.analyticsService = analyticsService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public StoreEventResponse ingest(@Valid @RequestBody StoreEventRequest request) {
        StoreEvent event = ingestionService.ingest(request);
        return StoreEventResponse.from(event);
    }

    @GetMapping("/stores/{storeId}/recent")
    public List<StoreEventResponse> recent(@PathVariable String storeId) {
        return analyticsService.recentEvents(storeId)
                .stream()
                .map(StoreEventResponse::from)
                .toList();
    }
}
