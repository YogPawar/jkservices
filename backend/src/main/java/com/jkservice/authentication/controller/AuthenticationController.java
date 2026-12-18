package com.jkservice.authentication.controller;

import com.jkservice.authentication.dto.request.LoginRequest;
import com.jkservice.authentication.dto.response.AuthenticatedUserResponse;
import com.jkservice.authentication.dto.response.LoginResponse;
import com.jkservice.authentication.security.JwtProperties;
import com.jkservice.authentication.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User authentication and token management")
public class AuthenticationController {

  private static final String REFRESH_COOKIE_NAME = "refreshToken";
  private static final String REFRESH_COOKIE_PATH = "/api/v1/auth";
  private static final long REFRESH_COOKIE_MAX_AGE_SECONDS = 30L * 24 * 60 * 60;

  private final AuthenticationService authenticationService;
  private final JwtProperties jwtProperties;

  @Value("${app.auth.refresh-cookie-secure:false}")
  private boolean secureCookie;

  @Operation(
      summary = "Login",
      description =
          "Authenticates an active user and returns an access token. "
              + "A refresh token is issued separately as an HttpOnly cookie.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Login successful",
        content = @Content(schema = @Schema(implementation = LoginResponse.class))),
    @ApiResponse(responseCode = "400", description = "Invalid request or validation failure"),
    @ApiResponse(responseCode = "401", description = "Invalid email or password, or inactive user")
  })
  @PostMapping("/login")
  public ResponseEntity<LoginResponse> login(
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              required = true,
              description = "User login credentials",
              content =
                  @Content(
                      schema = @Schema(implementation = LoginRequest.class),
                      examples =
                          @ExampleObject(
                              name = "Login example",
                              value =
                                  """
                                  {
                                    "email": "user@example.com",
                                    "password": "YourPassword123!"
                                  }
                                  """)))
          @Valid
          @RequestBody
          LoginRequest request) {

    AuthenticationService.LoginResult result = authenticationService.login(request);

    ResponseCookie refreshCookie = createRefreshCookie(result.refreshToken());

    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
        .body(result.response());
  }

  @GetMapping("/me")
  @Operation(
      summary = "Get current authenticated user",
      description = "Returns the profile of the currently authenticated user.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "User profile retrieved successfully"),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  public ResponseEntity<AuthenticatedUserResponse> getCurrentUser(Authentication authentication) {
    return ResponseEntity.ok(authenticationService.getCurrentUser(authentication.getName()));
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
}
