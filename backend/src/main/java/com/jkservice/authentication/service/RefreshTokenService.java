package com.jkservice.authentication.service;

import com.jkservice.authentication.entity.RefreshTokenEntity;
import com.jkservice.authentication.repository.RefreshTokenRepository;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

  private static final int REFRESH_TOKEN_VALIDITY_DAYS = 30;
  private static final int TOKEN_BYTE_LENGTH = 32;

  private final RefreshTokenRepository refreshTokenRepository;
  private final UserRepository userRepository;

  private final SecureRandom secureRandom = new SecureRandom();

  @Transactional
  public String createRefreshToken(Long userId) {
    UserEntity user =
        userRepository
            .findById(userId)
            .filter(UserEntity::isActive)
            .orElseThrow(() -> unauthorized("User not found or inactive"));

    String rawToken = generateSecureToken();

    RefreshTokenEntity entity = new RefreshTokenEntity();
    entity.setUserId(user.getId());
    entity.setTokenHash(hashToken(rawToken));
    entity.setTokenFamilyId(UUID.randomUUID().toString());
    entity.setExpiresAt(now().plusDays(REFRESH_TOKEN_VALIDITY_DAYS));

    refreshTokenRepository.save(entity);
    return rawToken;
  }

  @Transactional(noRollbackFor = ResponseStatusException.class)
  public RefreshTokenResult rotateRefreshToken(String rawToken) {
    if (rawToken == null || rawToken.isBlank()) {
      throw unauthorized("Refresh token is missing");
    }

    String tokenHash = hashToken(rawToken);

    RefreshTokenEntity existingToken =
        refreshTokenRepository
            .findByTokenHashForUpdate(tokenHash)
            .orElseThrow(() -> unauthorized("Invalid refresh token"));

    LocalDateTime currentTime = now();

    if (existingToken.getRevokedAt() != null) {
      refreshTokenRepository.revokeActiveTokensByFamily(
          existingToken.getTokenFamilyId(), currentTime);
      throw unauthorized("Refresh token reuse detected. Please log in again.");
    }

    if (!existingToken.getExpiresAt().isAfter(currentTime)) {
      existingToken.setRevokedAt(currentTime);
      refreshTokenRepository.save(existingToken);
      refreshTokenRepository.revokeActiveTokensByFamily(
          existingToken.getTokenFamilyId(), currentTime);
      throw unauthorized("Refresh token has expired");
    }

    UserEntity user =
        userRepository
            .findById(existingToken.getUserId())
            .filter(UserEntity::isActive)
            .orElseThrow(() -> {
              refreshTokenRepository.revokeActiveTokensByFamily(
                  existingToken.getTokenFamilyId(), currentTime);
              return unauthorized("User not found or inactive");
            });

    String replacementRawToken = generateSecureToken();
    String replacementHash = hashToken(replacementRawToken);

    existingToken.setRevokedAt(currentTime);
    existingToken.setLastUsedAt(currentTime);
    existingToken.setReplacedByTokenHash(replacementHash);
    refreshTokenRepository.save(existingToken);

    RefreshTokenEntity replacement = new RefreshTokenEntity();
    replacement.setUserId(user.getId());
    replacement.setTokenHash(replacementHash);
    replacement.setTokenFamilyId(existingToken.getTokenFamilyId());
    replacement.setExpiresAt(currentTime.plusDays(REFRESH_TOKEN_VALIDITY_DAYS));

    refreshTokenRepository.save(replacement);

    return new RefreshTokenResult(user.getId(), replacementRawToken);
  }

  @Transactional
  public void revokeRefreshToken(String rawToken) {
    if (rawToken == null || rawToken.isBlank()) {
      return;
    }

    refreshTokenRepository
        .findByTokenHashForUpdate(hashToken(rawToken))
        .filter(token -> token.getRevokedAt() == null)
        .ifPresent(token -> {
          token.setRevokedAt(now());
          refreshTokenRepository.save(token);
        });
  }

  private String generateSecureToken() {
    byte[] randomBytes = new byte[TOKEN_BYTE_LENGTH];
    secureRandom.nextBytes(randomBytes);

    return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
  }

  private String hashToken(String token) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
    }
  }

  private LocalDateTime now() {
    return LocalDateTime.now(ZoneOffset.UTC);
  }

  private ResponseStatusException unauthorized(String message) {
    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, message);
  }

  public record RefreshTokenResult(Long userId, String refreshToken) {}
}
