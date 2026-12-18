package com.jkservice.work.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jkservice.business.entity.BusinessEntity;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.business.service.BusinessAccessService;
import com.jkservice.common.exception.BusinessException;
import com.jkservice.common.exception.ResourceNotFoundException;
import com.jkservice.logging.audit.service.AuditLogService;
import com.jkservice.work.dto.request.WorkSubtypeRequest;
import com.jkservice.work.dto.request.WorkTypeRequest;
import com.jkservice.work.dto.response.WorkSubtypeResponse;
import com.jkservice.work.dto.response.WorkTypeResponse;
import com.jkservice.work.entity.WorkSubtypeEntity;
import com.jkservice.work.entity.WorkTypeEntity;
import com.jkservice.work.repository.WorkSubtypeRepository;
import com.jkservice.work.repository.WorkTypeRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class WorkCatalogServiceImplTest {

  private static final Long ORGANIZATION_ID = 20L;
  private static final Long BUSINESS_ID = 10L;
  private static final Long WORK_TYPE_ID = 1L;
  private static final Long WORK_SUBTYPE_ID = 100L;
  private static final Long ACTOR_ID = 5L;
  private static final Long NEW_ID = 200L;

  @Mock private WorkTypeRepository workTypeRepository;

  @Mock private WorkSubtypeRepository workSubtypeRepository;

  @Mock private BusinessRepository businessRepository;

  @Mock private BusinessAccessService businessAccessService;

  @Mock private AuditLogService auditLogService;

  @InjectMocks private WorkCatalogServiceImpl workCatalogService;

  private WorkTypeEntity workType;
  private WorkSubtypeEntity workSubtype;

  @BeforeEach
  void setUp() {
    workType = new WorkTypeEntity();
    workType.setId(WORK_TYPE_ID);
    workType.setBusinessId(BUSINESS_ID);
    workType.setName("Nangarin");
    workType.setActive(true);

    workSubtype = new WorkSubtypeEntity();
    workSubtype.setId(WORK_SUBTYPE_ID);
    workSubtype.setBusinessId(BUSINESS_ID);
    workSubtype.setWorkTypeId(WORK_TYPE_ID);
    workSubtype.setName("Tractor Work");
    workSubtype.setActive(true);
  }

  // ---------------------------------------------------------
  // Read work types
  // ---------------------------------------------------------

  @Test
  void getWorkTypes_shouldReturnActiveWorkTypes() {
    when(workTypeRepository.findAllByBusinessIdAndActiveTrueOrderByNameAsc(BUSINESS_ID))
        .thenReturn(List.of(workType));

    List<WorkTypeResponse> result = workCatalogService.getWorkTypes(BUSINESS_ID);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).id()).isEqualTo(WORK_TYPE_ID);
    assertThat(result.get(0).businessId()).isEqualTo(BUSINESS_ID);
    assertThat(result.get(0).name()).isEqualTo("Nangarin");
    assertThat(result.get(0).active()).isTrue();

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
  }

  @Test
  void getWorkTypes_shouldReturnEmptyListWhenNoActiveTypesExist() {
    when(workTypeRepository.findAllByBusinessIdAndActiveTrueOrderByNameAsc(BUSINESS_ID))
        .thenReturn(List.of());

    List<WorkTypeResponse> result = workCatalogService.getWorkTypes(BUSINESS_ID);

    assertThat(result).isEmpty();
  }

  @Test
  void getWorkTypes_shouldThrowWhenUserDoesNotHaveReadAccess() {
    org.mockito.Mockito.doThrow(new AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessReadAccess(BUSINESS_ID);

    assertThatThrownBy(() -> workCatalogService.getWorkTypes(BUSINESS_ID))
        .isInstanceOf(AccessDeniedException.class);

    verify(workTypeRepository, never()).findAllByBusinessIdAndActiveTrueOrderByNameAsc(BUSINESS_ID);
  }

  // ---------------------------------------------------------
  // Read work subtypes
  // ---------------------------------------------------------

  @Test
  void getWorkSubtypes_shouldReturnActiveSubtypes() {
    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workSubtypeRepository.findAllByBusinessIdAndWorkTypeIdAndActiveTrueOrderByNameAsc(
            BUSINESS_ID, WORK_TYPE_ID))
        .thenReturn(List.of(workSubtype));

    List<WorkSubtypeResponse> result =
        workCatalogService.getWorkSubtypes(BUSINESS_ID, WORK_TYPE_ID);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).id()).isEqualTo(WORK_SUBTYPE_ID);
    assertThat(result.get(0).workTypeId()).isEqualTo(WORK_TYPE_ID);
    assertThat(result.get(0).name()).isEqualTo("Tractor Work");
    assertThat(result.get(0).active()).isTrue();
  }

  @Test
  void getWorkSubtypes_shouldThrowWhenWorkTypeDoesNotExist() {
    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> workCatalogService.getWorkSubtypes(BUSINESS_ID, WORK_TYPE_ID))
        .isInstanceOf(ResourceNotFoundException.class);

    verify(workSubtypeRepository, never())
        .findAllByBusinessIdAndWorkTypeIdAndActiveTrueOrderByNameAsc(BUSINESS_ID, WORK_TYPE_ID);
  }

  @Test
  void getWorkSubtypes_shouldThrowWhenWorkTypeIsInactive() {
    workType.setActive(false);

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    assertThatThrownBy(() -> workCatalogService.getWorkSubtypes(BUSINESS_ID, WORK_TYPE_ID))
        .isInstanceOf(ResourceNotFoundException.class);

    verify(workSubtypeRepository, never())
        .findAllByBusinessIdAndWorkTypeIdAndActiveTrueOrderByNameAsc(BUSINESS_ID, WORK_TYPE_ID);
  }

  @Test
  void getWorkSubtypes_shouldThrowWhenUserDoesNotHaveReadAccess() {
    org.mockito.Mockito.doThrow(new AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessReadAccess(BUSINESS_ID);

    assertThatThrownBy(() -> workCatalogService.getWorkSubtypes(BUSINESS_ID, WORK_TYPE_ID))
        .isInstanceOf(AccessDeniedException.class);

    verify(workTypeRepository, never()).findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID);
  }

  @Test
  void getWorkSubtypes_shouldReturnEmptyListWhenNoActiveSubtypesExist() {
    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workSubtypeRepository.findAllByBusinessIdAndWorkTypeIdAndActiveTrueOrderByNameAsc(
            BUSINESS_ID, WORK_TYPE_ID))
        .thenReturn(List.of());

    List<WorkSubtypeResponse> result =
        workCatalogService.getWorkSubtypes(BUSINESS_ID, WORK_TYPE_ID);

    assertThat(result).isEmpty();
  }

  // ---------------------------------------------------------
  // Create work type
  // ---------------------------------------------------------

  @Test
  void createWorkType_shouldCreateWorkTypeAndRecordAudit() {
    mockBusinessAdminAccess();
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);

    when(workTypeRepository.existsByBusinessIdAndNameIgnoreCase(BUSINESS_ID, "Nangarin"))
        .thenReturn(false);

    when(workTypeRepository.save(any(WorkTypeEntity.class)))
        .thenAnswer(invocation -> {
          WorkTypeEntity entity = invocation.getArgument(0);
          entity.setId(NEW_ID);
          return entity;
        });

    WorkTypeResponse result =
        workCatalogService.createWorkType(BUSINESS_ID, new WorkTypeRequest(" Nangarin "));

    assertThat(result.id()).isEqualTo(NEW_ID);
    assertThat(result.businessId()).isEqualTo(BUSINESS_ID);
    assertThat(result.name()).isEqualTo("Nangarin");
    assertThat(result.active()).isTrue();

    verify(workTypeRepository).save(any(WorkTypeEntity.class));
    verifyAudit("WORK_TYPE_CREATED", "WORK_TYPE");
  }

  @Test
  void createWorkType_shouldThrowWhenNameAlreadyExists() {
    mockBusinessAdminAccess();

    when(workTypeRepository.existsByBusinessIdAndNameIgnoreCase(BUSINESS_ID, "Nangarin"))
        .thenReturn(true);

    assertThatThrownBy(
            () -> workCatalogService.createWorkType(BUSINESS_ID, new WorkTypeRequest("Nangarin")))
        .isInstanceOf(BusinessException.class);

    verify(workTypeRepository, never()).save(any(WorkTypeEntity.class));
    verifyNoAudit();
  }

  // ---------------------------------------------------------
  // Update work type
  // ---------------------------------------------------------

  @Test
  void updateWorkType_shouldUpdateNameAndRecordAudit() {
    mockBusinessAdminAccess();
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);
    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workTypeRepository.existsByBusinessIdAndNameIgnoreCaseAndIdNot(
            BUSINESS_ID, "Updated Nangarin", WORK_TYPE_ID))
        .thenReturn(false);

    when(workTypeRepository.save(any(WorkTypeEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    WorkTypeResponse result =
        workCatalogService.updateWorkType(
            BUSINESS_ID, WORK_TYPE_ID, new WorkTypeRequest("Updated Nangarin"));

    assertThat(result.id()).isEqualTo(WORK_TYPE_ID);
    assertThat(result.name()).isEqualTo("Updated Nangarin");

    verify(workTypeRepository).save(workType);
    verifyAudit("WORK_TYPE_UPDATED", "WORK_TYPE");
  }

  @Test
  void updateWorkType_shouldThrowWhenNewNameAlreadyExists() {
    mockBusinessAdminAccess();

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workTypeRepository.existsByBusinessIdAndNameIgnoreCaseAndIdNot(
            BUSINESS_ID, "Trip", WORK_TYPE_ID))
        .thenReturn(true);

    assertThatThrownBy(() ->
            workCatalogService.updateWorkType(
                BUSINESS_ID, WORK_TYPE_ID, new WorkTypeRequest("Trip")))
        .isInstanceOf(BusinessException.class);

    verify(workTypeRepository, never()).save(any(WorkTypeEntity.class));
    verifyNoAudit();
  }

  // ---------------------------------------------------------
  // Deactivate work type
  // ---------------------------------------------------------

  @Test
  void deactivateWorkType_shouldDeactivateAndRecordAudit() {
    mockBusinessAdminAccess();
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workTypeRepository.save(any(WorkTypeEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    workCatalogService.deactivateWorkType(BUSINESS_ID, WORK_TYPE_ID);

    assertThat(workType.isActive()).isFalse();

    verify(workTypeRepository).save(workType);
    verifyAudit("WORK_TYPE_DEACTIVATED", "WORK_TYPE");
  }

  // ---------------------------------------------------------
  // Create work subtype
  // ---------------------------------------------------------

  @Test
  void createWorkSubtype_shouldCreateSubtypeAndRecordAudit() {
    mockBusinessAdminAccess();
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workSubtypeRepository.existsByBusinessIdAndWorkTypeIdAndNameIgnoreCase(
            BUSINESS_ID, WORK_TYPE_ID, "Tractor Work"))
        .thenReturn(false);

    when(workSubtypeRepository.save(any(WorkSubtypeEntity.class)))
        .thenAnswer(invocation -> {
          WorkSubtypeEntity entity = invocation.getArgument(0);
          entity.setId(NEW_ID);
          return entity;
        });

    WorkSubtypeResponse result =
        workCatalogService.createWorkSubtype(
            BUSINESS_ID, WORK_TYPE_ID, new WorkSubtypeRequest(" Tractor Work "));

    assertThat(result.id()).isEqualTo(NEW_ID);
    assertThat(result.businessId()).isEqualTo(BUSINESS_ID);
    assertThat(result.workTypeId()).isEqualTo(WORK_TYPE_ID);
    assertThat(result.name()).isEqualTo("Tractor Work");
    assertThat(result.active()).isTrue();

    verify(workSubtypeRepository).save(any(WorkSubtypeEntity.class));
    verifyAudit("WORK_SUBTYPE_CREATED", "WORK_SUBTYPE");
  }

  @Test
  void createWorkSubtype_shouldThrowWhenNameAlreadyExists() {
    mockBusinessAdminAccess();

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workSubtypeRepository.existsByBusinessIdAndWorkTypeIdAndNameIgnoreCase(
            BUSINESS_ID, WORK_TYPE_ID, "Tractor Work"))
        .thenReturn(true);

    assertThatThrownBy(() ->
            workCatalogService.createWorkSubtype(
                BUSINESS_ID, WORK_TYPE_ID, new WorkSubtypeRequest("Tractor Work")))
        .isInstanceOf(BusinessException.class);

    verify(workSubtypeRepository, never()).save(any(WorkSubtypeEntity.class));
    verifyNoAudit();
  }

  // ---------------------------------------------------------
  // Update work subtype
  // ---------------------------------------------------------

  @Test
  void updateWorkSubtype_shouldUpdateNameAndRecordAudit() {
    mockBusinessAdminAccess();
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workSubtypeRepository.findByIdAndBusinessIdAndWorkTypeId(
            WORK_SUBTYPE_ID, BUSINESS_ID, WORK_TYPE_ID))
        .thenReturn(Optional.of(workSubtype));

    when(workSubtypeRepository.existsByBusinessIdAndWorkTypeIdAndNameIgnoreCaseAndIdNot(
            BUSINESS_ID, WORK_TYPE_ID, "Manual Work", WORK_SUBTYPE_ID))
        .thenReturn(false);

    when(workSubtypeRepository.save(any(WorkSubtypeEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    WorkSubtypeResponse result =
        workCatalogService.updateWorkSubtype(
            BUSINESS_ID, WORK_TYPE_ID, WORK_SUBTYPE_ID, new WorkSubtypeRequest("Manual Work"));

    assertThat(result.id()).isEqualTo(WORK_SUBTYPE_ID);
    assertThat(result.name()).isEqualTo("Manual Work");

    verify(workSubtypeRepository).save(workSubtype);
    verifyAudit("WORK_SUBTYPE_UPDATED", "WORK_SUBTYPE");
  }

  @Test
  void updateWorkSubtype_shouldThrowWhenNewNameAlreadyExists() {
    mockBusinessAdminAccess();

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workSubtypeRepository.findByIdAndBusinessIdAndWorkTypeId(
            WORK_SUBTYPE_ID, BUSINESS_ID, WORK_TYPE_ID))
        .thenReturn(Optional.of(workSubtype));

    when(workSubtypeRepository.existsByBusinessIdAndWorkTypeIdAndNameIgnoreCaseAndIdNot(
            BUSINESS_ID, WORK_TYPE_ID, "Manual Work", WORK_SUBTYPE_ID))
        .thenReturn(true);

    assertThatThrownBy(() ->
            workCatalogService.updateWorkSubtype(
                BUSINESS_ID, WORK_TYPE_ID, WORK_SUBTYPE_ID, new WorkSubtypeRequest("Manual Work")))
        .isInstanceOf(BusinessException.class);

    verify(workSubtypeRepository, never()).save(any(WorkSubtypeEntity.class));
    verifyNoAudit();
  }

  // ---------------------------------------------------------
  // Deactivate work subtype
  // ---------------------------------------------------------

  @Test
  void deactivateWorkSubtype_shouldDeactivateAndRecordAudit() {
    mockBusinessAdminAccess();
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);

    when(workTypeRepository.findByIdAndBusinessId(WORK_TYPE_ID, BUSINESS_ID))
        .thenReturn(Optional.of(workType));

    when(workSubtypeRepository.findByIdAndBusinessIdAndWorkTypeId(
            WORK_SUBTYPE_ID, BUSINESS_ID, WORK_TYPE_ID))
        .thenReturn(Optional.of(workSubtype));

    when(workSubtypeRepository.save(any(WorkSubtypeEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    workCatalogService.deactivateWorkSubtype(BUSINESS_ID, WORK_TYPE_ID, WORK_SUBTYPE_ID);

    assertThat(workSubtype.isActive()).isFalse();

    verify(workSubtypeRepository).save(workSubtype);
    verifyAudit("WORK_SUBTYPE_DEACTIVATED", "WORK_SUBTYPE");
  }

  // ---------------------------------------------------------
  // Authorization
  // ---------------------------------------------------------

  @Test
  void createWorkType_shouldThrowWhenUserIsNotBusinessAdmin() {
    mockBusinessAdminAccess();

    doThrow(new AccessDeniedException("Admin access required"))
        .when(businessAccessService)
        .requireBusinessAdminAccess(ORGANIZATION_ID, BUSINESS_ID);

    assertThatThrownBy(
            () -> workCatalogService.createWorkType(BUSINESS_ID, new WorkTypeRequest("Nangarin")))
        .isInstanceOf(AccessDeniedException.class);

    verify(workTypeRepository, never()).save(any(WorkTypeEntity.class));
    verifyNoAudit();
  }

  // ---------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------

  private void mockBusinessAdminAccess() {
    BusinessEntity business = new BusinessEntity();
    business.setId(BUSINESS_ID);
    business.setOrganizationId(ORGANIZATION_ID);
    business.setActive(true);

    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));
  }

  private void verifyAudit(String action, String entityType) {
    verify(auditLogService)
        .record(
            eq(ORGANIZATION_ID),
            eq(BUSINESS_ID),
            eq(ACTOR_ID),
            eq(action),
            eq(entityType),
            anyString(),
            any());
  }

  private void verifyNoAudit() {
    verify(auditLogService, never()).record(any(), any(), any(), any(), any(), any(), any());
  }
}
