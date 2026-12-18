package com.jkservice.authentication.service;

import com.jkservice.authentication.dto.request.LoginRequest;
import com.jkservice.authentication.dto.response.AuthenticatedUserResponse;
import com.jkservice.authentication.dto.response.LoginResponse;
import com.jkservice.authentication.security.JwtProperties;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

  private final AuthenticationManager authenticationManager;
  private final UserRepository userRepository;
  private final JwtService jwtService;
  private final JwtProperties jwtProperties;
  private final EffectiveAccessService effectiveAccessService;
  private final RefreshTokenService refreshTokenService;

  public LoginResult login(LoginRequest request) {

    String email = request.email().trim().toLowerCase(Locale.ROOT);

    try {
      authenticationManager.authenticate(
          new UsernamePasswordAuthenticationToken(email, request.password()));
    } catch (AuthenticationException exception) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    UserEntity user =
        userRepository
            .findByEmailIgnoreCase(email)
            .filter(UserEntity::isActive)
            .orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

    String accessToken = jwtService.generateAccessToken(user.getEmail());

    String refreshToken = refreshTokenService.createRefreshToken(user.getId());

    LoginResponse response =
        new LoginResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            accessToken,
            "Bearer",
            jwtProperties.getAccessTokenExpirationMs() / 1000);

    return new LoginResult(response, refreshToken);
  }

  @Transactional(readOnly = true)
  public AuthenticatedUserResponse getCurrentUser(String email) {

    UserEntity user =
        userRepository
            .findByEmailIgnoreCase(email)
            .filter(UserEntity::isActive)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "User is not authenticated or is inactive"));

    return new AuthenticatedUserResponse(
        user.getId(),
        user.getFullName(),
        user.getEmail(),
        effectiveAccessService.resolveAccess(user.getId()));
  }

  public record LoginResult(LoginResponse response, String refreshToken) {}
}
