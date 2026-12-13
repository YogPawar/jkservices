package com.jkservice.authentication.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.jkservice.authentication.dto.response.EffectiveOrganizationAccessResponse;
import com.jkservice.business.entity.BusinessEntity;
import com.jkservice.business.entity.BusinessMemberEntity;
import com.jkservice.business.enums.BusinessMemberRole;
import com.jkservice.business.enums.BusinessMembershipStatus;
import com.jkservice.business.enums.BusinessType;
import com.jkservice.business.repository.BusinessMemberRepository;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.organization.entity.OrganizationMemberEntity;
import com.jkservice.organization.enums.OrganizationMembershipStatus;
import com.jkservice.organization.enums.OrganizationRole;
import com.jkservice.organization.repository.OrganizationMemberRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EffectiveAccessServiceTest {

  private static final Long USER_ID = 101L;
  private static final Long ORGANIZATION_ID = 10L;
  private static final Long ORGANIZATION_MEMBER_ID = 1001L;

  @Mock private OrganizationMemberRepository organizationMemberRepository;

  @Mock private BusinessMemberRepository businessMemberRepository;

  @Mock private BusinessRepository businessRepository;

  @InjectMocks private EffectiveAccessService effectiveAccessService;

  @Test
  void shouldReturnEmptyAccessWhenUserHasNoActiveOrganizationMemberships() {

    when(organizationMemberRepository.findAllByUserIdAndMembershipStatus(
            USER_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(List.of());

    List<EffectiveOrganizationAccessResponse> result =
        effectiveAccessService.resolveAccess(USER_ID);

    assertNotNull(result);
    assertTrue(result.isEmpty());

    verifyNoInteractions(businessMemberRepository, businessRepository);
  }

  @Test
  void shouldGrantAllActiveBusinessesToOrganizationOwner() {

    OrganizationMemberEntity membership = organizationMembership(OrganizationRole.OWNER);

    BusinessEntity business1 = business(101L, ORGANIZATION_ID);
    BusinessEntity business2 = business(102L, ORGANIZATION_ID);

    when(organizationMemberRepository.findAllByUserIdAndMembershipStatus(
            USER_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(List.of(membership));

    when(businessRepository.findAllByOrganizationIdInAndActiveTrue(List.of(ORGANIZATION_ID)))
        .thenReturn(List.of(business1, business2));

    when(businessMemberRepository.findAllByOrganizationMemberIdInAndMembershipStatus(
            List.of(ORGANIZATION_MEMBER_ID), BusinessMembershipStatus.ACTIVE.name()))
        .thenReturn(List.of());

    List<EffectiveOrganizationAccessResponse> result =
        effectiveAccessService.resolveAccess(USER_ID);

    assertEquals(1, result.size());

    EffectiveOrganizationAccessResponse organization = result.get(0);

    assertEquals(ORGANIZATION_ID, organization.organizationId());
    assertEquals("OWNER", organization.organizationRole());
    assertTrue(organization.accessAllBusinesses());
    assertEquals(2, organization.businesses().size());

    assertEquals("ORGANIZATION", organization.businesses().get(0).accessSource());

    assertNull(organization.businesses().get(0).businessRole());
  }

  @Test
  void shouldGrantAllActiveBusinessesToOrganizationAdmin() {

    OrganizationMemberEntity membership = organizationMembership(OrganizationRole.ADMIN);

    BusinessEntity activeBusiness = business(101L, ORGANIZATION_ID);

    when(organizationMemberRepository.findAllByUserIdAndMembershipStatus(
            USER_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(List.of(membership));

    when(businessRepository.findAllByOrganizationIdInAndActiveTrue(List.of(ORGANIZATION_ID)))
        .thenReturn(List.of(activeBusiness));

    when(businessMemberRepository.findAllByOrganizationMemberIdInAndMembershipStatus(
            List.of(ORGANIZATION_MEMBER_ID), BusinessMembershipStatus.ACTIVE.name()))
        .thenReturn(List.of());

    List<EffectiveOrganizationAccessResponse> result =
        effectiveAccessService.resolveAccess(USER_ID);

    assertEquals(1, result.size());
    assertTrue(result.get(0).accessAllBusinesses());
    assertEquals(1, result.get(0).businesses().size());

    assertEquals("ORGANIZATION", result.get(0).businesses().get(0).accessSource());
  }

  @Test
  void shouldReturnOnlyAssignedBusinessesForOrganizationMember() {

    OrganizationMemberEntity membership = organizationMembership(OrganizationRole.MEMBER);

    BusinessEntity assignedBusiness = business(101L, ORGANIZATION_ID);

    // Only stub the fields used by the resolver for an unassigned business.
    BusinessEntity unassignedBusiness = mock(BusinessEntity.class);

    when(unassignedBusiness.getId()).thenReturn(102L);
    when(unassignedBusiness.getOrganizationId()).thenReturn(ORGANIZATION_ID);

    BusinessMemberEntity assignment = mock(BusinessMemberEntity.class);

    when(assignment.getBusinessId()).thenReturn(101L);
    when(assignment.getOrganizationMemberId()).thenReturn(ORGANIZATION_MEMBER_ID);
    when(assignment.getRole()).thenReturn(BusinessMemberRole.MANAGER.name());

    when(organizationMemberRepository.findAllByUserIdAndMembershipStatus(
            USER_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(List.of(membership));

    when(businessRepository.findAllByOrganizationIdInAndActiveTrue(List.of(ORGANIZATION_ID)))
        .thenReturn(List.of(assignedBusiness, unassignedBusiness));

    when(businessMemberRepository.findAllByOrganizationMemberIdInAndMembershipStatus(
            List.of(ORGANIZATION_MEMBER_ID), BusinessMembershipStatus.ACTIVE.name()))
        .thenReturn(List.of(assignment));

    List<EffectiveOrganizationAccessResponse> result =
        effectiveAccessService.resolveAccess(USER_ID);

    assertEquals(1, result.size());

    EffectiveOrganizationAccessResponse organization = result.get(0);

    assertFalse(organization.accessAllBusinesses());
    assertEquals(1, organization.businesses().size());

    assertEquals(101L, organization.businesses().get(0).businessId());
    assertEquals("MANAGER", organization.businesses().get(0).businessRole());
    assertEquals("BUSINESS", organization.businesses().get(0).accessSource());
  }

  @Test
  void shouldIgnoreInvalidBusinessRoles() {

    OrganizationMemberEntity membership = organizationMembership(OrganizationRole.MEMBER);

    BusinessEntity activeBusiness = mock(BusinessEntity.class);

    when(activeBusiness.getId()).thenReturn(101L);
    when(activeBusiness.getOrganizationId()).thenReturn(ORGANIZATION_ID);

    BusinessMemberEntity assignment = mock(BusinessMemberEntity.class);

    // Required for grouping assignments by organization membership.
    when(assignment.getOrganizationMemberId()).thenReturn(ORGANIZATION_MEMBER_ID);

    // Invalid role must be rejected.
    when(assignment.getRole()).thenReturn("INVALID_ROLE");

    when(organizationMemberRepository.findAllByUserIdAndMembershipStatus(
            USER_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(List.of(membership));

    when(businessRepository.findAllByOrganizationIdInAndActiveTrue(List.of(ORGANIZATION_ID)))
        .thenReturn(List.of(activeBusiness));

    when(businessMemberRepository.findAllByOrganizationMemberIdInAndMembershipStatus(
            List.of(ORGANIZATION_MEMBER_ID), BusinessMembershipStatus.ACTIVE.name()))
        .thenReturn(List.of(assignment));

    List<EffectiveOrganizationAccessResponse> result =
        effectiveAccessService.resolveAccess(USER_ID);

    assertEquals(1, result.size());
    assertTrue(result.get(0).businesses().isEmpty());
  }

  private OrganizationMemberEntity organizationMembership(OrganizationRole role) {
    OrganizationMemberEntity membership = mock(OrganizationMemberEntity.class);

    when(membership.getId()).thenReturn(ORGANIZATION_MEMBER_ID);
    when(membership.getOrganizationId()).thenReturn(ORGANIZATION_ID);
    when(membership.getRole()).thenReturn(role);

    return membership;
  }

  private BusinessEntity business(Long businessId, Long organizationId) {

    BusinessEntity business = mock(BusinessEntity.class);

    when(business.getId()).thenReturn(businessId);
    when(business.getOrganizationId()).thenReturn(organizationId);
    when(business.getBusinessName()).thenReturn("Test Business " + businessId);
    when(business.getBusinessType()).thenReturn(BusinessType.FARMING_SERVICES.name());
    when(business.getBusinessCode()).thenReturn("BUS-" + businessId);

    return business;
  }
}
