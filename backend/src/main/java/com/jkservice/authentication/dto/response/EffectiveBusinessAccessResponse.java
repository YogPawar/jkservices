package com.jkservice.authentication.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EffectiveBusinessAccessResponse",
    description = "The authenticated user's effective access to an active business.")
public record EffectiveBusinessAccessResponse(
    @Schema(description = "Unique business identifier.", example = "12") Long businessId,
    @Schema(description = "Business name.", example = "Pawar Agro Services") String businessName,
    @Schema(description = "Business type.", example = "FARMING_SERVICES") String businessType,
    @Schema(description = "Business code.", example = "PAW-001") String businessCode,
    @Schema(
            description =
                "Business-level role. Null when access is inherited from an organization OWNER or ADMIN.",
            example = "MANAGER",
            nullable = true)
        String businessRole,
    @Schema(
            description = "Source of effective access: ORGANIZATION or BUSINESS.",
            example = "BUSINESS")
        String accessSource) {}
