package com.unigig.backend.dto;

import com.unigig.backend.entity.ChatThread;
import com.unigig.backend.entity.Gig;
import com.unigig.backend.entity.GigStatus;
import com.unigig.backend.entity.ThreadStatus;

import java.time.Instant;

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
