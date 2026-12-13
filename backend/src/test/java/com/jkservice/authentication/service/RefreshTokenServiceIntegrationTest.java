package com.jkservice.authentication.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jkservice.authentication.entity.RefreshTokenEntity;
import com.jkservice.authentication.repository.RefreshTokenRepository;
import com.jkservice.user.entity.UserEntity;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import(RefreshTokenService.class)
class RefreshTokenServiceIntegrationTest {

  @Container static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

  @Autowired private EntityManager entityManager;

  @Autowired private RefreshTokenService refreshTokenService;

  @Autowired private RefreshTokenRepository refreshTokenRepository;

  @Autowired private PlatformTransactionManager transactionManager;

  @Autowired private JdbcTemplate jdbcTemplate;

  @DynamicPropertySource
  static void configureDatasource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
    registry.add("spring.datasource.username", MYSQL::getUsername);
    registry.add("spring.datasource.password", MYSQL::getPassword);
  }

  @Test
  void shouldCreateAndPersistHashedRefreshToken() {
    UserEntity user = createUser("refresh-create@example.com");

    String rawToken = refreshTokenService.createRefreshToken(user.getId());

    entityManager.flush();
    entityManager.clear();

    String tokenHash = hashToken(rawToken);

    RefreshTokenEntity savedToken = refreshTokenRepository.findByTokenHash(tokenHash).orElseThrow();

    assertThat(rawToken).isNotBlank();
    assertThat(savedToken.getUserId()).isEqualTo(user.getId());
    assertThat(savedToken.getTokenHash()).isEqualTo(tokenHash);
    assertThat(savedToken.getTokenHash()).isNotEqualTo(rawToken);
    assertThat(savedToken.getTokenFamilyId()).isNotBlank();
    assertThat(savedToken.getExpiresAt()).isAfter(now());
    assertThat(savedToken.getRevokedAt()).isNull();
  }

  @Test
  void shouldRotateTokenAndPersistReplacementInSameFamily() {
    UserEntity user = createUser("refresh-rotate@example.com");

    String originalRawToken = "original-refresh-token";
    String familyId = UUID.randomUUID().toString();

    RefreshTokenEntity originalToken =
        createToken(user.getId(), originalRawToken, familyId, now().plusDays(30));

    entityManager.persist(originalToken);
    entityManager.flush();

    RefreshTokenService.RefreshTokenResult result =
        refreshTokenService.rotateRefreshToken(originalRawToken);

    entityManager.flush();
    entityManager.clear();

    RefreshTokenEntity savedOriginal =
        refreshTokenRepository.findByTokenHash(hashToken(originalRawToken)).orElseThrow();

    RefreshTokenEntity replacement =
        refreshTokenRepository.findByTokenHash(hashToken(result.refreshToken())).orElseThrow();

    assertThat(result.userId()).isEqualTo(user.getId());

    assertThat(savedOriginal.getRevokedAt()).isNotNull();
    assertThat(savedOriginal.getLastUsedAt()).isNotNull();
    assertThat(savedOriginal.getReplacedByTokenHash()).isEqualTo(replacement.getTokenHash());

    assertThat(replacement.getRevokedAt()).isNull();
    assertThat(replacement.getUserId()).isEqualTo(user.getId());
    assertThat(replacement.getTokenFamilyId()).isEqualTo(familyId);
    assertThat(replacement.getExpiresAt()).isAfter(now());
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void shouldCommitFamilyRevocationWhenRefreshTokenIsExpired() {
    String rawToken = "expired-refresh-token";
    String familyId = UUID.randomUUID().toString();

    persistExpiredToken(rawToken, familyId);

    assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken(rawToken))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("Refresh token has expired");

    Integer revokedCount =
        jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM refresh_tokens
            WHERE token_family_id = ?
              AND revoked_at IS NOT NULL
            """,
            Integer.class,
            familyId);

    Integer activeCount =
        jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM refresh_tokens
            WHERE token_family_id = ?
              AND revoked_at IS NULL
            """,
            Integer.class,
            familyId);

    assertThat(revokedCount).isEqualTo(1);
    assertThat(activeCount).isZero();
  }

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void shouldCommitEntireFamilyRevocationWhenRevokedTokenIsReused() {
    String reusedRawToken = "reused-refresh-token";
    String replacementRawToken = "replacement-refresh-token";
    String familyId = UUID.randomUUID().toString();

    persistReusedTokenFamily(reusedRawToken, replacementRawToken, familyId);

    assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken(reusedRawToken))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("reuse detected");

    Integer revokedCount =
        jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM refresh_tokens
            WHERE token_family_id = ?
              AND revoked_at IS NOT NULL
            """,
            Integer.class,
            familyId);

    Integer activeCount =
        jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM refresh_tokens
            WHERE token_family_id = ?
              AND revoked_at IS NULL
            """,
            Integer.class,
            familyId);

    assertThat(revokedCount).isEqualTo(2);
    assertThat(activeCount).isZero();
  }

  @Test
  void shouldRevokeOnlySuppliedRefreshTokenOnLogout() {
    UserEntity user = createUser("refresh-logout@example.com");

    String firstRawToken = "logout-first-token";
    String secondRawToken = "logout-second-token";
    String familyId = UUID.randomUUID().toString();

    entityManager.persist(createToken(user.getId(), firstRawToken, familyId, now().plusDays(30)));

    entityManager.persist(createToken(user.getId(), secondRawToken, familyId, now().plusDays(30)));

    entityManager.flush();

    refreshTokenService.revokeRefreshToken(firstRawToken);

    entityManager.flush();
    entityManager.clear();

    RefreshTokenEntity firstToken =
        refreshTokenRepository.findByTokenHash(hashToken(firstRawToken)).orElseThrow();

    RefreshTokenEntity secondToken =
        refreshTokenRepository.findByTokenHash(hashToken(secondRawToken)).orElseThrow();

    assertThat(firstToken.getRevokedAt()).isNotNull();
    assertThat(secondToken.getRevokedAt()).isNull();
  }

  private UserEntity createUser(String email) {
    UserEntity user = new UserEntity("Refresh Integration User", email, "test-password-hash");
    user.setActive(true);

    entityManager.persist(user);
    entityManager.flush();

    return user;
  }

  private RefreshTokenEntity createToken(
      Long userId, String rawToken, String familyId, LocalDateTime expiresAt) {

    RefreshTokenEntity token = new RefreshTokenEntity();
    token.setUserId(userId);
    token.setTokenHash(hashToken(rawToken));
    token.setTokenFamilyId(familyId);
    token.setExpiresAt(expiresAt);

    return token;
  }

  private void persistExpiredToken(String rawToken, String familyId) {
    TransactionTemplate template = new TransactionTemplate(transactionManager);

    template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

    template.execute(status -> {
      UserEntity user =
          new UserEntity("Expired Token User", "refresh-expired@example.com", "test-password-hash");
      user.setActive(true);
      entityManager.persist(user);
      entityManager.flush();

      RefreshTokenEntity token = createToken(user.getId(), rawToken, familyId, now().minusDays(1));

      entityManager.persist(token);
      entityManager.flush();

      return null;
    });
  }

  private void persistReusedTokenFamily(
      String reusedRawToken, String replacementRawToken, String familyId) {

    TransactionTemplate template = new TransactionTemplate(transactionManager);

    template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

    template.execute(status -> {
      UserEntity user =
          new UserEntity("Reused Token User", "refresh-reuse@example.com", "test-password-hash");
      user.setActive(true);
      entityManager.persist(user);
      entityManager.flush();

      RefreshTokenEntity reusedToken =
          createToken(user.getId(), reusedRawToken, familyId, now().plusDays(30));

      reusedToken.setRevokedAt(now().minusMinutes(1));
      reusedToken.setReplacedByTokenHash(hashToken(replacementRawToken));

      RefreshTokenEntity replacementToken =
          createToken(user.getId(), replacementRawToken, familyId, now().plusDays(30));

      entityManager.persist(reusedToken);
      entityManager.persist(replacementToken);
      entityManager.flush();

      return null;
    });
  }

  private String hashToken(String token) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (Exception exception) {
      throw new IllegalStateException("Unable to hash test token", exception);
    }
  }

  private LocalDateTime now() {
    return LocalDateTime.now(ZoneOffset.UTC);
  }
}
