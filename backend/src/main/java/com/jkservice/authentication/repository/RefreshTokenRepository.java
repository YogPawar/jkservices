package com.jkservice.authentication.repository;

import com.jkservice.authentication.entity.RefreshTokenEntity;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT token
      FROM RefreshTokenEntity token
      WHERE token.tokenHash = :tokenHash
      """)
  Optional<RefreshTokenEntity> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

  Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

  List<RefreshTokenEntity> findAllByTokenFamilyId(String tokenFamilyId);

  List<RefreshTokenEntity> findAllByUserId(Long userId);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      """
      UPDATE RefreshTokenEntity token
      SET token.revokedAt = :revokedAt
      WHERE token.tokenFamilyId = :familyId
        AND token.revokedAt IS NULL
      """)
  int revokeActiveTokensByFamily(
      @Param("familyId") String familyId, @Param("revokedAt") LocalDateTime revokedAt);
}
