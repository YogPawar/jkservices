package com.jkservice.authentication.controller;

import com.jkservice.authentication.dto.request.LoginRequest;
import com.jkservice.authentication.dto.response.AuthenticatedUserResponse;
import com.jkservice.authentication.dto.response.LoginResponse;
import com.jkservice.authentication.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User authentication and token management")
public class AuthenticationController {

  private final AuthenticationService authenticationService;

  @Operation(
      summary = "Login",
      description =
          "Authenticate an active user using email and password. "
              + "Returns a JWT access token that can be used to access protected APIs.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Login successful",
        content = @Content(schema = @Schema(implementation = LoginResponse.class))),
    @ApiResponse(responseCode = "400", description = "Invalid request or validation failure"),
    @ApiResponse(responseCode = "401", description = "Invalid email or password, or inactive user")
  })
  @PostMapping("/login")
  @ResponseStatus(HttpStatus.OK)
  public LoginResponse login(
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
    return authenticationService.login(request);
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
}
