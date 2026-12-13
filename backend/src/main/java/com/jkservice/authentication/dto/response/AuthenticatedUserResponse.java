package com.jkservice.authentication.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
    name = "AuthenticatedUserResponse",
    description =
        "The authenticated user's profile and effective organization and business access.")
public record AuthenticatedUserResponse(
    @Schema(description = "Unique user identifier.", example = "101") Long userId,
    @Schema(description = "User's full name.", example = "Yogesh Pawar") String fullName,
    @Schema(description = "User's email address.", example = "yogesh@example.com", format = "email")
        String email,
    @Schema(description = "Organizations and businesses the user can access.")
        List<EffectiveOrganizationAccessResponse> organizations) {}
