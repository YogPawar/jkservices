package com.jkservice.business.service;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.jkservice.business.dto.request.CreateBusinessRequest;
import com.jkservice.business.dto.request.UpdateBusinessRequest;
import com.jkservice.business.dto.response.BusinessResponse;
import com.jkservice.business.entity.BusinessEntity;
import com.jkservice.business.enums.BusinessType;
import com.jkservice.business.mapper.BusinessMapper;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.common.exception.DuplicateResourceException;
import com.jkservice.common.exception.ResourceNotFoundException;
import com.jkservice.logging.audit.service.AuditLogService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class BusinessServiceImplTest {

  private static final Long ORGANIZATION_ID = 1L;
  private static final Long BUSINESS_ID = 10L;
  private static final Long OTHER_BUSINESS_ID = 20L;

  @Mock private BusinessRepository businessRepository;

  @Mock private BusinessMapper businessMapper;

  @Mock private AuditLogService auditLogService;

  @Mock private BusinessAccessService businessAccessService;

  @InjectMocks private BusinessServiceImpl businessService;

  private BusinessEntity business;
  private BusinessResponse businessResponse;
  private CreateBusinessRequest createRequest;
  private UpdateBusinessRequest updateRequest;

  @BeforeEach
  void setUp() {
    business = createBusinessEntity(BUSINESS_ID, "Pawar Farming", "PAWAR-001", true);

    businessResponse = mock(BusinessResponse.class);

    createRequest =
        new CreateBusinessRequest("Pawar Farming", null, "pawar-001", null, null, null, null);

    updateRequest =
        new UpdateBusinessRequest("Updated Farming", null, "pawar-002", null, null, null, null);
  }

  // ---------------------------------------------------------------------
  // Create business
  // ---------------------------------------------------------------------

  @Test
  void shouldCreateBusinessSuccessfully() {
    when(businessRepository.existsByOrganizationIdAndBusinessCode(ORGANIZATION_ID, "PAWAR-001"))
        .thenReturn(false);

    when(businessMapper.toEntity(createRequest, ORGANIZATION_ID)).thenReturn(business);

    when(businessRepository.save(business)).thenReturn(business);
    when(businessMapper.toResponse(business)).thenReturn(businessResponse);

    BusinessResponse result = businessService.createBusiness(ORGANIZATION_ID, createRequest);

    assertEquals(businessResponse, result);

    verify(businessAccessService).requireOrganizationAdmin(ORGANIZATION_ID);
    verify(businessRepository).existsByOrganizationIdAndBusinessCode(ORGANIZATION_ID, "PAWAR-001");
    verify(businessRepository).save(business);
    verify(businessMapper).toResponse(business);

    verifyBusinessAudit("BUSINESS_CREATED");
  }

  @Test
  void shouldThrowExceptionWhenCreatingBusinessWithDuplicateCode() {
    when(businessRepository.existsByOrganizationIdAndBusinessCode(ORGANIZATION_ID, "PAWAR-001"))
        .thenReturn(true);

    assertThrows(
        DuplicateResourceException.class,
        () -> businessService.createBusiness(ORGANIZATION_ID, createRequest));

    verify(businessAccessService).requireOrganizationAdmin(ORGANIZATION_ID);
    verify(businessRepository, never()).save(any());
    verifyNoInteractions(auditLogService);
    verifyNoInteractions(businessMapper);
  }

  @Test
  void shouldNotAccessRepositoryWhenOrganizationAdminCheckFails() {
    doThrow(new AccessDeniedException("Organization OWNER or ADMIN access is required"))
        .when(businessAccessService)
        .requireOrganizationAdmin(ORGANIZATION_ID);

    assertThrows(
        AccessDeniedException.class,
        () -> businessService.createBusiness(ORGANIZATION_ID, createRequest));

    verifyNoInteractions(businessRepository);
    verifyNoInteractions(businessMapper);
    verifyNoInteractions(auditLogService);
  }

  // ---------------------------------------------------------------------
  // Get businesses
  // ---------------------------------------------------------------------

  @Test
  void shouldGetOnlyAccessibleBusinessesForOrganization() {
    BusinessEntity otherBusiness =
        createBusinessEntity(OTHER_BUSINESS_ID, "Other Business", "OTHER-001", true);

    when(businessAccessService.getAccessibleBusinessIds(ORGANIZATION_ID))
        .thenReturn(Set.of(BUSINESS_ID));

    when(businessRepository.findAllByOrganizationId(ORGANIZATION_ID))
        .thenReturn(List.of(business, otherBusiness));

    when(businessMapper.toResponse(business)).thenReturn(businessResponse);

    List<BusinessResponse> result = businessService.getBusinesses(ORGANIZATION_ID);

    assertEquals(1, result.size());
    assertEquals(businessResponse, result.get(0));

    verify(businessAccessService).getAccessibleBusinessIds(ORGANIZATION_ID);
    verify(businessRepository).findAllByOrganizationId(ORGANIZATION_ID);
    verify(businessMapper).toResponse(business);
    verify(businessMapper, never()).toResponse(otherBusiness);
  }

  @Test
  void shouldReturnEmptyListWhenUserHasNoAccessibleBusinesses() {
    when(businessAccessService.getAccessibleBusinessIds(ORGANIZATION_ID)).thenReturn(Set.of());

    List<BusinessResponse> result = businessService.getBusinesses(ORGANIZATION_ID);

    assertThat(result).isEmpty();

    verify(businessAccessService).getAccessibleBusinessIds(ORGANIZATION_ID);
    verifyNoInteractions(businessRepository);
    verifyNoInteractions(businessMapper);
  }

  @Test
  void shouldReturnEmptyListWhenOrganizationHasNoBusinesses() {
    when(businessAccessService.getAccessibleBusinessIds(ORGANIZATION_ID))
        .thenReturn(Set.of(BUSINESS_ID));

    when(businessRepository.findAllByOrganizationId(ORGANIZATION_ID)).thenReturn(List.of());

    List<BusinessResponse> result = businessService.getBusinesses(ORGANIZATION_ID);

    assertTrue(result.isEmpty());

    verify(businessAccessService).getAccessibleBusinessIds(ORGANIZATION_ID);
    verify(businessRepository).findAllByOrganizationId(ORGANIZATION_ID);
    verifyNoInteractions(businessMapper);
  }

  // ---------------------------------------------------------------------
  // Get business
  // ---------------------------------------------------------------------

  @Test
  void shouldGetBusinessSuccessfully() {
    when(businessRepository.findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.of(business));

    when(businessMapper.toResponse(business)).thenReturn(businessResponse);

    BusinessResponse result = businessService.getBusiness(ORGANIZATION_ID, BUSINESS_ID);

    assertEquals(businessResponse, result);

    verify(businessAccessService).requireBusinessReadAccess(ORGANIZATION_ID, BUSINESS_ID);
    verify(businessRepository).findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID);
    verify(businessMapper).toResponse(business);
  }

  @Test
  void shouldThrowExceptionWhenBusinessDoesNotExist() {
    when(businessRepository.findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () -> businessService.getBusiness(ORGANIZATION_ID, BUSINESS_ID));

    verify(businessAccessService).requireBusinessReadAccess(ORGANIZATION_ID, BUSINESS_ID);
    verifyNoInteractions(businessMapper);
  }

  @Test
  void shouldNotFetchBusinessWhenReadAccessIsDenied() {
    doThrow(new AccessDeniedException("You do not have access to this business"))
        .when(businessAccessService)
        .requireBusinessReadAccess(ORGANIZATION_ID, BUSINESS_ID);

    assertThrows(
        AccessDeniedException.class,
        () -> businessService.getBusiness(ORGANIZATION_ID, BUSINESS_ID));

    verifyNoInteractions(businessRepository);
    verifyNoInteractions(businessMapper);
  }

  // ---------------------------------------------------------------------
  // Update business
  // ---------------------------------------------------------------------

  @Test
  void shouldUpdateBusinessSuccessfully() {
    when(businessRepository.findByIdAndOrganizationIdAndActiveTrue(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.of(business));

    when(businessRepository.existsByOrganizationIdAndBusinessCodeAndIdNot(
            ORGANIZATION_ID, "PAWAR-002", BUSINESS_ID))
        .thenReturn(false);

    when(businessRepository.save(business)).thenReturn(business);
    when(businessMapper.toResponse(business)).thenReturn(businessResponse);

    BusinessResponse result =
        businessService.updateBusiness(ORGANIZATION_ID, BUSINESS_ID, updateRequest);

    assertEquals(businessResponse, result);

    verify(businessAccessService).requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID);
    verify(businessRepository).save(business);

    verifyBusinessAudit("BUSINESS_UPDATED");
  }

  @Test
  void shouldThrowExceptionWhenUpdatingNonExistingBusiness() {
    when(businessRepository.findByIdAndOrganizationIdAndActiveTrue(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () -> businessService.updateBusiness(ORGANIZATION_ID, BUSINESS_ID, updateRequest));

    verify(businessAccessService).requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID);
    verify(businessRepository, never()).save(any());
    verifyNoInteractions(auditLogService);
  }

  @Test
  void shouldThrowExceptionWhenUpdatingWithDuplicateCode() {
    when(businessRepository.findByIdAndOrganizationIdAndActiveTrue(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.of(business));

    when(businessRepository.existsByOrganizationIdAndBusinessCodeAndIdNot(
            ORGANIZATION_ID, "PAWAR-002", BUSINESS_ID))
        .thenReturn(true);

    assertThrows(
        DuplicateResourceException.class,
        () -> businessService.updateBusiness(ORGANIZATION_ID, BUSINESS_ID, updateRequest));

    verify(businessAccessService).requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID);
    verify(businessRepository, never()).save(any());
    verifyNoInteractions(auditLogService);
  }

  @Test
  void shouldNotUpdateBusinessWhenBusinessAdminAccessIsDenied() {
    doThrow(new AccessDeniedException("Business administrator access is required"))
        .when(businessAccessService)
        .requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID);

    assertThrows(
        AccessDeniedException.class,
        () -> businessService.updateBusiness(ORGANIZATION_ID, BUSINESS_ID, updateRequest));

    verifyNoInteractions(businessRepository);
    verifyNoInteractions(businessMapper);
    verifyNoInteractions(auditLogService);
  }

  // ---------------------------------------------------------------------
  // Deactivate business
  // ---------------------------------------------------------------------

  @Test
  void shouldDeactivateBusinessSuccessfully() {
    when(businessRepository.findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.of(business));

    when(businessRepository.save(business)).thenReturn(business);

    businessService.deactivateBusiness(ORGANIZATION_ID, BUSINESS_ID);

    assertFalse(business.isActive());

    verify(businessAccessService).requireOrganizationAdmin(ORGANIZATION_ID);
    verify(businessRepository).save(business);

    verifyBusinessAudit("BUSINESS_DEACTIVATED");
  }

  @Test
  void shouldNotCreateAuditLogWhenBusinessIsAlreadyInactive() {
    business.setActive(false);

    when(businessRepository.findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.of(business));

    businessService.deactivateBusiness(ORGANIZATION_ID, BUSINESS_ID);

    verify(businessAccessService).requireOrganizationAdmin(ORGANIZATION_ID);
    verify(businessRepository, never()).save(any());
    verifyNoInteractions(auditLogService);
  }

  @Test
  void shouldThrowExceptionWhenDeactivatingNonExistingBusiness() {
    when(businessRepository.findByIdAndOrganizationId(BUSINESS_ID, ORGANIZATION_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () -> businessService.deactivateBusiness(ORGANIZATION_ID, BUSINESS_ID));

    verify(businessAccessService).requireOrganizationAdmin(ORGANIZATION_ID);
    verify(businessRepository, never()).save(any());
    verifyNoInteractions(auditLogService);
  }

  @Test
  void shouldNotDeactivateBusinessWhenOrganizationAdminAccessIsDenied() {
    doThrow(new AccessDeniedException("Organization OWNER or ADMIN access is required"))
        .when(businessAccessService)
        .requireOrganizationAdmin(ORGANIZATION_ID);

    assertThrows(
        AccessDeniedException.class,
        () -> businessService.deactivateBusiness(ORGANIZATION_ID, BUSINESS_ID));

    verifyNoInteractions(businessRepository);
    verifyNoInteractions(auditLogService);
  }

  // ---------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------

  private BusinessEntity createBusinessEntity(Long id, String name, String code, boolean active) {

    BusinessEntity entity = new BusinessEntity();
    entity.setId(id);
    entity.setOrganizationId(ORGANIZATION_ID);
    entity.setBusinessName(name);
    entity.setBusinessCode(code);
    entity.setBusinessType(String.valueOf(BusinessType.FARMING_SERVICES));
    entity.setCurrencyCode("INR");
    entity.setActive(active);

    return entity;
  }

  private void verifyBusinessAudit(String event) {
    verify(auditLogService)
        .record(
            eq(ORGANIZATION_ID),
            eq(BUSINESS_ID),
            isNull(),
            eq(event),
            eq("BUSINESS"),
            eq(BUSINESS_ID.toString()),
            any());
  }
}
