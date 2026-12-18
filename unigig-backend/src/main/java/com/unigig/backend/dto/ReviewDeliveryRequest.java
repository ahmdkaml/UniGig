package com.unigig.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** STRICT CONTRACT: BACKEND DTOs <-> FRONTEND MODELS */
public record ReviewDeliveryRequest(@NotNull Boolean accepted, @Size(max = 4000) String note) {}
