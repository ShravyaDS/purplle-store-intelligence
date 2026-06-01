package com.example.purplle.dto;

public class TelemetryRequest {

    private String trackId;
    private String eventType;
    private String zoneName;
    private String storeId;
    private String cameraId;

    // Default no-arg constructor required for JSON deserialization
    public TelemetryRequest() {
    }

    // Constructor with all fields
    public TelemetryRequest(String trackId, String eventType, String zoneName) {
        this.trackId = trackId;
        this.eventType = eventType;
        this.zoneName = zoneName;
    }

    public String getTrackId() {
        return trackId;
    }

    public void setTrackId(String trackId) {
        this.trackId = trackId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getZoneName() {
        return zoneName;
    }

    public void setZoneName(String zoneName) {
        this.zoneName = zoneName;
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
}
