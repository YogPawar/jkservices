package com.jkservice.authentication.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Successful login response containing the JWT access token")
public record LoginResponse(
    @Schema(description = "User identifier", example = "1") Long userId,
    @Schema(description = "User full name", example = "John Doe") String fullName,
    @Schema(description = "Registered email address", example = "user@example.com") String email,
    @Schema(
            description = "JWT access token used to authenticate protected API requests",
            example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,
    @Schema(description = "Token type", example = "Bearer") String tokenType,
    @Schema(description = "Access token validity in seconds", example = "900") long expiresIn) {}
