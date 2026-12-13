
package com.jkservice.authentication.controller;

import com.jkservice.authentication.dto.response.RefreshResponse;
import com.jkservice.authentication.security.JwtProperties;
import com.jkservice.authentication.service.JwtService;
import com.jkservice.authentication.service.RefreshTokenService;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(
        name = "Authentication - Session",
        description = "Endpoints for refreshing authentication sessions and logging out."
)
public class SessionController {

  private static final String REFRESH_COOKIE_NAME = "refreshToken";
  private static final String REFRESH_COOKIE_PATH = "/api/v1/auth";
  private static final long REFRESH_COOKIE_MAX_AGE_SECONDS = 30L * 24 * 60 * 60;

  private final RefreshTokenService refreshTokenService;
  private final UserRepository userRepository;
  private final JwtService jwtService;
  private final JwtProperties jwtProperties;

  @Value("${app.auth.refresh-cookie-secure:false}")
  private boolean secureCookie;

  @Operation(
          summary = "Refresh authentication session",
          description = """
            Exchanges the refresh token stored in the HttpOnly refreshToken cookie
            for a new access token and a rotated refresh token.

            The previous refresh token is invalidated after successful rotation.
            The replacement refresh token is returned through the Set-Cookie header,
            not in the JSON response.

            This endpoint does not require a valid access token.
            """
  )
  @ApiResponses({
          @ApiResponse(
                  responseCode = "200",
                  description = "Authentication session refreshed successfully.",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = RefreshResponse.class)
                  )
          ),
          @ApiResponse(
                  responseCode = "401",
                  description = "Refresh token is missing, invalid, expired, or has been reused.",
                  content = @Content
          )
  })
  @PostMapping("/refresh")
  public ResponseEntity<RefreshResponse> refresh(
          @Parameter(
                  name = REFRESH_COOKIE_NAME,
                  description = "HttpOnly refresh token cookie issued during login or a previous refresh.",
                  in = ParameterIn.COOKIE,
                  required = true,
                  example = "random-secure-refresh-token"
          )
          @CookieValue(name = REFRESH_COOKIE_NAME, required = false)
          String refreshToken
  ) {

    RefreshTokenService.RefreshTokenResult result =
            refreshTokenService.rotateRefreshToken(refreshToken);

    UserEntity user = userRepository.findById(result.userId())
            .filter(UserEntity::isActive)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found or inactive"
            ));

    String accessToken = jwtService.generateAccessToken(user.getEmail());

    ResponseCookie cookie = createRefreshCookie(result.refreshToken());

    RefreshResponse response = new RefreshResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            accessToken,
            "Bearer",
            jwtProperties.getAccessTokenExpirationMs() / 1000
    );

    return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cookie.toString())
            .body(response);
  }

  @Operation(
          summary = "Logout current session",
          description = """
            Revokes the refresh token associated with the current session
            and expires the refreshToken HttpOnly cookie.

            Logout is idempotent. The endpoint succeeds even if the cookie
            is missing or the token has already been revoked.

            This endpoint does not require a valid access token.
            """
  )
  @ApiResponses({
          @ApiResponse(
                  responseCode = "204",
                  description = "Current session logged out successfully. Refresh cookie cleared."
          )
  })
  @PostMapping("/logout")
  public ResponseEntity<Void> logout(
          @Parameter(
                  name = REFRESH_COOKIE_NAME,
                  description = "HttpOnly refresh token cookie associated with the current session.",
                  in = ParameterIn.COOKIE,
                  required = false
          )
          @CookieValue(name = REFRESH_COOKIE_NAME, required = false)
          String refreshToken
  ) {

    refreshTokenService.revokeRefreshToken(refreshToken);

    ResponseCookie expiredCookie = createExpiredRefreshCookie();

    return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, expiredCookie.toString())
            .build();
  }

  private ResponseCookie createRefreshCookie(String token) {
    return ResponseCookie.from(REFRESH_COOKIE_NAME, token)
            .httpOnly(true)
            .secure(secureCookie)
            .sameSite("Lax")
            .path(REFRESH_COOKIE_PATH)
            .maxAge(Duration.ofSeconds(REFRESH_COOKIE_MAX_AGE_SECONDS))
            .build();
  }

  private ResponseCookie createExpiredRefreshCookie() {
    return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
            .httpOnly(true)
            .secure(secureCookie)
            .sameSite("Lax")
            .path(REFRESH_COOKIE_PATH)
            .maxAge(Duration.ZERO)
            .build();
  }
}
