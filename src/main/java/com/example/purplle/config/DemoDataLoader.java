package com.example.purplle.config;

import com.example.purplle.dto.StoreEventRequest;
import com.example.purplle.model.EventType;
import com.example.purplle.service.EventIngestionService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DemoDataLoader {
    private static final String STORE_ID = "ST1008";

    @Bean
    @ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
    CommandLineRunner seedEvents(EventIngestionService ingestionService) {
        return args -> {
            Random random = new Random(42);
            List<String> zones = List.of("makeup", "skin", "hair", "fragrance", "checkout");
            Instant base = Instant.now().minusSeconds(90 * 60L);
            int eventIndex = 0;

            for (int visitor = 1; visitor <= 82; visitor++) {
                String visitorId = "VIS_BLR_" + String.format("%03d", visitor);
                boolean staff = visitor % 17 == 0;
                Instant entryTime = base.plusSeconds(visitor * 55L);
                eventIndex = emit(ingestionService, eventIndex, visitorId, "CAM_ENTRY_01", EventType.ENTRY, "ENTRY_EXIT", entryTime, 0, null, staff, 1);

                int zoneCount = 1 + random.nextInt(3);
                for (int zoneStep = 0; zoneStep < zoneCount; zoneStep++) {
                    String zone = zones.get(random.nextInt(zones.size() - 1));
                    int dwell = 45 + random.nextInt(zoneStep == 1 ? 680 : 260);
                    eventIndex = emit(ingestionService, eventIndex, visitorId, "CAM_FLOOR_02", EventType.ZONE_DWELL, zone, entryTime.plusSeconds(60L + zoneStep * 130L), dwell, null, staff, zoneStep + 2);
                }

                if (!staff && visitor % 3 == 0) {
                    int queueDepth = 3 + random.nextInt(visitor % 9 == 0 ? 10 : 5);
                    eventIndex = emit(ingestionService, eventIndex, visitorId, "CAM_BILLING_03", EventType.BILLING_QUEUE_JOIN, "checkout", entryTime.plusSeconds(510), 120, queueDepth, false, 8);
                }

                if (!staff && visitor % 4 == 0) {
                    eventIndex = emit(ingestionService, eventIndex, visitorId, "POS_ST1008", EventType.PURCHASE, "checkout", entryTime.plusSeconds(650), 0, 0, false, 9);
                }

                eventIndex = emit(ingestionService, eventIndex, visitorId, "CAM_ENTRY_01", EventType.EXIT, "ENTRY_EXIT", entryTime.plusSeconds(900 + random.nextInt(420)), 0, null, staff, 10);
            }
        };
    }

    private int emit(
            EventIngestionService ingestionService,
            int eventIndex,
            String visitorId,
            String cameraId,
            EventType eventType,
            String zone,
            Instant timestamp,
            int dwellSeconds,
            Integer queueDepth,
            boolean staff,
            int sessionSeq
    ) {
        StoreEventRequest request = new StoreEventRequest();
        request.setEventId("brigade-demo-" + eventIndex);
        request.setStoreId(STORE_ID);
        request.setCameraId(cameraId);
        request.setTrackId(visitorId);
        request.setZoneName(zone);
        request.setTimestamp(timestamp);
        request.setConfidence(staff ? 0.88 : 0.93);
        request.setEventType(eventType);
        request.setDwellSeconds(dwellSeconds);
        request.setQueueLength(queueDepth);
        request.setStaff(staff);
        request.setSessionSeq(sessionSeq);
        request.setMetadata(Map.of(
                "source", "resource-aligned-demo",
                "store_name", "Brigade_Bangalore",
                "city", "Bangalore",
                "model", "opencv-motion-fallback+yolo-ready",
                "sku_zone", zone.toUpperCase()
        ));
        ingestionService.ingest(request);
        return eventIndex + 1;
    }
}
