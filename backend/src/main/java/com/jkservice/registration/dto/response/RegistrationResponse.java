package com.jkservice.registration.dto.response;

public record RegistrationResponse(
    Long userId, Long organizationId, String role, String membershipStatus, String message) {}
