package com.unigig.backend.dto;

import com.unigig.backend.entity.ChatMessage;
import java.time.Instant;

/** STRICT CONTRACT: BACKEND DTOs <-> FRONTEND MODELS */
public record MessageResponse(Long id, Long senderId, String body, Instant createdAt) {
    public static MessageResponse from(ChatMessage message) {
        return new MessageResponse(message.getId(), message.getSender().getId(),
                message.getBody(), message.getCreatedAt());
    }
}
