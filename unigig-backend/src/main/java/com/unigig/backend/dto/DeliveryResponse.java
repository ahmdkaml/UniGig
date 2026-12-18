package com.unigig.backend.dto;

import com.unigig.backend.entity.Delivery;
import java.time.Instant;

/** STRICT CONTRACT: BACKEND DTOs <-> FRONTEND MODELS */
public record DeliveryResponse(Long id, Long gigId, String note, String link, String fileName,
                               String reviewNote, Instant createdAt) {
    public static DeliveryResponse from(Delivery delivery) {
        return new DeliveryResponse(delivery.getId(), delivery.getGig().getId(), delivery.getNote(),
                delivery.getLink(), delivery.getFileName(), delivery.getReviewNote(), delivery.getCreatedAt());
    }
}
