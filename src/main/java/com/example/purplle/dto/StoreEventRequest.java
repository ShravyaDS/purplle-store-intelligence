package com.example.purplle.dto;

import com.example.purplle.model.EventType;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;
import java.util.Map;

public class StoreEventRequest {
    @JsonAlias("event_id")
    private String eventId;

    @NotBlank
    @JsonAlias("store_id")
    private String storeId;

    @NotBlank
    @JsonAlias("camera_id")
    private String cameraId;

    @NotBlank
    @JsonAlias({"visitor_id", "track_id"})
    private String trackId;

    @NotNull
    @JsonAlias("event_type")
    private EventType eventType;

    @JsonAlias({"zone_id", "zone_name"})
    private String zoneName;

    private Instant timestamp;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double confidence;

    @PositiveOrZero
    @JsonAlias("dwell_seconds")
    private Integer dwellSeconds;

    @PositiveOrZero
    @JsonAlias("queue_length")
    private Integer queueLength;

    @Valid
    @JsonAlias("bounding_box")
    private BoundingBox boundingBox;

    @JsonAlias("is_staff")
    private Boolean staff = false;

    @PositiveOrZero
    @JsonAlias("dwell_ms")
    private Long dwellMs;

    @PositiveOrZero
    @JsonAlias("session_seq")
    private Integer sessionSeq;

    private Map<String, Object> metadata;

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getStoreId() {
        return storeId;
    }

    public void setStoreId(String storeId) {
        this.storeId = storeId;
    }

    public String getCameraId() {
        return cameraId;
    }

    public void setCameraId(String cameraId) {
        this.cameraId = cameraId;
    }

    public String getTrackId() {
        return trackId;
    }

    public void setTrackId(String trackId) {
        this.trackId = trackId;
    }

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }

    public String getZoneName() {
        return zoneName;
    }

    public void setZoneName(String zoneName) {
        this.zoneName = zoneName;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public Integer getDwellSeconds() {
        return dwellSeconds;
    }

    public void setDwellSeconds(Integer dwellSeconds) {
        this.dwellSeconds = dwellSeconds;
    }

    public Long getDwellMs() {
        return dwellMs;
    }

    public void setDwellMs(Long dwellMs) {
        this.dwellMs = dwellMs;
        if (dwellMs != null) {
            this.dwellSeconds = Math.toIntExact(Math.max(0L, dwellMs / 1000L));
        }
    }

    public Integer getQueueLength() {
        return queueLength;
    }

    public void setQueueLength(Integer queueLength) {
        this.queueLength = queueLength;
    }

    public BoundingBox getBoundingBox() {
        return boundingBox;
    }

    public void setBoundingBox(BoundingBox boundingBox) {
        this.boundingBox = boundingBox;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public Boolean getStaff() {
        return staff;
    }

    public void setStaff(Boolean staff) {
        this.staff = staff;
    }

    public Integer getSessionSeq() {
        return sessionSeq;
    }

    public void setSessionSeq(Integer sessionSeq) {
        this.sessionSeq = sessionSeq;
    }
}
