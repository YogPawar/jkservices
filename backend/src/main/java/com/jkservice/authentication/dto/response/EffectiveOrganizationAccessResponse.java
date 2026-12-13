package com.jkservice.authentication.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
    name = "EffectiveOrganizationAccessResponse",
    description = "The authenticated user's effective access within an organization.")
public record EffectiveOrganizationAccessResponse(
    @Schema(description = "Unique organization identifier.", example = "5") Long organizationId,
    @Schema(description = "Organization-level role.", example = "ADMIN") String organizationRole,
    @Schema(
            description = "Whether the organization role grants access to every active business.",
            example = "true")
        boolean accessAllBusinesses,
    @Schema(description = "Active businesses accessible to the authenticated user.")
        List<EffectiveBusinessAccessResponse> businesses) {}
