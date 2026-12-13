package com.jkservice.authentication.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "RefreshResponse",
    description = "Response returned after successfully refreshing an authentication session.")
public record RefreshResponse(
    @Schema(
            description = "Unique identifier of the authenticated user.",
            example = "101",
            accessMode = Schema.AccessMode.READ_ONLY)
        Long userId,
    @Schema(
            description = "Full name of the authenticated user.",
            example = "Yogesh Pawar",
            accessMode = Schema.AccessMode.READ_ONLY)
        String fullName,
    @Schema(
            description = "Email address of the authenticated user.",
            example = "yogesh@example.com",
            accessMode = Schema.AccessMode.READ_ONLY)
        String email,
    @Schema(
            description = "New JWT access token issued after successful refresh.",
            example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ5b2dlc2hAZXhhbXBsZS5jb20ifQ.signature",
            accessMode = Schema.AccessMode.READ_ONLY)
        String accessToken,
    @Schema(
            description = "Authentication scheme used for the access token.",
            example = "Bearer",
            accessMode = Schema.AccessMode.READ_ONLY)
        String tokenType,
    @Schema(
            description = "Access token validity duration in seconds.",
            example = "900",
            accessMode = Schema.AccessMode.READ_ONLY)
        long expiresIn) {}
