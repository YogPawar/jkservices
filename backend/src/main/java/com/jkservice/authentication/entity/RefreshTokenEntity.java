package com.jkservice.authentication.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
    name = "refresh_tokens",
    uniqueConstraints = {
      @UniqueConstraint(name = "uk_refresh_tokens_hash", columnNames = "token_hash")
    },
    indexes = {
      @Index(name = "idx_refresh_tokens_user", columnList = "user_id"),
      @Index(name = "idx_refresh_tokens_family", columnList = "token_family_id"),
      @Index(name = "idx_refresh_tokens_expiry", columnList = "expires_at")
    })
public class RefreshTokenEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "token_hash", nullable = false, unique = true, columnDefinition = "CHAR(64)")
  private String tokenHash;

  @Column(name = "token_family_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
  private String tokenFamilyId;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "expires_at", nullable = false)
  private LocalDateTime expiresAt;

  @Column(name = "last_used_at")
  private LocalDateTime lastUsedAt;

  @Column(name = "revoked_at")
  private LocalDateTime revokedAt;

  @Column(name = "replaced_by_token_hash", columnDefinition = "CHAR(64)")
  private String replacedByTokenHash;

  @PrePersist
  protected void onCreate() {
    if (createdAt == null) {
      createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }
  }
}
