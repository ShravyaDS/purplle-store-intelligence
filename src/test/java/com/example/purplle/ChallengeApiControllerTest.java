package com.example.purplle;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ChallengeApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void metricsEndpointReturnsChallengeContract() throws Exception {
        mockMvc.perform(get("/stores/ST1008/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeId").value("ST1008"))
                .andExpect(jsonPath("$.uniqueVisitors", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.conversionRate").exists())
                .andExpect(jsonPath("$.queueDepth").exists());
    }

    @Test
    void ingestEndpointIsIdempotentByEventId() throws Exception {
        String payload = """
                {
                  "events": [
                    {
                      "event_id": "test-idempotent-1",
                      "store_id": "ST1008",
                      "camera_id": "CAM_ENTRY_01",
                      "visitor_id": "VIS_TEST_1",
                      "event_type": "ENTRY",
                      "timestamp": "2026-05-30T10:00:00Z",
                      "zone_id": null,
                      "dwell_ms": 0,
                      "is_staff": false,
                      "confidence": 0.91
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/events/ingest").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.accepted").value(1));

        mockMvc.perform(post("/events/ingest").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.duplicates").value(1));
    }

    @Test
    void healthEndpointReportsStoreFeedStatus() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").exists())
                .andExpect(jsonPath("$.lastEventTimestampByStore.ST1008").exists());
    }
}
