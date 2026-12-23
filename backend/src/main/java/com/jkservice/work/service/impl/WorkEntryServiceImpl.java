package com.jkservice.work.service.impl;

import com.jkservice.business.entity.BusinessEntity;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.business.service.BusinessAccessService;
import com.jkservice.customer.entity.CustomerEntity;
import com.jkservice.customer.repository.CustomerRepository;
import com.jkservice.farmer.entity.FarmerEntity;
import com.jkservice.farmer.repository.FarmerRepository;
import com.jkservice.audit.service.AuditLogService;
import com.jkservice.work.dto.request.WorkEntryItemRequest;
import com.jkservice.work.dto.request.WorkEntryRequest;
import com.jkservice.work.dto.response.WorkEntryItemResponse;
import com.jkservice.work.dto.response.WorkEntryResponse;
import com.jkservice.work.dto.response.WorkEntrySummaryResponse;
import com.jkservice.work.entity.WorkEntryEntity;
import com.jkservice.work.entity.WorkEntryItemEntity;
import com.jkservice.work.repository.WorkEntryItemAggregateProjection;
import com.jkservice.work.repository.WorkEntryItemRepository;
import com.jkservice.work.repository.WorkEntryRepository;
import com.jkservice.work.service.WorkEntryService;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WorkEntryServiceImpl implements WorkEntryService {

  private static final String ENTITY_TYPE = "WORK_ENTRY";

  private final BusinessAccessService businessAccessService;
  private final BusinessRepository businessRepository;
  private final FarmerRepository farmerRepository;
  private final CustomerRepository customerRepository;
  private final WorkEntryRepository workEntryRepository;
  private final WorkEntryItemRepository workEntryItemRepository;
  private final AuditLogService auditLogService;

  public WorkEntryServiceImpl(
      BusinessAccessService businessAccessService,
      BusinessRepository businessRepository,
      FarmerRepository farmerRepository,
      CustomerRepository customerRepository,
      WorkEntryRepository workEntryRepository,
      WorkEntryItemRepository workEntryItemRepository,
      AuditLogService auditLogService) {

    this.businessAccessService = businessAccessService;
    this.businessRepository = businessRepository;
    this.farmerRepository = farmerRepository;
    this.customerRepository = customerRepository;
    this.workEntryRepository = workEntryRepository;
    this.workEntryItemRepository = workEntryItemRepository;
    this.auditLogService = auditLogService;
  }

  @Override
  public WorkEntryResponse createWorkEntry(Long businessId, WorkEntryRequest request) {

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(() -> new EntityNotFoundException("Active business not found"));

    FarmerEntity farmer =
        farmerRepository
            .findByIdAndBusinessId(request.farmerId(), businessId)
            .orElseThrow(() -> new EntityNotFoundException("Farmer not found in this business"));

    CustomerEntity customer =
        customerRepository
            .findByIdAndBusinessId(farmer.getCustomerId(), businessId)
            .orElseThrow(() -> new EntityNotFoundException("Farmer customer record not found"));

    WorkEntryEntity entry = new WorkEntryEntity();
    entry.setBusinessId(businessId);
    entry.setFarmerId(farmer.getId());
    entry.setWorkDate(request.workDate());
    entry.setLocation(normalize(request.location()));
    entry.setNotes(normalize(request.notes()));
    entry.setCreatedBy(actorUserId);

    entry = workEntryRepository.saveAndFlush(entry);

    List<WorkEntryItemEntity> savedItems = new ArrayList<>();
    BigDecimal totalAmount = BigDecimal.ZERO;
    int lineNumber = 1;

    for (WorkEntryItemRequest itemRequest : request.items()) {

      WorkEntryItemEntity item = new WorkEntryItemEntity();
      item.setWorkEntryId(entry.getId());
      item.setBusinessId(businessId);
      item.setLineNumber(lineNumber++);
      item.setWorkType(normalize(itemRequest.workType()));
      item.setWorkSubtype(normalize(itemRequest.workSubtype()));
      item.setTotalWork(itemRequest.totalWork());
      item.setAmount(itemRequest.amount());

      savedItems.add(item);
      totalAmount = totalAmount.add(itemRequest.amount());
    }

    workEntryItemRepository.saveAll(savedItems);
    workEntryItemRepository.flush();

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "WORK_ENTRY_CREATED",
        ENTITY_TYPE,
        entry.getId().toString(),
        Map.of(
            "farmerId", farmer.getId(),
            "workDate", entry.getWorkDate().toString(),
            "itemCount", savedItems.size(),
            "totalAmount", totalAmount));

    return buildResponse(entry, farmer, customer, savedItems, totalAmount);
  }

  @Override
  @Transactional(readOnly = true)
  public Page<WorkEntrySummaryResponse> getFarmerWorkHistory(
      Long businessId, Long farmerId, Pageable pageable) {

    businessAccessService.requireBusinessReadAccess(businessId);

    FarmerEntity farmer =
        farmerRepository
            .findByIdAndBusinessId(farmerId, businessId)
            .orElseThrow(() -> new EntityNotFoundException("Farmer not found in this business"));

    Page<WorkEntryEntity> entries =
        workEntryRepository.findAllByBusinessIdAndFarmerIdOrderByWorkDateDescIdDesc(
            businessId, farmerId, pageable);

    if (entries.isEmpty()) {
      return entries.map(entry ->
          new WorkEntrySummaryResponse(
              entry.getId(),
              farmerId,
              "",
              entry.getWorkDate(),
              entry.getLocation(),
              0,
              BigDecimal.ZERO));
    }

    Collection<Long> entryIds = entries.getContent().stream().map(WorkEntryEntity::getId).toList();

    List<WorkEntryItemAggregateProjection> aggregates =
        workEntryItemRepository.findAggregatesByBusinessIdAndWorkEntryIdIn(businessId, entryIds);

    Map<Long, WorkEntryItemAggregateProjection> aggregateMap = new HashMap<>();

    for (WorkEntryItemAggregateProjection aggregate : aggregates) {
      aggregateMap.put(aggregate.getWorkEntryId(), aggregate);
    }

    CustomerEntity customer =
        customerRepository
            .findByIdAndBusinessId(farmer.getCustomerId(), businessId)
            .orElseThrow(() -> new EntityNotFoundException("Farmer customer record not found"));

    String farmerName = customer.getName();

    return entries.map(entry -> {
      WorkEntryItemAggregateProjection aggregate = aggregateMap.get(entry.getId());

      long itemCount =
          aggregate == null || aggregate.getItemCount() == null ? 0L : aggregate.getItemCount();

      BigDecimal entryTotal =
          aggregate == null || aggregate.getTotalAmount() == null
              ? BigDecimal.ZERO
              : aggregate.getTotalAmount();

      return new WorkEntrySummaryResponse(
          entry.getId(),
          farmerId,
          farmerName,
          entry.getWorkDate(),
          entry.getLocation(),
          Math.toIntExact(itemCount),
          entryTotal);
    });
  }

  @Override
  @Transactional(readOnly = true)
  public WorkEntryResponse getWorkEntry(Long businessId, Long farmerId, Long workEntryId) {

    businessAccessService.requireBusinessReadAccess(businessId);

    FarmerEntity farmer =
        farmerRepository
            .findByIdAndBusinessId(farmerId, businessId)
            .orElseThrow(() -> new EntityNotFoundException("Farmer not found in this business"));

    CustomerEntity customer =
        customerRepository
            .findByIdAndBusinessId(farmer.getCustomerId(), businessId)
            .orElseThrow(() -> new EntityNotFoundException("Farmer customer record not found"));

    WorkEntryEntity entry =
        workEntryRepository
            .findByIdAndBusinessIdAndFarmerId(workEntryId, businessId, farmerId)
            .orElseThrow(() -> new EntityNotFoundException("Work entry not found"));

    List<WorkEntryItemEntity> items =
        workEntryItemRepository.findAllByWorkEntryIdAndBusinessIdOrderByLineNumberAsc(
            workEntryId, businessId);

    BigDecimal totalAmount =
        items.stream().map(WorkEntryItemEntity::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

    return buildResponse(entry, farmer, customer, items, totalAmount);
  }

  @Override
  @Transactional(readOnly = true)
  public Page<WorkEntrySummaryResponse> searchBusinessWorkEntries(
      Long businessId,
      String search,
      LocalDate fromDate,
      LocalDate toDate,
      BigDecimal minAmount,
      BigDecimal maxAmount,
      String sortBy,
      Pageable pageable) {

    businessAccessService.requireBusinessReadAccess(businessId);

    if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
      throw new IllegalArgumentException("From date cannot be later than To date");
    }

    if (minAmount != null && minAmount.signum() < 0) {
      throw new IllegalArgumentException("Minimum amount cannot be negative");
    }

    if (maxAmount != null && maxAmount.signum() < 0) {
      throw new IllegalArgumentException("Maximum amount cannot be negative");
    }

    if (minAmount != null && maxAmount != null && minAmount.compareTo(maxAmount) > 0) {
      throw new IllegalArgumentException("Minimum amount cannot be greater than maximum amount");
    }

    String normalizedSort =
        sortBy == null || sortBy.isBlank()
            ? "DATE_DESC"
            : sortBy.trim().toUpperCase(java.util.Locale.ROOT);

    if (!java.util.Set.of("DATE_ASC", "DATE_DESC", "AMOUNT_ASC", "AMOUNT_DESC")
        .contains(normalizedSort)) {
      throw new IllegalArgumentException("Unsupported work entry sort option");
    }

    Page<WorkEntryEntity> entries =
        workEntryRepository.searchBusinessWorkEntries(
            businessId,
            normalize(search),
            fromDate,
            toDate,
            minAmount,
            maxAmount,
            normalizedSort,
            pageable);

    if (entries.isEmpty()) {
      return entries.map(entry ->
          new WorkEntrySummaryResponse(
              entry.getId(),
              entry.getFarmerId(),
              "",
              entry.getWorkDate(),
              entry.getLocation(),
              0,
              BigDecimal.ZERO));
    }

    // Collect distinct farmer IDs from the current page.
    List<Long> farmerIds =
        entries.getContent().stream().map(WorkEntryEntity::getFarmerId).distinct().toList();

    // Fetch all farmers in one query.
    List<FarmerEntity> farmers = farmerRepository.findAllByBusinessIdAndIdIn(businessId, farmerIds);

    Map<Long, FarmerEntity> farmerMap = new HashMap<>();

    for (FarmerEntity farmer : farmers) {
      farmerMap.put(farmer.getId(), farmer);
    }

    // Collect customer IDs.
    List<Long> customerIds = farmers.stream().map(FarmerEntity::getCustomerId).distinct().toList();

    // Fetch all customers in one query.
    List<CustomerEntity> customers =
        customerRepository.findAllByBusinessIdAndIdIn(businessId, customerIds);

    Map<Long, String> customerNameMap = new HashMap<>();

    for (CustomerEntity customer : customers) {
      customerNameMap.put(customer.getId(), customer.getName());
    }

    // Fetch item counts and totals in one query.
    List<Long> entryIds = entries.getContent().stream().map(WorkEntryEntity::getId).toList();

    List<WorkEntryItemAggregateProjection> aggregates =
        workEntryItemRepository.findAggregatesByBusinessIdAndWorkEntryIdIn(businessId, entryIds);

    Map<Long, WorkEntryItemAggregateProjection> aggregateMap = new HashMap<>();

    for (WorkEntryItemAggregateProjection aggregate : aggregates) {
      aggregateMap.put(aggregate.getWorkEntryId(), aggregate);
    }

    // Map entries while preserving database ordering and pagination.
    return entries.map(entry -> {
      FarmerEntity farmer = farmerMap.get(entry.getFarmerId());

      if (farmer == null) {
        throw new EntityNotFoundException("Farmer not found for work entry: " + entry.getId());
      }

      String farmerName = customerNameMap.get(farmer.getCustomerId());

      if (farmerName == null) {
        throw new EntityNotFoundException(
            "Customer record not found for farmer: " + farmer.getId());
      }

      WorkEntryItemAggregateProjection aggregate = aggregateMap.get(entry.getId());

      long itemCount =
          aggregate == null || aggregate.getItemCount() == null ? 0L : aggregate.getItemCount();

      BigDecimal totalAmount =
          aggregate == null || aggregate.getTotalAmount() == null
              ? BigDecimal.ZERO
              : aggregate.getTotalAmount();

      return new WorkEntrySummaryResponse(
          entry.getId(),
          entry.getFarmerId(),
          farmerName,
          entry.getWorkDate(),
          entry.getLocation(),
          Math.toIntExact(itemCount),
          totalAmount);
    });
  }

  private WorkEntryResponse buildResponse(
      WorkEntryEntity entry,
      FarmerEntity farmer,
      CustomerEntity customer,
      List<WorkEntryItemEntity> items,
      BigDecimal totalAmount) {

    List<WorkEntryItemResponse> itemResponses =
        items.stream()
            .map(item ->
                new WorkEntryItemResponse(
                    item.getId(),
                    item.getLineNumber(),
                    item.getWorkType(),
                    item.getWorkSubtype(),
                    item.getTotalWork(),
                    item.getAmount()))
            .toList();

    return new WorkEntryResponse(
        entry.getId(),
        entry.getBusinessId(),
        farmer.getId(),
        customer.getName(),
        entry.getWorkDate(),
        entry.getLocation(),
        entry.getNotes(),
        itemResponses,
        totalAmount,
        entry.getCreatedBy(),
        entry.getCreatedAt(),
        entry.getUpdatedAt(),
        entry.getVersion());
  }

  private String normalize(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  @Override
  @Transactional(readOnly = true)
  public Page<WorkEntrySummaryResponse> getBusinessWorkEntries(Long businessId, Pageable pageable) {

    businessAccessService.requireBusinessReadAccess(businessId);

    Page<WorkEntryEntity> entries =
        workEntryRepository.findAllByBusinessIdOrderByWorkDateDescIdDesc(businessId, pageable);

    if (entries.isEmpty()) {
      return entries.map(entry ->
          new WorkEntrySummaryResponse(
              entry.getId(),
              entry.getFarmerId(),
              "",
              entry.getWorkDate(),
              entry.getLocation(),
              0,
              BigDecimal.ZERO));
    }

    // Collect distinct farmer IDs from this page.
    List<Long> farmerIds =
        entries.getContent().stream().map(WorkEntryEntity::getFarmerId).distinct().toList();

    // Fetch all farmers in one query.
    List<FarmerEntity> farmers = farmerRepository.findAllByBusinessIdAndIdIn(businessId, farmerIds);

    Map<Long, FarmerEntity> farmerMap = new HashMap<>();

    for (FarmerEntity farmer : farmers) {
      farmerMap.put(farmer.getId(), farmer);
    }

    // Collect customer IDs belonging to those farmers.
    List<Long> customerIds = farmers.stream().map(FarmerEntity::getCustomerId).distinct().toList();

    // Fetch all customer records in one query.
    List<CustomerEntity> customers =
        customerRepository.findAllByBusinessIdAndIdIn(businessId, customerIds);

    Map<Long, String> customerNameMap = new HashMap<>();

    for (CustomerEntity customer : customers) {
      customerNameMap.put(customer.getId(), customer.getName());
    }

    // Fetch item counts and totals for all entries in one query.
    List<Long> entryIds = entries.getContent().stream().map(WorkEntryEntity::getId).toList();

    List<WorkEntryItemAggregateProjection> aggregates =
        workEntryItemRepository.findAggregatesByBusinessIdAndWorkEntryIdIn(businessId, entryIds);

    Map<Long, WorkEntryItemAggregateProjection> aggregateMap = new HashMap<>();

    for (WorkEntryItemAggregateProjection aggregate : aggregates) {
      aggregateMap.put(aggregate.getWorkEntryId(), aggregate);
    }

    return entries.map(entry -> {
      FarmerEntity farmer = farmerMap.get(entry.getFarmerId());

      if (farmer == null) {
        throw new EntityNotFoundException("Farmer not found for work entry: " + entry.getId());
      }

      String farmerName = customerNameMap.get(farmer.getCustomerId());

      if (farmerName == null) {
        throw new EntityNotFoundException(
            "Customer record not found for farmer: " + farmer.getId());
      }

      WorkEntryItemAggregateProjection aggregate = aggregateMap.get(entry.getId());

      long itemCount =
          aggregate == null || aggregate.getItemCount() == null ? 0L : aggregate.getItemCount();

      BigDecimal totalAmount =
          aggregate == null || aggregate.getTotalAmount() == null
              ? BigDecimal.ZERO
              : aggregate.getTotalAmount();

      return new WorkEntrySummaryResponse(
          entry.getId(),
          entry.getFarmerId(),
          farmerName,
          entry.getWorkDate(),
          entry.getLocation(),
          Math.toIntExact(itemCount),
          totalAmount);
    });
  }
}
