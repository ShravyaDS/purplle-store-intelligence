package com.example.purplle.entity;

import com.example.purplle.model.EventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(
        name = "store_events",
        indexes = {
                @Index(name = "idx_store_events_store_time", columnList = "storeId, eventTimestamp"),
                @Index(name = "idx_store_events_zone_time", columnList = "zoneName, eventTimestamp"),
                @Index(name = "idx_store_events_track", columnList = "trackId")
        }
)
public class StoreEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private String storeId;

    @Column(nullable = false)
    private String cameraId;

    @Column(nullable = false)
    private String trackId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventType eventType;

    @Column(nullable = false)
    private String zoneName;

    @Column(nullable = false)
    private Instant eventTimestamp;

    private Double confidence;
    private Integer dwellSeconds;
    private Integer queueLength;
    private Double bboxX;
    private Double bboxY;
    private Double bboxWidth;
    private Double bboxHeight;
    private Boolean staff = false;
    private Integer sessionSeq;

    @Column(length = 2000)
    private String metadataJson;

    public Long getId() {
        return id;
    }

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

    public Instant getEventTimestamp() {
        return eventTimestamp;
    }

    public void setEventTimestamp(Instant eventTimestamp) {
        this.eventTimestamp = eventTimestamp;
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

    public Integer getQueueLength() {
        return queueLength;
    }

    public void setQueueLength(Integer queueLength) {
        this.queueLength = queueLength;
    }

    public Double getBboxX() {
        return bboxX;
    }

    public void setBboxX(Double bboxX) {
        this.bboxX = bboxX;
    }

    public Double getBboxY() {
        return bboxY;
    }

    public void setBboxY(Double bboxY) {
        this.bboxY = bboxY;
    }

    public Double getBboxWidth() {
        return bboxWidth;
    }

    public void setBboxWidth(Double bboxWidth) {
        this.bboxWidth = bboxWidth;
    }

    public Double getBboxHeight() {
        return bboxHeight;
    }

    public void setBboxHeight(Double bboxHeight) {
        this.bboxHeight = bboxHeight;
    }

    public String getMetadataJson() {
        return metadataJson;
    }

    public void setMetadataJson(String metadataJson) {
        this.metadataJson = metadataJson;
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
