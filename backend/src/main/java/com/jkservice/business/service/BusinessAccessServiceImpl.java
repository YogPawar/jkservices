package com.jkservice.business.service;

import com.jkservice.authentication.dto.response.EffectiveBusinessAccessResponse;
import com.jkservice.authentication.dto.response.EffectiveOrganizationAccessResponse;
import com.jkservice.authentication.service.EffectiveAccessService;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BusinessAccessServiceImpl implements BusinessAccessService {

  private static final Set<String> ORGANIZATION_ADMIN_ROLES = Set.of("OWNER", "ADMIN");

  private static final Set<String> BUSINESS_WRITE_ROLES =
      Set.of("BUSINESS_ADMIN", "MANAGER", "OPERATOR");

  private static final String BUSINESS_ADMIN = "BUSINESS_ADMIN";

  private final UserRepository userRepository;
  private final EffectiveAccessService effectiveAccessService;

  public Long getCurrentUserId() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication.getName() == null
        || authentication.getName().isBlank()) {
      throw new AccessDeniedException("Authentication is required");
    }

    UserEntity user =
        userRepository
            .findByEmailIgnoreCase(authentication.getName())
            .filter(UserEntity::isActive)
            .orElseThrow(() -> new AccessDeniedException("Active authenticated user not found"));

    return user.getId();
  }

  public List<EffectiveOrganizationAccessResponse> getCurrentUserAccess() {
    return effectiveAccessService.resolveAccess(getCurrentUserId());
  }

  public void requireOrganizationAdmin(Long organizationId) {
    EffectiveOrganizationAccessResponse organization = findOrganizationAccess(organizationId);

    if (!ORGANIZATION_ADMIN_ROLES.contains(organization.organizationRole())) {
      throw new AccessDeniedException("Organization OWNER or ADMIN access is required");
    }
  }

  public Set<Long> getAccessibleBusinessIds(Long organizationId) {
    EffectiveOrganizationAccessResponse organization = findOrganizationAccess(organizationId);

    return organization.businesses().stream()
        .map(EffectiveBusinessAccessResponse::businessId)
        .collect(Collectors.toUnmodifiableSet());
  }

  public void requireBusinessReadAccess(Long organizationId, Long businessId) {
    EffectiveBusinessAccessResponse business = findBusinessAccess(organizationId, businessId);

    if (business == null) {
      throw new AccessDeniedException("You do not have access to this business");
    }
  }

  public void requireBusinessWriteAccess(Long organizationId, Long businessId) {
    EffectiveBusinessAccessResponse business = findBusinessAccess(organizationId, businessId);

    if (business == null) {
      throw new AccessDeniedException("You do not have access to this business");
    }

    // OWNER and ADMIN inherit organization-level access.
    if ("ORGANIZATION".equals(business.accessSource())) {
      return;
    }

    if (!BUSINESS_WRITE_ROLES.contains(business.businessRole())) {
      throw new AccessDeniedException("Your business role does not permit this operation");
    }
  }

  public void requireBusinessAdminAccess(Long organizationId, Long businessId) {
    EffectiveBusinessAccessResponse business = findBusinessAccess(organizationId, businessId);

    if (business == null) {
      throw new AccessDeniedException("You do not have access to this business");
    }

    if ("ORGANIZATION".equals(business.accessSource())) {
      return;
    }

    if (!BUSINESS_ADMIN.equals(business.businessRole())) {
      throw new AccessDeniedException("Business administrator access is required");
    }
  }

  public void requireBusinessReadAccess(Long businessId) {
    EffectiveBusinessAccessResponse business = findBusinessAccess(businessId);

    if (business == null) {
      throw new AccessDeniedException("You do not have access to this business");
    }
  }

  public void requireBusinessWriteAccess(Long businessId) {
    EffectiveBusinessAccessResponse business = findBusinessAccess(businessId);

    if (business == null) {
      throw new AccessDeniedException("You do not have access to this business");
    }

    if ("ORGANIZATION".equals(business.accessSource())) {
      return;
    }

    if (!BUSINESS_WRITE_ROLES.contains(business.businessRole())) {
      throw new AccessDeniedException("Your business role does not permit this operation");
    }
  }

  private EffectiveOrganizationAccessResponse findOrganizationAccess(Long organizationId) {

    return getCurrentUserAccess().stream()
        .filter(access -> access.organizationId().equals(organizationId))
        .findFirst()
        .orElseThrow(
            () -> new AccessDeniedException("You do not have access to this organization"));
  }

  private EffectiveBusinessAccessResponse findBusinessAccess(Long organizationId, Long businessId) {

    return findOrganizationAccess(organizationId).businesses().stream()
        .filter(business -> business.businessId().equals(businessId))
        .findFirst()
        .orElse(null);
  }

  private EffectiveBusinessAccessResponse findBusinessAccess(Long businessId) {

    return getCurrentUserAccess().stream()
        .flatMap(organization -> organization.businesses().stream())
        .filter(business -> business.businessId().equals(businessId))
        .findFirst()
        .orElse(null);
  }
}
