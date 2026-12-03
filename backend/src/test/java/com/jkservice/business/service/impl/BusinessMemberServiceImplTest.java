package com.jkservice.business.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.jkservice.business.dto.request.AssignBusinessMemberRequest;
import com.jkservice.business.dto.request.UpdateBusinessMemberRequest;
import com.jkservice.business.dto.response.BusinessMemberResponse;
import com.jkservice.business.entity.BusinessMemberEntity;
import com.jkservice.business.enums.BusinessMemberRole;
import com.jkservice.business.enums.BusinessMembershipStatus;
import com.jkservice.business.mapper.BusinessMemberMapper;
import com.jkservice.business.repository.BusinessMemberRepository;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.common.exception.DuplicateResourceException;
import com.jkservice.common.exception.ResourceNotFoundException;
import com.jkservice.logging.audit.service.AuditLogService;
import com.jkservice.organization.entity.OrganizationMemberEntity;
import com.jkservice.organization.enums.OrganizationMembershipStatus;
import com.jkservice.organization.repository.OrganizationMemberRepository;
import com.jkservice.user.entity.UserEntity;
import com.jkservice.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BusinessMemberServiceImplTest {

  private static final Long ORGANIZATION_ID = 1L;
  private static final Long BUSINESS_ID = 10L;
  private static final Long ORGANIZATION_MEMBER_ID = 20L;
  private static final Long BUSINESS_MEMBER_ID = 30L;
  private static final Long USER_ID = 5L;

  @Mock private BusinessMemberRepository businessMemberRepository;

  @Mock private BusinessRepository businessRepository;

  @Mock private OrganizationMemberRepository organizationMemberRepository;

  @Mock private UserRepository userRepository;

  @Mock private BusinessMemberMapper businessMemberMapper;

  @Mock private AuditLogService auditLogService;

  @InjectMocks private BusinessMemberServiceImpl businessMemberService;

  private OrganizationMemberEntity organizationMember;
  private BusinessMemberEntity businessMember;
  private UserEntity user;
  private BusinessMemberResponse response;

  @BeforeEach
  void setUp() {
    organizationMember = new OrganizationMemberEntity();
    organizationMember.setId(ORGANIZATION_MEMBER_ID);
    organizationMember.setOrganizationId(ORGANIZATION_ID);
    organizationMember.setUserId(USER_ID);

    user = new UserEntity();
    user.setId(USER_ID);
    user.setFullName("Test User");
    user.setEmail("test@example.com");

    businessMember = createBusinessMember();

    response = createResponse(BusinessMemberRole.MANAGER, BusinessMembershipStatus.ACTIVE);
  }

  @Test
  void assignMember_shouldAssignActiveOrganizationMember() {
    AssignBusinessMemberRequest request =
        new AssignBusinessMemberRequest(ORGANIZATION_MEMBER_ID, BusinessMemberRole.MANAGER);

    mockValidBusiness();

    when(organizationMemberRepository.findByIdAndOrganizationIdAndMembershipStatus(
            ORGANIZATION_MEMBER_ID, ORGANIZATION_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(Optional.of(organizationMember));

    when(businessMemberRepository.existsByOrganizationIdAndBusinessIdAndOrganizationMemberId(
            ORGANIZATION_ID, BUSINESS_ID, ORGANIZATION_MEMBER_ID))
        .thenReturn(false);

    when(businessMemberRepository.save(any(BusinessMemberEntity.class)))
        .thenAnswer(invocation -> {
          BusinessMemberEntity entity = invocation.getArgument(0);
          entity.setId(BUSINESS_MEMBER_ID);
          return entity;
        });

    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
    when(businessMemberMapper.toResponse(any(BusinessMemberEntity.class), eq(user)))
        .thenReturn(response);

    BusinessMemberResponse result =
        businessMemberService.assignMember(ORGANIZATION_ID, BUSINESS_ID, request);

    assertNotNull(result);
    assertEquals(BUSINESS_MEMBER_ID, result.id());
    assertEquals("Test User", result.fullName());
    assertEquals("test@example.com", result.email());
    assertEquals(BusinessMemberRole.MANAGER, result.role());

    verify(businessMemberRepository)
        .save(
            argThat(entity ->
                entity.getOrganizationId().equals(ORGANIZATION_ID)
                    && entity.getBusinessId().equals(BUSINESS_ID)
                    && entity.getOrganizationMemberId().equals(ORGANIZATION_MEMBER_ID)
                    && entity.getRole().equals("MANAGER")
                    && entity.getMembershipStatus().equals("ACTIVE")));

    verify(auditLogService)
        .record(
            eq(ORGANIZATION_ID),
            eq(BUSINESS_ID),
            isNull(),
            eq("BUSINESS_MEMBER_ASSIGNED"),
            eq("BUSINESS_MEMBER"),
            eq(BUSINESS_MEMBER_ID.toString()),
            contains("MANAGER"));
  }

  @Test
  void assignMember_shouldRejectUnknownBusiness() {
    AssignBusinessMemberRequest request =
        new AssignBusinessMemberRequest(ORGANIZATION_MEMBER_ID, BusinessMemberRole.MANAGER);

    when(businessRepository.findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () -> businessMemberService.assignMember(ORGANIZATION_ID, BUSINESS_ID, request));

    verifyNoInteractions(organizationMemberRepository);
    verify(businessMemberRepository, never()).save(any());
  }

  @Test
  void assignMember_shouldRejectInactiveOrMissingOrganizationMember() {
    AssignBusinessMemberRequest request =
        new AssignBusinessMemberRequest(ORGANIZATION_MEMBER_ID, BusinessMemberRole.MANAGER);

    mockValidBusiness();

    when(organizationMemberRepository.findByIdAndOrganizationIdAndMembershipStatus(
            ORGANIZATION_MEMBER_ID, ORGANIZATION_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () -> businessMemberService.assignMember(ORGANIZATION_ID, BUSINESS_ID, request));

    verify(businessMemberRepository, never()).save(any());
  }

  @Test
  void assignMember_shouldRejectDuplicateAssignment() {
    AssignBusinessMemberRequest request =
        new AssignBusinessMemberRequest(ORGANIZATION_MEMBER_ID, BusinessMemberRole.MANAGER);

    mockValidBusiness();

    when(organizationMemberRepository.findByIdAndOrganizationIdAndMembershipStatus(
            ORGANIZATION_MEMBER_ID, ORGANIZATION_ID, OrganizationMembershipStatus.ACTIVE))
        .thenReturn(Optional.of(organizationMember));

    when(businessMemberRepository.existsByOrganizationIdAndBusinessIdAndOrganizationMemberId(
            ORGANIZATION_ID, BUSINESS_ID, ORGANIZATION_MEMBER_ID))
        .thenReturn(true);

    assertThrows(
        DuplicateResourceException.class,
        () -> businessMemberService.assignMember(ORGANIZATION_ID, BUSINESS_ID, request));

    verify(businessMemberRepository, never()).save(any());
    verifyNoInteractions(userRepository);
  }

  @Test
  void getMembers_shouldReturnBusinessMembersWithUserDetails() {
    mockValidBusiness();

    when(businessMemberRepository.findAllByOrganizationIdAndBusinessIdOrderByIdAsc(
            ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(List.of(businessMember));

    when(organizationMemberRepository.findAllById(Set.of(ORGANIZATION_MEMBER_ID)))
        .thenReturn(List.of(organizationMember));

    when(userRepository.findAllById(Set.of(USER_ID))).thenReturn(List.of(user));

    when(businessMemberMapper.toResponse(businessMember, user)).thenReturn(response);

    List<BusinessMemberResponse> result =
        businessMemberService.getMembers(ORGANIZATION_ID, BUSINESS_ID);

    assertEquals(1, result.size());
    assertEquals(BUSINESS_MEMBER_ID, result.get(0).id());
    assertEquals("Test User", result.get(0).fullName());
    assertEquals("test@example.com", result.get(0).email());

    verify(organizationMemberRepository).findAllById(Set.of(ORGANIZATION_MEMBER_ID));
    verify(userRepository).findAllById(Set.of(USER_ID));
    verify(businessMemberMapper).toResponse(businessMember, user);
  }

  @Test
  void getMembers_shouldReturnEmptyListWhenNoMembersExist() {
    mockValidBusiness();

    when(businessMemberRepository.findAllByOrganizationIdAndBusinessIdOrderByIdAsc(
            ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(List.of());

    List<BusinessMemberResponse> result =
        businessMemberService.getMembers(ORGANIZATION_ID, BUSINESS_ID);

    assertTrue(result.isEmpty());

    verifyNoInteractions(organizationMemberRepository);
    verifyNoInteractions(userRepository);
    verifyNoInteractions(businessMemberMapper);
  }

  @Test
  void getMember_shouldReturnMemberWithUserDetails() {
    mockValidBusiness();
    mockSingleMemberLookup();

    when(businessMemberMapper.toResponse(businessMember, user)).thenReturn(response);

    BusinessMemberResponse result =
        businessMemberService.getMember(ORGANIZATION_ID, BUSINESS_ID, BUSINESS_MEMBER_ID);

    assertEquals(BUSINESS_MEMBER_ID, result.id());
    assertEquals("Test User", result.fullName());
    assertEquals("test@example.com", result.email());
  }

  @Test
  void getMember_shouldRejectMemberFromAnotherBusinessOrOrganization() {
    mockValidBusiness();

    when(businessMemberRepository.findByIdAndOrganizationIdAndBusinessId(
            BUSINESS_MEMBER_ID, ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () -> businessMemberService.getMember(ORGANIZATION_ID, BUSINESS_ID, BUSINESS_MEMBER_ID));

    verifyNoInteractions(organizationMemberRepository);
    verifyNoInteractions(userRepository);
  }

  @Test
  void updateMember_shouldUpdateRoleAndStatus() {
    UpdateBusinessMemberRequest request =
        new UpdateBusinessMemberRequest(
            BusinessMemberRole.OPERATOR, BusinessMembershipStatus.SUSPENDED);

    mockValidBusiness();

    when(businessMemberRepository.findByIdAndOrganizationIdAndBusinessId(
            BUSINESS_MEMBER_ID, ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(Optional.of(businessMember));

    when(businessMemberRepository.save(businessMember)).thenReturn(businessMember);

    mockSingleMemberUserLookup();

    BusinessMemberResponse updatedResponse =
        createResponse(BusinessMemberRole.OPERATOR, BusinessMembershipStatus.SUSPENDED);

    when(businessMemberMapper.toResponse(businessMember, user)).thenReturn(updatedResponse);

    BusinessMemberResponse result =
        businessMemberService.updateMember(
            ORGANIZATION_ID, BUSINESS_ID, BUSINESS_MEMBER_ID, request);

    assertEquals(BusinessMemberRole.OPERATOR, result.role());
    assertEquals(BusinessMembershipStatus.SUSPENDED, result.membershipStatus());
    assertEquals("Test User", result.fullName());
    assertEquals("test@example.com", result.email());

    verify(auditLogService)
        .record(
            eq(ORGANIZATION_ID),
            eq(BUSINESS_ID),
            isNull(),
            eq("BUSINESS_MEMBER_UPDATED"),
            eq("BUSINESS_MEMBER"),
            eq(BUSINESS_MEMBER_ID.toString()),
            contains("OPERATOR"));
  }

  @Test
  void updateMember_shouldRejectUnknownMember() {
    UpdateBusinessMemberRequest request =
        new UpdateBusinessMemberRequest(
            BusinessMemberRole.OPERATOR, BusinessMembershipStatus.ACTIVE);

    mockValidBusiness();

    when(businessMemberRepository.findByIdAndOrganizationIdAndBusinessId(
            BUSINESS_MEMBER_ID, ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () ->
            businessMemberService.updateMember(
                ORGANIZATION_ID, BUSINESS_ID, BUSINESS_MEMBER_ID, request));

    verify(businessMemberRepository, never()).save(any());
    verifyNoInteractions(userRepository);
  }

  @Test
  void unassignMember_shouldDeleteOnlyBusinessMembership() {
    mockValidBusiness();

    when(businessMemberRepository.findByIdAndOrganizationIdAndBusinessId(
            BUSINESS_MEMBER_ID, ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(Optional.of(businessMember));

    businessMemberService.unassignMember(ORGANIZATION_ID, BUSINESS_ID, BUSINESS_MEMBER_ID);

    verify(businessMemberRepository).delete(businessMember);

    verify(auditLogService)
        .record(
            eq(ORGANIZATION_ID),
            eq(BUSINESS_ID),
            isNull(),
            eq("BUSINESS_MEMBER_UNASSIGNED"),
            eq("BUSINESS_MEMBER"),
            eq(BUSINESS_MEMBER_ID.toString()),
            contains(ORGANIZATION_MEMBER_ID.toString()));

    verifyNoInteractions(organizationMemberRepository);
    verifyNoInteractions(userRepository);
  }

  @Test
  void unassignMember_shouldRejectUnknownMember() {
    mockValidBusiness();

    when(businessMemberRepository.findByIdAndOrganizationIdAndBusinessId(
            BUSINESS_MEMBER_ID, ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () ->
            businessMemberService.unassignMember(ORGANIZATION_ID, BUSINESS_ID, BUSINESS_MEMBER_ID));

    verify(businessMemberRepository, never()).delete(any());
  }

  private void mockValidBusiness() {
    when(businessRepository.findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.of(mock(com.jkservice.business.entity.BusinessEntity.class)));
  }

  private void mockSingleMemberLookup() {
    when(businessMemberRepository.findByIdAndOrganizationIdAndBusinessId(
            BUSINESS_MEMBER_ID, ORGANIZATION_ID, BUSINESS_ID))
        .thenReturn(Optional.of(businessMember));

    mockSingleMemberUserLookup();
  }

  private void mockSingleMemberUserLookup() {
    when(organizationMemberRepository.findById(ORGANIZATION_MEMBER_ID))
        .thenReturn(Optional.of(organizationMember));

    when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
  }

  private BusinessMemberEntity createBusinessMember() {
    BusinessMemberEntity entity = new BusinessMemberEntity();
    entity.setId(BUSINESS_MEMBER_ID);
    entity.setOrganizationId(ORGANIZATION_ID);
    entity.setBusinessId(BUSINESS_ID);
    entity.setOrganizationMemberId(ORGANIZATION_MEMBER_ID);
    entity.setRole("MANAGER");
    entity.setMembershipStatus("ACTIVE");
    return entity;
  }

  private BusinessMemberResponse createResponse(
      BusinessMemberRole role, BusinessMembershipStatus status) {

    return new BusinessMemberResponse(
        BUSINESS_MEMBER_ID,
        ORGANIZATION_ID,
        BUSINESS_ID,
        ORGANIZATION_MEMBER_ID,
        "Test User",
        "test@example.com",
        role,
        status,
        null,
        null);
  }
}
