package com.jkservice.work.service.impl;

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
import com.jkservice.work.service.WorkCatalogService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkCatalogServiceImpl implements WorkCatalogService {

  private final WorkTypeRepository workTypeRepository;
  private final WorkSubtypeRepository workSubtypeRepository;
  private final BusinessRepository businessRepository;
  private final BusinessAccessService businessAccessService;
  private final AuditLogService auditLogService;

  @Override
  @Transactional(readOnly = true)
  public List<WorkTypeResponse> getWorkTypes(Long businessId) {

    businessAccessService.requireBusinessReadAccess(businessId);

    return workTypeRepository.findAllByBusinessIdAndActiveTrueOrderByNameAsc(businessId).stream()
        .map(this::toWorkTypeResponse)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<WorkSubtypeResponse> getWorkSubtypes(Long businessId, Long workTypeId) {

    businessAccessService.requireBusinessReadAccess(businessId);

    findActiveWorkType(businessId, workTypeId);

    return workSubtypeRepository
        .findAllByBusinessIdAndWorkTypeIdAndActiveTrueOrderByNameAsc(businessId, workTypeId)
        .stream()
        .map(this::toWorkSubtypeResponse)
        .toList();
  }

  @Override
  @Transactional
  public WorkTypeResponse createWorkType(Long businessId, WorkTypeRequest request) {

    BusinessEntity business = requireBusinessAdmin(businessId);

    String name = normalizeName(request.name());

    if (workTypeRepository.existsByBusinessIdAndNameIgnoreCase(businessId, name)) {
      throw new BusinessException("Work type already exists with name: " + name);
    }

    WorkTypeEntity entity = new WorkTypeEntity();
    entity.setBusinessId(businessId);
    entity.setName(name);
    entity.setActive(true);

    WorkTypeEntity saved = workTypeRepository.save(entity);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        businessAccessService.getCurrentUserId(),
        "WORK_TYPE_CREATED",
        "WORK_TYPE",
        saved.getId().toString(),
        Map.of("name", saved.getName()));

    return toWorkTypeResponse(saved);
  }

  @Override
  @Transactional
  public WorkTypeResponse updateWorkType(
      Long businessId, Long workTypeId, WorkTypeRequest request) {

    BusinessEntity business = requireBusinessAdmin(businessId);
    WorkTypeEntity entity = findActiveWorkType(businessId, workTypeId);

    String name = normalizeName(request.name());

    if (workTypeRepository.existsByBusinessIdAndNameIgnoreCaseAndIdNot(
        businessId, name, workTypeId)) {
      throw new BusinessException("Work type already exists with name: " + name);
    }

    String oldName = entity.getName();
    entity.setName(name);

    WorkTypeEntity saved = workTypeRepository.save(entity);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        businessAccessService.getCurrentUserId(),
        "WORK_TYPE_UPDATED",
        "WORK_TYPE",
        saved.getId().toString(),
        Map.of("oldName", oldName, "newName", name));

    return toWorkTypeResponse(saved);
  }

  @Override
  @Transactional
  public void deactivateWorkType(Long businessId, Long workTypeId) {

    BusinessEntity business = requireBusinessAdmin(businessId);
    WorkTypeEntity entity = findActiveWorkType(businessId, workTypeId);

    entity.setActive(false);
    workTypeRepository.save(entity);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        businessAccessService.getCurrentUserId(),
        "WORK_TYPE_DEACTIVATED",
        "WORK_TYPE",
        entity.getId().toString(),
        Map.of("name", entity.getName()));
  }

  @Override
  @Transactional
  public WorkSubtypeResponse createWorkSubtype(
      Long businessId, Long workTypeId, WorkSubtypeRequest request) {

    BusinessEntity business = requireBusinessAdmin(businessId);
    findActiveWorkType(businessId, workTypeId);

    String name = normalizeName(request.name());

    if (workSubtypeRepository.existsByBusinessIdAndWorkTypeIdAndNameIgnoreCase(
        businessId, workTypeId, name)) {
      throw new BusinessException("Work subtype already exists with name: " + name);
    }

    WorkSubtypeEntity entity = new WorkSubtypeEntity();
    entity.setBusinessId(businessId);
    entity.setWorkTypeId(workTypeId);
    entity.setName(name);
    entity.setActive(true);

    WorkSubtypeEntity saved = workSubtypeRepository.save(entity);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        businessAccessService.getCurrentUserId(),
        "WORK_SUBTYPE_CREATED",
        "WORK_SUBTYPE",
        saved.getId().toString(),
        Map.of("name", saved.getName(), "workTypeId", workTypeId));

    return toWorkSubtypeResponse(saved);
  }

  @Override
  @Transactional
  public WorkSubtypeResponse updateWorkSubtype(
      Long businessId, Long workTypeId, Long workSubtypeId, WorkSubtypeRequest request) {

    BusinessEntity business = requireBusinessAdmin(businessId);
    findActiveWorkType(businessId, workTypeId);

    WorkSubtypeEntity entity = findActiveWorkSubtype(businessId, workTypeId, workSubtypeId);

    String name = normalizeName(request.name());

    if (workSubtypeRepository.existsByBusinessIdAndWorkTypeIdAndNameIgnoreCaseAndIdNot(
        businessId, workTypeId, name, workSubtypeId)) {
      throw new BusinessException("Work subtype already exists with name: " + name);
    }

    String oldName = entity.getName();
    entity.setName(name);

    WorkSubtypeEntity saved = workSubtypeRepository.save(entity);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        businessAccessService.getCurrentUserId(),
        "WORK_SUBTYPE_UPDATED",
        "WORK_SUBTYPE",
        saved.getId().toString(),
        Map.of(
            "oldName", oldName,
            "newName", name,
            "workTypeId", workTypeId));

    return toWorkSubtypeResponse(saved);
  }

  @Override
  @Transactional
  public void deactivateWorkSubtype(Long businessId, Long workTypeId, Long workSubtypeId) {

    BusinessEntity business = requireBusinessAdmin(businessId);

    findActiveWorkType(businessId, workTypeId);

    WorkSubtypeEntity entity = findActiveWorkSubtype(businessId, workTypeId, workSubtypeId);

    entity.setActive(false);
    workSubtypeRepository.save(entity);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        businessAccessService.getCurrentUserId(),
        "WORK_SUBTYPE_DEACTIVATED",
        "WORK_SUBTYPE",
        entity.getId().toString(),
        Map.of("name", entity.getName(), "workTypeId", workTypeId));
  }

  private BusinessEntity requireBusinessAdmin(Long businessId) {

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Active business not found with id: " + businessId));

    businessAccessService.requireBusinessAdminAccess(business.getOrganizationId(), businessId);

    return business;
  }

  private WorkTypeEntity findActiveWorkType(Long businessId, Long workTypeId) {

    return workTypeRepository
        .findByIdAndBusinessId(workTypeId, businessId)
        .filter(WorkTypeEntity::isActive)
        .orElseThrow(() ->
            new ResourceNotFoundException("Active work type not found with id: " + workTypeId));
  }

  private WorkSubtypeEntity findActiveWorkSubtype(
      Long businessId, Long workTypeId, Long workSubtypeId) {

    return workSubtypeRepository
        .findByIdAndBusinessIdAndWorkTypeId(workSubtypeId, businessId, workTypeId)
        .filter(WorkSubtypeEntity::isActive)
        .orElseThrow(() ->
            new ResourceNotFoundException(
                "Active work subtype not found with id: " + workSubtypeId));
  }

  private String normalizeName(String name) {

    if (name == null || name.isBlank()) {
      throw new BusinessException("Name cannot be empty");
    }

    String normalized = name.trim();

    if (normalized.length() > 100) {
      throw new BusinessException("Name cannot exceed 100 characters");
    }

    return normalized;
  }

  private WorkTypeResponse toWorkTypeResponse(WorkTypeEntity entity) {

    return new WorkTypeResponse(
        entity.getId(), entity.getBusinessId(), entity.getName(), entity.isActive());
  }

  private WorkSubtypeResponse toWorkSubtypeResponse(WorkSubtypeEntity entity) {

    return new WorkSubtypeResponse(
        entity.getId(),
        entity.getBusinessId(),
        entity.getWorkTypeId(),
        entity.getName(),
        entity.isActive());
  }
}
