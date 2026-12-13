
package com.jkservice.organization.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

public record JoinOrganizationRequest(
        @NotBlank(message = "Invite code is required")
        @Size(max = 50, message = "Invite code cannot exceed 50 characters")
        String inviteCode,

        @NotBlank(message = "Full name is required")
        @Size(max = 150, message = "Full name cannot exceed 150 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email cannot exceed 255 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 12, max = 72, message = "Password must be between 12 and 72 characters")
        String password) {

        @AssertTrue(message = "Password cannot exceed 72 bytes when encoded as UTF-8")
        public boolean isPasswordWithinBcryptByteLimit() {
                return password == null
                        || password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }
}
