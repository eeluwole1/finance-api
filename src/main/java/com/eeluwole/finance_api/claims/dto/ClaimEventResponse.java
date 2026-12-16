package com.eeluwole.finance_api.claims.dto;

import com.eeluwole.finance_api.claims.Claim;
import java.time.LocalDateTime;

public record ClaimEventResponse(
        Claim.ClaimStatus status,
        String actorName,
        String note,
        LocalDateTime createdAt) {
}
