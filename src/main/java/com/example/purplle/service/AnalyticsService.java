package com.example.purplle.service;

import com.example.purplle.dto.AnomalyResponse;
import com.example.purplle.dto.FunnelResponse;
import com.example.purplle.dto.FunnelStepResponse;
import com.example.purplle.dto.HeatmapResponse;
import com.example.purplle.dto.HeatmapZoneResponse;
import com.example.purplle.dto.StoreHealthResponse;
import com.example.purplle.dto.StoreMetricsResponse;
import com.example.purplle.dto.StoreSummaryResponse;
import com.example.purplle.dto.ZoneAnalyticsResponse;
import com.example.purplle.entity.StoreEvent;
import com.example.purplle.model.AnomalySeverity;
import com.example.purplle.model.EventType;
import com.example.purplle.repository.StoreEventRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {
    private static final int QUEUE_HIGH_THRESHOLD = 8;
    private static final int DWELL_HIGH_THRESHOLD_SECONDS = 600;
    private static final int ZONE_CROWD_THRESHOLD = 20;

    private final StoreEventRepository repository;

    public AnalyticsService(StoreEventRepository repository) {
        this.repository = repository;
    }

    public StoreSummaryResponse summarize(String storeId, Instant from, Instant to) {
        List<StoreEvent> events = repository.findByStoreIdAndEventTimestampBetweenOrderByEventTimestampAsc(storeId, from, to);
        List<StoreEvent> customerEvents = events.stream().filter(this::isCustomerEvent).toList();

        Map<String, Long> eventsByType = customerEvents.stream()
                .collect(Collectors.groupingBy(event -> event.getEventType().name(), Collectors.counting()));

        List<ZoneAnalyticsResponse> zones = customerEvents.stream()
                .collect(Collectors.groupingBy(StoreEvent::getZoneName))
                .entrySet()
                .stream()
                .map(entry -> summarizeZone(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(ZoneAnalyticsResponse::zoneName))
                .toList();

        long uniqueVisitors = customerEvents.stream().map(StoreEvent::getTrackId).filter(Objects::nonNull).distinct().count();
        return new StoreSummaryResponse(storeId, from, to, customerEvents.size(), uniqueVisitors, eventsByType, zones);
    }

    public StoreMetricsResponse metrics(String storeId, Instant from, Instant to) {
        List<StoreEvent> events = repository.findByStoreIdAndEventTimestampBetweenOrderByEventTimestampAsc(storeId, from, to);
        List<StoreEvent> customerEvents = events.stream().filter(this::isCustomerEvent).toList();

        long uniqueVisitors = customerEvents.stream().map(StoreEvent::getTrackId).filter(Objects::nonNull).distinct().count();
        long staffEventsExcluded = events.size() - customerEvents.size();
        long purchases = distinctVisitorsFor(customerEvents, Set.of(EventType.PURCHASE, EventType.CHECKOUT_COMPLETED));
        long billingVisitors = distinctVisitorsFor(customerEvents, Set.of(EventType.BILLING_QUEUE_JOIN, EventType.QUEUE_UPDATE, EventType.CHECKOUT_STARTED));
        double conversionRate = uniqueVisitors == 0 ? 0.0 : roundPercent((double) purchases / uniqueVisitors);
        double abandonmentRate = billingVisitors == 0 ? 0.0 : roundPercent((double) Math.max(0, billingVisitors - purchases) / billingVisitors);

        Map<String, Double> avgDwell = customerEvents.stream()
                .filter(event -> event.getDwellSeconds() != null)
                .collect(Collectors.groupingBy(
                        StoreEvent::getZoneName,
                        Collectors.averagingInt(StoreEvent::getDwellSeconds)
                ));

        int queueDepth = customerEvents.stream()
                .map(StoreEvent::getQueueLength)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);

        return new StoreMetricsResponse(storeId, from, to, uniqueVisitors, staffEventsExcluded, conversionRate, avgDwell, queueDepth, abandonmentRate);
    }

    public FunnelResponse funnel(String storeId, Instant from, Instant to) {
        List<StoreEvent> events = repository.findByStoreIdAndEventTimestampBetweenOrderByEventTimestampAsc(storeId, from, to)
                .stream()
                .filter(this::isCustomerEvent)
                .toList();

        long entries = distinctVisitorsFor(events, Set.of(EventType.ENTRY, EventType.PERSON_DETECTED));
        long zoneVisits = distinctVisitorsFor(events, Set.of(EventType.ZONE_ENTER, EventType.ZONE_DWELL, EventType.ZONE_ENTERED, EventType.DWELL_UPDATE));
        long billingQueue = distinctVisitorsFor(events, Set.of(EventType.BILLING_QUEUE_JOIN, EventType.QUEUE_UPDATE, EventType.CHECKOUT_STARTED));
        long purchases = distinctVisitorsFor(events, Set.of(EventType.PURCHASE, EventType.CHECKOUT_COMPLETED));

        List<FunnelStepResponse> steps = List.of(
                new FunnelStepResponse("Entry", entries, 0.0),
                new FunnelStepResponse("Zone Visit", zoneVisits, dropOff(entries, zoneVisits)),
                new FunnelStepResponse("Billing Queue", billingQueue, dropOff(zoneVisits, billingQueue)),
                new FunnelStepResponse("Purchase", purchases, dropOff(billingQueue, purchases))
        );
        return new FunnelResponse(storeId, from, to, steps);
    }

    public HeatmapResponse heatmap(String storeId, Instant from, Instant to) {
        List<StoreEvent> events = repository.findByStoreIdAndEventTimestampBetweenOrderByEventTimestampAsc(storeId, from, to)
                .stream()
                .filter(this::isCustomerEvent)
                .filter(event -> !"ENTRY_EXIT".equals(event.getZoneName()))
                .toList();

        Map<String, List<StoreEvent>> byZone = events.stream().collect(Collectors.groupingBy(StoreEvent::getZoneName));
        long maxVisits = byZone.values().stream()
                .mapToLong(zoneEvents -> zoneEvents.stream().map(StoreEvent::getTrackId).filter(Objects::nonNull).distinct().count())
                .max()
                .orElse(1);

        List<HeatmapZoneResponse> zones = byZone.entrySet().stream()
                .map(entry -> {
                    List<StoreEvent> zoneEvents = entry.getValue();
                    long visits = zoneEvents.stream().map(StoreEvent::getTrackId).filter(Objects::nonNull).distinct().count();
                    double avgDwell = zoneEvents.stream()
                            .map(StoreEvent::getDwellSeconds)
                            .filter(Objects::nonNull)
                            .mapToInt(Integer::intValue)
                            .average()
                            .orElse(0.0);
                    int score = (int) Math.round((visits * 100.0) / Math.max(1, maxVisits));
                    String confidence = visits < 20 ? "LOW_SAMPLE" : "OK";
                    return new HeatmapZoneResponse(entry.getKey(), visits, avgDwell, score, confidence);
                })
                .sorted(Comparator.comparing(HeatmapZoneResponse::heatScore).reversed())
                .toList();

        return new HeatmapResponse(storeId, from, to, zones);
    }

    public List<AnomalyResponse> detectAnomalies(String storeId, Instant from, Instant to) {
        StoreSummaryResponse summary = summarize(storeId, from, to);
        List<AnomalyResponse> anomalies = new ArrayList<>();
        Instant detectedAt = Instant.now();

        for (ZoneAnalyticsResponse zone : summary.zones()) {
            if ("ENTRY_EXIT".equals(zone.zoneName())) {
                continue;
            }

            if (zone.maxQueueLength() >= QUEUE_HIGH_THRESHOLD) {
                anomalies.add(new AnomalyResponse(
                        "QUEUE_SPIKE",
                        zone.maxQueueLength() >= QUEUE_HIGH_THRESHOLD + 4 ? AnomalySeverity.CRITICAL : AnomalySeverity.WARN,
                        storeId,
                        zone.zoneName(),
                        "Queue length reached " + zone.maxQueueLength() + " people. Suggested action: open one more billing counter.",
                        zone.maxQueueLength(),
                        detectedAt
                ));
            }

            if (zone.averageDwellSeconds() >= DWELL_HIGH_THRESHOLD_SECONDS) {
                anomalies.add(new AnomalyResponse(
                        "UNUSUAL_DWELL_TIME",
                        AnomalySeverity.WARN,
                        storeId,
                        zone.zoneName(),
                        "Average dwell time is " + Math.round(zone.averageDwellSeconds()) + " seconds. Suggested action: assign staff assistance.",
                        zone.averageDwellSeconds(),
                        detectedAt
                ));
            }

            if (zone.uniqueVisitors() >= ZONE_CROWD_THRESHOLD) {
                anomalies.add(new AnomalyResponse(
                        "ZONE_CROWDING",
                        AnomalySeverity.CRITICAL,
                        storeId,
                        zone.zoneName(),
                        "Zone has " + zone.uniqueVisitors() + " unique tracked visitors. Suggested action: inspect aisle congestion.",
                        zone.uniqueVisitors(),
                        detectedAt
                ));
            }
        }

        HeatmapResponse heatmap = heatmap(storeId, from, to);
        for (HeatmapZoneResponse zone : heatmap.zones()) {
            if (zone.visitFrequency() == 0) {
                anomalies.add(new AnomalyResponse(
                        "DEAD_ZONE",
                        AnomalySeverity.INFO,
                        storeId,
                        zone.zoneId(),
                        "No visits in the selected window. Suggested action: verify camera coverage and merchandising.",
                        0,
                        detectedAt
                ));
            }
        }

        return anomalies;
    }

    public List<StoreEvent> recentEvents(String storeId) {
        return repository.findTop100ByStoreIdOrderByEventTimestampDesc(storeId);
    }

    public StoreHealthResponse health() {
        Instant checkedAt = Instant.now();
        Map<String, Instant> lastEvents = new HashMap<>();
        List<String> warnings = new ArrayList<>();

        for (String storeId : repository.findDistinctStoreIds()) {
            repository.findTopByStoreIdOrderByEventTimestampDesc(storeId).ifPresent(event -> {
                lastEvents.put(storeId, event.getEventTimestamp());
                if (Duration.between(event.getEventTimestamp(), checkedAt).toMinutes() > 10) {
                    warnings.add("STALE_FEED:" + storeId);
                }
            });
        }

        String status = warnings.isEmpty() ? "UP" : "WARN";
        return new StoreHealthResponse(status, checkedAt, lastEvents, warnings);
    }

    public Instant defaultFrom() {
        return LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    public Instant defaultTo() {
        return Instant.now();
    }

    private ZoneAnalyticsResponse summarizeZone(String zoneName, List<StoreEvent> events) {
        Set<String> uniqueTracks = events.stream()
                .map(StoreEvent::getTrackId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        double averageDwell = events.stream()
                .map(StoreEvent::getDwellSeconds)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);

        int maxQueue = events.stream()
                .map(StoreEvent::getQueueLength)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);

        return new ZoneAnalyticsResponse(zoneName, events.size(), uniqueTracks.size(), averageDwell, maxQueue);
    }

    private boolean isCustomerEvent(StoreEvent event) {
        return !Boolean.TRUE.equals(event.getStaff());
    }

    private long distinctVisitorsFor(List<StoreEvent> events, Set<EventType> eventTypes) {
        return events.stream()
                .filter(event -> eventTypes.contains(event.getEventType()))
                .map(StoreEvent::getTrackId)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    private double dropOff(long previous, long current) {
        if (previous <= 0) {
            return 0.0;
        }
        return roundPercent((double) Math.max(0, previous - current) / previous);
    }

    private double roundPercent(double value) {
        return Math.round(value * 10000.0) / 100.0;
    }
}
