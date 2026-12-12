package com.unigig.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;

public record MyWorkGigResponse(
        Long id,
        String title,
        String clientName,
        BigDecimal budget,
        GigStatus status,
        Instant lastStatusChangeAt
) {
    public static MyWorkGigResponse from(Gig gig) {
        return new MyWorkGigResponse(
                gig.getId(),
                gig.getTitle(),
                gig.getClient() != null ? gig.getClient().getFullName() : null,
                gig.getBudget(),
                gig.getStatus(),
                gig.getUpdatedAt() != null ? gig.getUpdatedAt() : gig.getCreatedAt()
        );
    }
}