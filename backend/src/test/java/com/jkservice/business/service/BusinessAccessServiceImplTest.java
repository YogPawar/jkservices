package com.jkservice.business.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.jkservice.authentication.dto.response.EffectiveBusinessAccessResponse;
import com.jkservice.authentication.dto.response.EffectiveOrganizationAccessResponse;
import com.jkservice.authentication.service.EffectiveAccessService;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class BusinessAccessServiceImplTest {

  private static final Long USER_ID = 1L;
  private static final Long ORGANIZATION_ID = 10L;
  private static final Long BUSINESS_ID = 100L;
  private static final Long OTHER_BUSINESS_ID = 200L;

  @Mock private UserRepository userRepository;

  @Mock private EffectiveAccessService effectiveAccessService;

  @InjectMocks private BusinessAccessServiceImpl businessAccessService;

  @BeforeEach
  void setUp() {
    authenticateAsUser();
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  // -------------------------------------------------------------------------
  // Current user
  // -------------------------------------------------------------------------

  @Test
  void getCurrentUserId_shouldReturnActiveUserId() {
    mockActiveUser();

    assertThat(businessAccessService.getCurrentUserId()).isEqualTo(USER_ID);

    verify(userRepository).findByEmailIgnoreCase("user@test.com");
  }

  @Test
  void getCurrentUserId_shouldThrowWhenAuthenticationIsMissing() {
    SecurityContextHolder.clearContext();

    assertThatThrownBy(() -> businessAccessService.getCurrentUserId())
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Authentication is required");

    verifyNoInteractions(userRepository);
  }

  @Test
  void getCurrentUserId_shouldThrowWhenAuthenticationIsNotAuthenticated() {
    Authentication authentication =
        new UsernamePasswordAuthenticationToken("user@test.com", "password");

    setAuthentication(authentication);

    assertThatThrownBy(() -> businessAccessService.getCurrentUserId())
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Authentication is required");

    verifyNoInteractions(userRepository);
  }

  @Test
  void getCurrentUserId_shouldThrowWhenPrincipalNameIsBlank() {
    Authentication authentication =
        new UsernamePasswordAuthenticationToken(" ", "password", List.of());

    setAuthentication(authentication);

    assertThatThrownBy(() -> businessAccessService.getCurrentUserId())
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Authentication is required");

    verifyNoInteractions(userRepository);
  }

  @Test
  void getCurrentUserId_shouldThrowWhenUserDoesNotExist() {
    authenticateAsUser();

    when(userRepository.findByEmailIgnoreCase("user@test.com")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> businessAccessService.getCurrentUserId())
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Active authenticated user not found");
  }

  @Test
  void getCurrentUserId_shouldThrowWhenUserIsInactive() {
    authenticateAsUser();

    UserEntity user = mock(UserEntity.class);
    when(user.isActive()).thenReturn(false);

    when(userRepository.findByEmailIgnoreCase("user@test.com")).thenReturn(Optional.of(user));

    assertThatThrownBy(() -> businessAccessService.getCurrentUserId())
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Active authenticated user not found");
  }

  // -------------------------------------------------------------------------
  // Current user access
  // -------------------------------------------------------------------------

  @Test
  void getCurrentUserAccess_shouldResolveAccessForCurrentUser() {
    mockActiveUser();

    List<EffectiveOrganizationAccessResponse> expected =
        List.of(organizationAccess("OWNER", true, business(BUSINESS_ID, null, "ORGANIZATION")));

    when(effectiveAccessService.resolveAccess(USER_ID)).thenReturn(expected);

    assertThat(businessAccessService.getCurrentUserAccess()).isEqualTo(expected);

    verify(effectiveAccessService).resolveAccess(USER_ID);
  }

  // -------------------------------------------------------------------------
  // Organization permissions
  // -------------------------------------------------------------------------

  @Test
  void requireOrganizationAdmin_shouldAllowOwner() {
    mockAccess(organizationAccess("OWNER", true));

    businessAccessService.requireOrganizationAdmin(ORGANIZATION_ID);
  }

  @Test
  void requireOrganizationAdmin_shouldAllowAdmin() {
    mockAccess(organizationAccess("ADMIN", true));

    businessAccessService.requireOrganizationAdmin(ORGANIZATION_ID);
  }

  @Test
  void requireOrganizationAdmin_shouldRejectMember() {
    mockAccess(organizationAccess("MEMBER", false));

    assertThatThrownBy(() -> businessAccessService.requireOrganizationAdmin(ORGANIZATION_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Organization OWNER or ADMIN access is required");
  }

  @Test
  void requireOrganizationAdmin_shouldRejectUserWithoutOrganizationAccess() {
    mockAccess();

    assertThatThrownBy(() -> businessAccessService.requireOrganizationAdmin(ORGANIZATION_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("You do not have access to this organization");
  }

  // -------------------------------------------------------------------------
  // Accessible businesses
  // -------------------------------------------------------------------------

  @Test
  void getAccessibleBusinessIds_shouldReturnOnlyAccessibleBusinessIds() {
    mockAccess(
        organizationAccess(
            "MEMBER",
            false,
            business(BUSINESS_ID, "VIEWER", "BUSINESS"),
            business(OTHER_BUSINESS_ID, "MANAGER", "BUSINESS")));

    assertThat(businessAccessService.getAccessibleBusinessIds(ORGANIZATION_ID))
        .containsExactlyInAnyOrder(BUSINESS_ID, OTHER_BUSINESS_ID);
  }

  @Test
  void getAccessibleBusinessIds_shouldReturnEmptySetWhenNoBusinessesAreAssigned() {
    mockAccess(organizationAccess("MEMBER", false));

    assertThat(businessAccessService.getAccessibleBusinessIds(ORGANIZATION_ID)).isEmpty();
  }

  // -------------------------------------------------------------------------
  // Business read permissions
  // -------------------------------------------------------------------------

  @Test
  void requireBusinessReadAccess_shouldAllowOrganizationOwner() {
    mockAccess(organizationAccess("OWNER", true, business(BUSINESS_ID, null, "ORGANIZATION")));

    businessAccessService.requireBusinessReadAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessReadAccess_shouldAllowViewer() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "VIEWER", "BUSINESS")));

    businessAccessService.requireBusinessReadAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessReadAccess_shouldRejectUnassignedBusiness() {
    mockAccess(organizationAccess("MEMBER", false));

    assertThatThrownBy(
            () -> businessAccessService.requireBusinessReadAccess(ORGANIZATION_ID, BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("You do not have access to this business");
  }

  @Test
  void requireBusinessReadAccess_shouldRejectBusinessFromAnotherOrganization() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "VIEWER", "BUSINESS")));

    assertThatThrownBy(() -> businessAccessService.requireBusinessReadAccess(999L, BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("You do not have access to this organization");
  }

  // -------------------------------------------------------------------------
  // Business write permissions
  // -------------------------------------------------------------------------

  @Test
  void requireBusinessWriteAccess_shouldAllowOrganizationAdmin() {
    mockAccess(organizationAccess("ADMIN", true, business(BUSINESS_ID, null, "ORGANIZATION")));

    businessAccessService.requireBusinessWriteAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessWriteAccess_shouldAllowBusinessAdmin() {
    mockAccess(
        organizationAccess("MEMBER", false, business(BUSINESS_ID, "BUSINESS_ADMIN", "BUSINESS")));

    businessAccessService.requireBusinessWriteAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessWriteAccess_shouldAllowManager() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "MANAGER", "BUSINESS")));

    businessAccessService.requireBusinessWriteAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessWriteAccess_shouldAllowOperator() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "OPERATOR", "BUSINESS")));

    businessAccessService.requireBusinessWriteAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessWriteAccess_shouldRejectViewer() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "VIEWER", "BUSINESS")));

    assertThatThrownBy(
            () -> businessAccessService.requireBusinessWriteAccess(ORGANIZATION_ID, BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Your business role does not permit this operation");
  }

  @Test
  void requireBusinessWriteAccess_shouldRejectUnassignedBusiness() {
    mockAccess(organizationAccess("MEMBER", false));

    assertThatThrownBy(
            () -> businessAccessService.requireBusinessWriteAccess(ORGANIZATION_ID, BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("You do not have access to this business");
  }

  // -------------------------------------------------------------------------
  // Business admin permissions
  // -------------------------------------------------------------------------

  @Test
  void requireBusinessAdminAccess_shouldAllowOrganizationOwner() {
    mockAccess(organizationAccess("OWNER", true, business(BUSINESS_ID, null, "ORGANIZATION")));

    businessAccessService.requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessAdminAccess_shouldAllowBusinessAdmin() {
    mockAccess(
        organizationAccess("MEMBER", false, business(BUSINESS_ID, "BUSINESS_ADMIN", "BUSINESS")));

    businessAccessService.requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID);
  }

  @Test
  void requireBusinessAdminAccess_shouldRejectManager() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "MANAGER", "BUSINESS")));

    assertThatThrownBy(
            () -> businessAccessService.requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Business administrator access is required");
  }

  @Test
  void requireBusinessAdminAccess_shouldRejectOperator() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "OPERATOR", "BUSINESS")));

    assertThatThrownBy(
            () -> businessAccessService.requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Business administrator access is required");
  }

  @Test
  void requireBusinessAdminAccess_shouldRejectViewer() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "VIEWER", "BUSINESS")));

    assertThatThrownBy(
            () -> businessAccessService.requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Business administrator access is required");
  }

  // -------------------------------------------------------------------------
  // Business ID-only overloads
  // -------------------------------------------------------------------------

  @Test
  void requireBusinessReadAccessByBusinessId_shouldAllowAssignedViewer() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "VIEWER", "BUSINESS")));

    businessAccessService.requireBusinessReadAccess(BUSINESS_ID);
  }

  @Test
  void requireBusinessReadAccessByBusinessId_shouldRejectUnassignedBusiness() {
    mockAccess(organizationAccess("MEMBER", false));

    assertThatThrownBy(() -> businessAccessService.requireBusinessReadAccess(BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("You do not have access to this business");
  }

  @Test
  void requireBusinessWriteAccessByBusinessId_shouldAllowOperator() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "OPERATOR", "BUSINESS")));

    businessAccessService.requireBusinessWriteAccess(BUSINESS_ID);
  }

  @Test
  void requireBusinessWriteAccessByBusinessId_shouldRejectViewer() {
    mockAccess(organizationAccess("MEMBER", false, business(BUSINESS_ID, "VIEWER", "BUSINESS")));

    assertThatThrownBy(() -> businessAccessService.requireBusinessWriteAccess(BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class)
        .hasMessage("Your business role does not permit this operation");
  }

  @Test
  void requireBusinessWriteAccessByBusinessId_shouldAllowOrganizationAccess() {
    mockAccess(organizationAccess("ADMIN", true, business(BUSINESS_ID, null, "ORGANIZATION")));

    businessAccessService.requireBusinessWriteAccess(BUSINESS_ID);
  }

  // -------------------------------------------------------------------------
  // Test helpers
  // -------------------------------------------------------------------------

  private void mockActiveUser() {
    UserEntity user = mock(UserEntity.class);

    when(user.isActive()).thenReturn(true);
    when(user.getId()).thenReturn(USER_ID);

    when(userRepository.findByEmailIgnoreCase("user@test.com")).thenReturn(Optional.of(user));
  }

  private void authenticateAsUser() {
    Authentication authentication =
        new UsernamePasswordAuthenticationToken("user@test.com", "password", List.of());

    setAuthentication(authentication);
  }

  private void setAuthentication(Authentication authentication) {
    SecurityContext securityContext = SecurityContextHolder.createEmptyContext();

    securityContext.setAuthentication(authentication);
    SecurityContextHolder.setContext(securityContext);
  }

  private void mockAccess(EffectiveOrganizationAccessResponse... organizations) {

    mockActiveUser();

    when(effectiveAccessService.resolveAccess(USER_ID)).thenReturn(List.of(organizations));
  }

  private EffectiveOrganizationAccessResponse organizationAccess(
      String organizationRole,
      boolean accessAllBusinesses,
      EffectiveBusinessAccessResponse... businesses) {

    return new EffectiveOrganizationAccessResponse(
        ORGANIZATION_ID, organizationRole, accessAllBusinesses, List.of(businesses));
  }

  private EffectiveBusinessAccessResponse business(
      Long businessId, String businessRole, String accessSource) {

    return new EffectiveBusinessAccessResponse(
        businessId, "Test Business", "FARMING_SERVICES", "TEST001", businessRole, accessSource);
  }
}
