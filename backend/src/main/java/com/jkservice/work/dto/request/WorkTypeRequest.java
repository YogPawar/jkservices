package com.jkservice.work.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to create or update a work type")
public record WorkTypeRequest(
    @NotBlank(message = "Work type name is required")
        @Size(max = 100, message = "Work type name cannot exceed 100 characters")
        @Schema(
            description = "Work type name",
            example = "Nangarin",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String name) {}
