package com.jkservice.config;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jkservice.authentication.controller.AuthenticationController;
import com.jkservice.authentication.controller.SessionController;
import com.jkservice.authentication.dto.request.LoginRequest;
import com.jkservice.authentication.dto.response.LoginResponse;
import com.jkservice.authentication.security.JwtAuthenticationFilter;
import com.jkservice.authentication.security.JwtProperties;
import com.jkservice.authentication.service.AuthenticationService;
import com.jkservice.authentication.service.CustomUserDetailsService;
import com.jkservice.authentication.service.JwtService;
import com.jkservice.authentication.service.RefreshTokenService;
import com.jkservice.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {AuthenticationController.class, SessionController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class SecurityConfigTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private AuthenticationService authenticationService;

  @MockitoBean private RefreshTokenService refreshTokenService;

  @MockitoBean private UserRepository userRepository;

  @MockitoBean private JwtService jwtService;

  @MockitoBean private JwtProperties jwtProperties;

  @MockitoBean private CustomUserDetailsService customUserDetailsService;

  @MockitoBean private PasswordEncoder passwordEncoder;

  private static final String VALID_TOKEN = "valid-test-token";
  private static final String EMAIL = "test@example.com";

  @Test
  void login_withoutAuthentication_shouldReachController() throws Exception {

    LoginResponse loginResponse =
        new LoginResponse(1L, "Test User", EMAIL, "test-access-token", "Bearer", 900L);

    when(authenticationService.login(any(LoginRequest.class)))
        .thenReturn(new AuthenticationService.LoginResult(loginResponse, "test-refresh-token"));

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "test@example.com",
                      "password": "Password123!"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(header().exists("Set-Cookie"))
        .andExpect(jsonPath("$.accessToken").value("test-access-token"));
  }

  @Test
  void refresh_withoutAuthentication_shouldReachController() throws Exception {

    when(refreshTokenService.rotateRefreshToken(null))
        .thenThrow(
            new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.UNAUTHORIZED));

    mockMvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());
  }

  @Test
  void logout_withoutAuthentication_shouldReturnNoContent() throws Exception {

    mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isNoContent());

    verify(refreshTokenService).revokeRefreshToken(null);
  }

  @Test
  void currentUser_withoutToken_shouldBeUnauthorized() throws Exception {

    mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void createUser_withoutToken_shouldBeUnauthorized() throws Exception {

    mockMvc
        .perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void currentUser_withValidToken_shouldBeAuthenticated() throws Exception {

    UserDetails userDetails =
        User.withUsername(EMAIL).password("encoded-password").authorities("ROLE_USER").build();

    when(jwtService.extractUsername(VALID_TOKEN)).thenReturn(EMAIL);
    when(customUserDetailsService.loadUserByUsername(EMAIL)).thenReturn(userDetails);
    when(jwtService.isTokenValid(VALID_TOKEN, EMAIL)).thenReturn(true);

    mockMvc
        .perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + VALID_TOKEN))
        .andExpect(status().isOk());

    verify(jwtService).extractUsername(VALID_TOKEN);
    verify(customUserDetailsService).loadUserByUsername(EMAIL);
    verify(jwtService).isTokenValid(VALID_TOKEN, EMAIL);
  }

  @Test
  void currentUser_withInvalidToken_shouldBeUnauthorized() throws Exception {

    when(jwtService.extractUsername("invalid-token"))
        .thenThrow(new IllegalArgumentException("Invalid token"));

    mockMvc
        .perform(get("/api/v1/auth/me").header("Authorization", "Bearer invalid-token"))
        .andExpect(status().isUnauthorized());
  }
}
