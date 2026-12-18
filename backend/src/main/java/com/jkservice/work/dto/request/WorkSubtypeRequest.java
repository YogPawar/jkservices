package com.jkservice.work.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to create or update a work subtype")
public record WorkSubtypeRequest(
    @NotBlank(message = "Work subtype name is required")
        @Size(max = 100, message = "Work subtype name cannot exceed 100 characters")
        @Schema(
            description = "Work subtype name",
            example = "Tractor Work",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String name) {}
