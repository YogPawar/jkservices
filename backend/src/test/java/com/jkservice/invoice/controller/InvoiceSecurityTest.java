package com.jkservice.invoice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jkservice.authentication.security.JwtAuthenticationFilter;
import com.jkservice.authentication.security.JwtProperties;
import com.jkservice.authentication.service.CustomUserDetailsService;
import com.jkservice.authentication.service.JwtService;
import com.jkservice.config.SecurityConfig;
import com.jkservice.invoice.dto.request.CreateInvoiceRequest;
import com.jkservice.invoice.service.InvoiceService;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InvoiceController.class)
@Import({
  SecurityConfig.class,
  JwtAuthenticationFilter.class,
  JwtService.class,
  CustomUserDetailsService.class
})
class InvoiceSecurityTest {

  private static final Long BUSINESS_ID = 10L;
  private static final String EMAIL = "user@example.com";

  private static final String JWT_SECRET =
      Base64.getEncoder()
          .encodeToString("01234567890123456789012345678901".getBytes(StandardCharsets.UTF_8));

  @Autowired private MockMvc mockMvc;

  @Autowired private JwtService jwtService;

  @MockitoBean private JwtProperties jwtProperties;

  @MockitoBean private UserRepository userRepository;

  @MockitoBean private InvoiceService invoiceService;

  @MockitoBean private PasswordEncoder passwordEncoder;

  @BeforeEach
  void setUp() {
    when(jwtProperties.getSecret()).thenReturn(JWT_SECRET);
    when(jwtProperties.getAccessTokenExpirationMs()).thenReturn(900000L);
  }

  @Test
  void shouldReturn401WhenAuthorizationHeaderIsMissing() throws Exception {

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest()))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void shouldReturn401WhenJwtIsMalformed() throws Exception {

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .header("Authorization", "Bearer invalid-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest()))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void shouldReturn401WhenJwtHasInvalidSignature() throws Exception {

    String invalidToken =
        Jwts.builder()
            .subject(EMAIL)
            .signWith(
                Keys.hmacShaKeyFor(
                    "another-secret-key-that-is-32-bytes".getBytes(StandardCharsets.UTF_8)))
            .compact();

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .header("Authorization", "Bearer " + invalidToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest()))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(invoiceService);
    verifyNoInteractions(userRepository);
  }

  @Test
  void shouldReturn401WhenJwtIsExpired() throws Exception {

    when(jwtProperties.getAccessTokenExpirationMs()).thenReturn(-1000L);

    String expiredToken = jwtService.generateAccessToken(EMAIL);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .header("Authorization", "Bearer " + expiredToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest()))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void shouldAllowRequestWhenJwtIsValidAndUserIsActive() throws Exception {

    UserEntity user = activeUser();

    when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));

    String accessToken = jwtService.generateAccessToken(EMAIL);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest()))
        .andExpect(status().isCreated());

    verify(invoiceService).createInvoice(eq(BUSINESS_ID), any(CreateInvoiceRequest.class));
  }

  @Test
  void shouldReturn401WhenJwtBelongsToInactiveUser() throws Exception {

    UserEntity user = inactiveUser();

    when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));

    String accessToken = jwtService.generateAccessToken(EMAIL);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest()))
        .andExpect(status().isUnauthorized());

    verifyNoInteractions(invoiceService);
  }

  private UserEntity activeUser() {
    UserEntity user = org.mockito.Mockito.mock(UserEntity.class);

    when(user.getEmail()).thenReturn(EMAIL);
    when(user.getPasswordHash()).thenReturn("encoded-password");
    when(user.isActive()).thenReturn(true);

    return user;
  }

  private UserEntity inactiveUser() {
    UserEntity user = org.mockito.Mockito.mock(UserEntity.class);

    when(user.getEmail()).thenReturn(EMAIL);
    when(user.getPasswordHash()).thenReturn("encoded-password");
    when(user.isActive()).thenReturn(false);

    return user;
  }

  private String validRequest() {
    return """
    {
      "farmerId": 201,
      "invoiceDate": "2026-12-20",
      "workEntryItemIds": [301],
      "manualItems": [],
      "discountAmount": 0,
      "adjustmentAmount": 0,
      "taxAmount": 0
    }
    """;
  }


}
