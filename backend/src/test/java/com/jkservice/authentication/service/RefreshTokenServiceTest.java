package com.jkservice.authentication.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.jkservice.authentication.entity.RefreshTokenEntity;
import com.jkservice.authentication.repository.RefreshTokenRepository;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

  private static final Long USER_ID = 101L;
  private static final String USER_EMAIL = "test@example.com";
  private static final String TOKEN_FAMILY_ID = "test-token-family";

  @Mock private RefreshTokenRepository refreshTokenRepository;

  @Mock private UserRepository userRepository;

  @InjectMocks private RefreshTokenService refreshTokenService;

  private UserEntity activeUser;

  @BeforeEach
  void setUp() {
    activeUser = mock(UserEntity.class);
  }

  // -------------------------------------------------------------------------
  // CREATE REFRESH TOKEN
  // -------------------------------------------------------------------------

  @Test
  @DisplayName("Should create refresh token for active user")
  void createRefreshToken_shouldCreateTokenForActiveUser() {
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));

    when(activeUser.isActive()).thenReturn(true);
    when(activeUser.getId()).thenReturn(USER_ID);
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));

    ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);

    String rawToken = refreshTokenService.createRefreshToken(USER_ID);

    verify(refreshTokenRepository).save(captor.capture());

    RefreshTokenEntity savedToken = captor.getValue();

    assertNotNull(rawToken);
    assertFalse(rawToken.isBlank());

    byte[] decodedToken = Base64.getUrlDecoder().decode(rawToken);
    assertEquals(32, decodedToken.length);

    assertEquals(USER_ID, savedToken.getUserId());
    assertEquals(hashToken(rawToken), savedToken.getTokenHash());
    assertNotNull(savedToken.getTokenFamilyId());
    assertNotNull(savedToken.getExpiresAt());

    assertTrue(savedToken.getExpiresAt().isAfter(LocalDateTime.now(ZoneOffset.UTC).plusDays(29)));
    assertTrue(savedToken.getExpiresAt().isBefore(LocalDateTime.now(ZoneOffset.UTC).plusDays(31)));
  }

  @Test
  @DisplayName("Should reject refresh token creation for inactive user")
  void createRefreshToken_shouldRejectInactiveUser() {
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));

    when(activeUser.isActive()).thenReturn(false);

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.createRefreshToken(USER_ID));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verify(refreshTokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should reject refresh token creation for nonexistent user")
  void createRefreshToken_shouldRejectNonexistentUser() {
    when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.createRefreshToken(USER_ID));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verify(refreshTokenRepository, never()).save(any());
  }

  // -------------------------------------------------------------------------
  // ROTATE REFRESH TOKEN
  // -------------------------------------------------------------------------

  @Test
  @DisplayName("Should successfully rotate a valid refresh token")
  void rotateRefreshToken_shouldRotateValidToken() {
    String rawToken = "valid-refresh-token";
    String tokenHash = hashToken(rawToken);

    RefreshTokenEntity existingToken =
        createRefreshTokenEntity(
            tokenHash, TOKEN_FAMILY_ID, LocalDateTime.now(ZoneOffset.UTC).plusDays(10), null);
    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));

    when(activeUser.isActive()).thenReturn(true);
    when(activeUser.getId()).thenReturn(USER_ID);
    when(refreshTokenRepository.findByTokenHashForUpdate(tokenHash))
        .thenReturn(Optional.of(existingToken));

    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));

    RefreshTokenService.RefreshTokenResult result =
        refreshTokenService.rotateRefreshToken(rawToken);

    ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);

    verify(refreshTokenRepository, times(2)).save(captor.capture());

    assertEquals(USER_ID, result.userId());
    assertNotNull(result.refreshToken());
    assertNotEquals(rawToken, result.refreshToken());

    RefreshTokenEntity savedOldToken = captor.getAllValues().get(0);
    RefreshTokenEntity savedReplacement = captor.getAllValues().get(1);

    assertNotNull(savedOldToken.getRevokedAt());
    assertNotNull(savedOldToken.getLastUsedAt());

    assertEquals(hashToken(result.refreshToken()), savedOldToken.getReplacedByTokenHash());

    assertEquals(USER_ID, savedReplacement.getUserId());
    assertEquals(hashToken(result.refreshToken()), savedReplacement.getTokenHash());
    assertEquals(TOKEN_FAMILY_ID, savedReplacement.getTokenFamilyId());
    assertNull(savedReplacement.getRevokedAt());

    assertTrue(
        savedReplacement.getExpiresAt().isAfter(LocalDateTime.now(ZoneOffset.UTC).plusDays(29)));
  }

  @Test
  @DisplayName("Should reject null refresh token")
  void rotateRefreshToken_shouldRejectNullToken() {
    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.rotateRefreshToken(null));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verifyNoInteractions(refreshTokenRepository);
  }

  @Test
  @DisplayName("Should reject blank refresh token")
  void rotateRefreshToken_shouldRejectBlankToken() {
    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.rotateRefreshToken("  "));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verifyNoInteractions(refreshTokenRepository);
  }

  @Test
  @DisplayName("Should reject unknown refresh token")
  void rotateRefreshToken_shouldRejectUnknownToken() {
    String rawToken = "unknown-refresh-token";

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.rotateRefreshToken(rawToken));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verify(refreshTokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should reject expired refresh token and revoke its family")
  void rotateRefreshToken_shouldRejectExpiredToken() {
    String rawToken = "expired-refresh-token";

    RefreshTokenEntity expiredToken =
        createRefreshTokenEntity(
            hashToken(rawToken),
            TOKEN_FAMILY_ID,
            LocalDateTime.now(ZoneOffset.UTC).minusDays(1),
            null);

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.of(expiredToken));

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.rotateRefreshToken(rawToken));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    assertNotNull(expiredToken.getRevokedAt());

    verify(refreshTokenRepository).save(expiredToken);
    verify(refreshTokenRepository)
        .revokeActiveTokensByFamily(eq(TOKEN_FAMILY_ID), any(LocalDateTime.class));

    verifyNoInteractions(userRepository);
  }

  @Test
  @DisplayName("Should detect refresh token reuse and revoke entire family")
  void rotateRefreshToken_shouldDetectTokenReuse() {
    String rawToken = "previously-used-token";

    RefreshTokenEntity revokedToken =
        createRefreshTokenEntity(
            hashToken(rawToken),
            TOKEN_FAMILY_ID,
            LocalDateTime.now(ZoneOffset.UTC).plusDays(10),
            LocalDateTime.now(ZoneOffset.UTC).minusMinutes(5));

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.of(revokedToken));

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.rotateRefreshToken(rawToken));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verify(refreshTokenRepository)
        .revokeActiveTokensByFamily(eq(TOKEN_FAMILY_ID), any(LocalDateTime.class));

    verify(refreshTokenRepository, never()).save(any());
    verifyNoInteractions(userRepository);
  }

  @Test
  @DisplayName("Should revoke entire token family when user is inactive")
  void rotateRefreshToken_shouldRejectInactiveUser() {
    String rawToken = "user-inactive-token";

    RefreshTokenEntity existingToken =
        createRefreshTokenEntity(
            hashToken(rawToken),
            TOKEN_FAMILY_ID,
            LocalDateTime.now(ZoneOffset.UTC).plusDays(10),
            null);

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.of(existingToken));

    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));

    when(activeUser.isActive()).thenReturn(false);

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.rotateRefreshToken(rawToken));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verify(refreshTokenRepository)
        .revokeActiveTokensByFamily(eq(TOKEN_FAMILY_ID), any(LocalDateTime.class));

    verify(refreshTokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should reject refresh token when associated user no longer exists")
  void rotateRefreshToken_shouldRejectNonexistentUser() {
    String rawToken = "deleted-user-token";

    RefreshTokenEntity existingToken =
        createRefreshTokenEntity(
            hashToken(rawToken),
            TOKEN_FAMILY_ID,
            LocalDateTime.now(ZoneOffset.UTC).plusDays(10),
            null);

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.of(existingToken));

    when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class, () -> refreshTokenService.rotateRefreshToken(rawToken));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

    verify(refreshTokenRepository)
        .revokeActiveTokensByFamily(eq(TOKEN_FAMILY_ID), any(LocalDateTime.class));

    verify(refreshTokenRepository, never()).save(any());
  }

  // -------------------------------------------------------------------------
  // REVOKE REFRESH TOKEN / LOGOUT
  // -------------------------------------------------------------------------

  @Test
  @DisplayName("Should revoke a valid active refresh token")
  void revokeRefreshToken_shouldRevokeActiveToken() {
    String rawToken = "active-refresh-token";

    RefreshTokenEntity existingToken =
        createRefreshTokenEntity(
            hashToken(rawToken),
            TOKEN_FAMILY_ID,
            LocalDateTime.now(ZoneOffset.UTC).plusDays(10),
            null);

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.of(existingToken));

    refreshTokenService.revokeRefreshToken(rawToken);

    assertNotNull(existingToken.getRevokedAt());

    verify(refreshTokenRepository).save(existingToken);
  }

  @Test
  @DisplayName("Should not revoke an already-revoked refresh token again")
  void revokeRefreshToken_shouldIgnoreAlreadyRevokedToken() {
    String rawToken = "already-revoked-token";

    LocalDateTime originalRevokedAt = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(10);

    RefreshTokenEntity existingToken =
        createRefreshTokenEntity(
            hashToken(rawToken),
            TOKEN_FAMILY_ID,
            LocalDateTime.now(ZoneOffset.UTC).plusDays(10),
            originalRevokedAt);

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.of(existingToken));

    refreshTokenService.revokeRefreshToken(rawToken);

    assertEquals(originalRevokedAt, existingToken.getRevokedAt());

    verify(refreshTokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should ignore null refresh token during logout")
  void revokeRefreshToken_shouldIgnoreNullToken() {
    assertDoesNotThrow(() -> refreshTokenService.revokeRefreshToken(null));

    verifyNoInteractions(refreshTokenRepository);
  }

  @Test
  @DisplayName("Should ignore blank refresh token during logout")
  void revokeRefreshToken_shouldIgnoreBlankToken() {
    assertDoesNotThrow(() -> refreshTokenService.revokeRefreshToken("  "));

    verifyNoInteractions(refreshTokenRepository);
  }

  @Test
  @DisplayName("Should ignore unknown refresh token during logout")
  void revokeRefreshToken_shouldIgnoreUnknownToken() {
    String rawToken = "unknown-logout-token";

    when(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
        .thenReturn(Optional.empty());

    assertDoesNotThrow(() -> refreshTokenService.revokeRefreshToken(rawToken));

    verify(refreshTokenRepository, never()).save(any());
  }

  // -------------------------------------------------------------------------
  // TEST HELPERS
  // -------------------------------------------------------------------------

  private RefreshTokenEntity createRefreshTokenEntity(
      String tokenHash, String familyId, LocalDateTime expiresAt, LocalDateTime revokedAt) {
    RefreshTokenEntity entity = new RefreshTokenEntity();

    entity.setUserId(USER_ID);
    entity.setTokenHash(tokenHash);
    entity.setTokenFamilyId(familyId);
    entity.setExpiresAt(expiresAt);
    entity.setRevokedAt(revokedAt);

    return entity;
  }

  private String hashToken(String token) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");

      byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));

      return HexFormat.of().formatHex(hash);
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }
}
