package com.jkservice.authentication.service;

import com.jkservice.authentication.security.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtService {

  private final JwtProperties jwtProperties;

  public String generateAccessToken(String email) {
    Instant now = Instant.now();
    Instant expiration = now.plusMillis(jwtProperties.getAccessTokenExpirationMs());

    return Jwts.builder()
        .subject(email)
        .issuedAt(Date.from(now))
        .expiration(Date.from(expiration))
        .signWith(getSigningKey())
        .compact();
  }

  public String extractUsername(String token) {
    return extractAllClaims(token).getSubject();
  }

  public boolean isTokenValid(String token, String email) {
    try {
      Claims claims = extractAllClaims(token);

      return email.equalsIgnoreCase(claims.getSubject())
          && claims.getExpiration().after(new Date());
    } catch (JwtException | IllegalArgumentException exception) {
      return false;
    }
  }

  private Claims extractAllClaims(String token) {
    return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
  }

  private SecretKey getSigningKey() {
    String secret = jwtProperties.getSecret();

    if (secret == null || secret.isBlank()) {
      throw new IllegalStateException("JWT_SECRET environment variable is not configured");
    }

    return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
  }
}
