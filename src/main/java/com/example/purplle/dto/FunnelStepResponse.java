package com.example.purplle.dto;

public record FunnelStepResponse(
        String step,
        long count,
        double dropOffPercent
) {
}
