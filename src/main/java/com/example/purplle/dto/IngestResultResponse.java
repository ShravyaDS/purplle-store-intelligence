package com.example.purplle.dto;

import java.util.List;

public record IngestResultResponse(
        int received,
        int accepted,
        int duplicates,
        int rejected,
        List<String> errors
) {
}
