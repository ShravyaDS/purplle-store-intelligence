package com.example.purplle.dto;

import java.time.Instant;
import java.util.List;

public record FunnelResponse(
        String storeId,
        Instant from,
        Instant to,
        List<FunnelStepResponse> steps
) {
}
