package com.jkservice.authentication.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jkservice.authentication.security.JwtProperties;
import com.jkservice.authentication.service.JwtService;
import com.jkservice.authentication.service.RefreshTokenService;
import com.jkservice.authentication.service.RefreshTokenService.RefreshTokenResult;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class SessionControllerTest {

  private static final Long USER_ID = 101L;
  private static final String USER_EMAIL = "yogesh@example.com";
  private static final String USER_NAME = "Yogesh Pawar";
  private static final String OLD_REFRESH_TOKEN = "old-refresh-token";
  private static final String NEW_REFRESH_TOKEN = "new-refresh-token";
  private static final String ACCESS_TOKEN = "generated-access-token";

  @Mock private RefreshTokenService refreshTokenService;

  @Mock private UserRepository userRepository;

  @Mock private JwtService jwtService;

  @Mock private JwtProperties jwtProperties;

  @InjectMocks private SessionController sessionController;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    ReflectionTestUtils.setField(sessionController, "secureCookie", false);

    mockMvc = MockMvcBuilders.standaloneSetup(sessionController).build();
  }

  @Test
  void refresh_shouldReturnNewAccessTokenAndRotatedRefreshCookie() throws Exception {

    UserEntity user = mock(UserEntity.class);

    when(refreshTokenService.rotateRefreshToken(OLD_REFRESH_TOKEN))
        .thenReturn(new RefreshTokenResult(USER_ID, NEW_REFRESH_TOKEN));

    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
    when(user.isActive()).thenReturn(true);
    when(user.getId()).thenReturn(USER_ID);
    when(user.getFullName()).thenReturn(USER_NAME);
    when(user.getEmail()).thenReturn(USER_EMAIL);

    when(jwtService.generateAccessToken(USER_EMAIL)).thenReturn(ACCESS_TOKEN);
    when(jwtProperties.getAccessTokenExpirationMs()).thenReturn(900000L);

    mockMvc
        .perform(
            post("/api/v1/auth/refresh")
                .cookie(new jakarta.servlet.http.Cookie("refreshToken", OLD_REFRESH_TOKEN)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userId").value(USER_ID))
        .andExpect(jsonPath("$.fullName").value(USER_NAME))
        .andExpect(jsonPath("$.email").value(USER_EMAIL))
        .andExpect(jsonPath("$.accessToken").value(ACCESS_TOKEN))
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.expiresIn").value(900));

    verify(refreshTokenService).rotateRefreshToken(OLD_REFRESH_TOKEN);
    verify(jwtService).generateAccessToken(USER_EMAIL);

    MockHttpServletResponse response =
        mockMvc
            .perform(
                post("/api/v1/auth/refresh")
                    .cookie(new jakarta.servlet.http.Cookie("refreshToken", OLD_REFRESH_TOKEN)))
            .andReturn()
            .getResponse();

    String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);

    org.assertj.core.api.Assertions.assertThat(setCookie)
        .contains("refreshToken=" + NEW_REFRESH_TOKEN)
        .contains("HttpOnly")
        .contains("SameSite=Lax")
        .contains("Path=/api/v1/auth")
        .contains("Max-Age=2592000");
  }

  @Test
  void refresh_shouldReturnUnauthorizedWhenRefreshTokenIsMissing() throws Exception {

    when(refreshTokenService.rotateRefreshToken(null))
        .thenThrow(
            new ResponseStatusException(
                org.springframework.http.HttpStatus.UNAUTHORIZED, "Refresh token is missing"));

    mockMvc.perform(post("/api/v1/auth/refresh")).andExpect(status().isUnauthorized());

    verify(refreshTokenService).rotateRefreshToken(null);
    verifyNoInteractions(userRepository, jwtService);
  }

  @Test
  void refresh_shouldReturnUnauthorizedWhenRefreshTokenIsInvalid() throws Exception {

    when(refreshTokenService.rotateRefreshToken(OLD_REFRESH_TOKEN))
        .thenThrow(
            new ResponseStatusException(
                org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

    mockMvc
        .perform(
            post("/api/v1/auth/refresh")
                .cookie(new jakarta.servlet.http.Cookie("refreshToken", OLD_REFRESH_TOKEN)))
        .andExpect(status().isUnauthorized());

    verify(refreshTokenService).rotateRefreshToken(OLD_REFRESH_TOKEN);
    verifyNoInteractions(userRepository, jwtService);
  }

  @Test
  void refresh_shouldRejectInactiveUser() throws Exception {

    UserEntity user = mock(UserEntity.class);

    when(refreshTokenService.rotateRefreshToken(OLD_REFRESH_TOKEN))
        .thenReturn(new RefreshTokenResult(USER_ID, NEW_REFRESH_TOKEN));

    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
    when(user.isActive()).thenReturn(false);

    mockMvc
        .perform(
            post("/api/v1/auth/refresh")
                .cookie(new jakarta.servlet.http.Cookie("refreshToken", OLD_REFRESH_TOKEN)))
        .andExpect(status().isUnauthorized());

    verify(refreshTokenService).rotateRefreshToken(OLD_REFRESH_TOKEN);
    verifyNoInteractions(jwtService);
  }

  @Test
  void logout_shouldRevokeRefreshTokenAndClearCookie() throws Exception {

    mockMvc
        .perform(
            post("/api/v1/auth/logout")
                .cookie(new jakarta.servlet.http.Cookie("refreshToken", OLD_REFRESH_TOKEN)))
        .andExpect(status().isNoContent());

    verify(refreshTokenService).revokeRefreshToken(OLD_REFRESH_TOKEN);

    MockHttpServletResponse response =
        mockMvc
            .perform(
                post("/api/v1/auth/logout")
                    .cookie(new jakarta.servlet.http.Cookie("refreshToken", OLD_REFRESH_TOKEN)))
            .andReturn()
            .getResponse();

    String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);

    org.assertj.core.api.Assertions.assertThat(setCookie)
        .contains("refreshToken=")
        .contains("HttpOnly")
        .contains("SameSite=Lax")
        .contains("Path=/api/v1/auth")
        .contains("Max-Age=0");
  }

  @Test
  void logout_shouldSucceedWhenRefreshTokenIsMissing() throws Exception {

    mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isNoContent());

    verify(refreshTokenService).revokeRefreshToken(null);
  }
}
