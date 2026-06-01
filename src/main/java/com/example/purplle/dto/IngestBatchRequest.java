package com.example.purplle.dto;

import java.util.ArrayList;
import java.util.List;

public class IngestBatchRequest {
    private List<StoreEventRequest> events = new ArrayList<>();

    public List<StoreEventRequest> getEvents() {
        return events;
    }

    public void setEvents(List<StoreEventRequest> events) {
        this.events = events;
    }
}
