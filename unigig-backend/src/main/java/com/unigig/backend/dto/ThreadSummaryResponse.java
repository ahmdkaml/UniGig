package com.unigig.backend.dto;

import com.unigig.backend.entity.ChatThread;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.ThreadStatus;

import java.time.Instant;

/**
 * ============================================================================
 * STRICT CONTRACT: BACKEND DTOs <-> FRONTEND MODELS
 * ============================================================================
 * Every Java DTO record and enum in `com.unigig.backend.dto` MUST strictly
 * mirror its corresponding TypeScript interface/type in
 * `unigig-frontend/src/app/core/models/*.models.ts`.
 *
 * - Field names (camelCase), nullability, and enum string constants MUST
 *   match 1-to-1 with the frontend models.
 * - Do NOT rename, add, or remove fields here without updating the matching
 *   TypeScript model in `core/models/` before merging into `dev`.
 * ============================================================================
 */

public record ThreadSummaryResponse(
        Long id,
        Long gigId,
        String gigTitle,
        GigStatus gigStatus,
        Long assignedFreelancerId,
        Long clientId,
        String clientName,
        Long freelancerId,
        String freelancerName,
        ThreadStatus status,
        Instant updatedAt
) {
    public static ThreadSummaryResponse from(ChatThread thread) {
        Gig gig = thread.getGig();
        return new ThreadSummaryResponse(
                thread.getId(),
                gig.getId(),
                gig.getTitle(),
                gig.getStatus(),
                gig.getAssignedFreelancer() != null ? gig.getAssignedFreelancer().getId() : null,
                gig.getClient().getId(),
                gig.getClient().getFullName(),
                thread.getFreelancer().getId(),
                thread.getFreelancerName(),
                thread.getStatus(),
                thread.getUpdatedAt()
        );
    }
}
