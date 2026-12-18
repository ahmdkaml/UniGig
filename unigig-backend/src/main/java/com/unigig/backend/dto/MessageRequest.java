package com.unigig.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** STRICT CONTRACT: BACKEND DTOs <-> FRONTEND MODELS */
public record MessageRequest(@NotBlank @Size(max = 4000) String body) {}
