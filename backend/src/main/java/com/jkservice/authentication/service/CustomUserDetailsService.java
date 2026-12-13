package com.jkservice.authentication.service;

import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

  private final UserRepository userRepository;

  @Override
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

    String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

    UserEntity user =
        userRepository
            .findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));

    return User.withUsername(user.getEmail())
        .password(user.getPasswordHash())
        .authorities("ROLE_USER")
        .disabled(!user.isActive())
        .build();
  }
}
