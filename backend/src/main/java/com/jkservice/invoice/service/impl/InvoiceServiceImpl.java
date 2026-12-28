package com.jkservice.invoice.service.impl;

import com.jkservice.audit.service.AuditLogService;
import com.jkservice.business.entity.BusinessEntity;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.business.service.BusinessAccessService;
import com.jkservice.customer.entity.CustomerEntity;
import com.jkservice.customer.repository.CustomerRepository;
import com.jkservice.farmer.entity.FarmerEntity;
import com.jkservice.farmer.repository.FarmerRepository;
import com.jkservice.invoice.dto.request.CreateInvoiceRequest;
import com.jkservice.invoice.dto.request.ManualInvoiceItemRequest;
import com.jkservice.invoice.dto.response.AvailableInvoiceWorkItemResponse;
import com.jkservice.invoice.dto.response.InvoiceItemResponse;
import com.jkservice.invoice.dto.response.InvoiceResponse;
import com.jkservice.invoice.entity.InvoiceEntity;
import com.jkservice.invoice.entity.InvoiceItemEntity;
import com.jkservice.invoice.enums.InvoiceDisplayStatus;
import com.jkservice.invoice.enums.InvoiceStatus;
import com.jkservice.invoice.repository.InvoiceItemRepository;
import com.jkservice.invoice.repository.InvoiceRepository;
import com.jkservice.invoice.service.InvoiceNumberGenerator;
import com.jkservice.invoice.service.InvoiceService;
import com.jkservice.work.entity.WorkEntryEntity;
import com.jkservice.work.entity.WorkEntryItemEntity;
import com.jkservice.work.repository.WorkEntryItemRepository;
import com.jkservice.work.repository.WorkEntryRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceServiceImpl implements InvoiceService {

  private static final BigDecimal ZERO = BigDecimal.ZERO;
  private static final int MONEY_SCALE = 2;
  private static final int MAX_LINE_NUMBER = 65535;
  private final BusinessAccessService businessAccessService;
  private final BusinessRepository businessRepository;
  private final FarmerRepository farmerRepository;
  private final CustomerRepository customerRepository;
  private final WorkEntryRepository workEntryRepository;
  private final WorkEntryItemRepository workEntryItemRepository;
  private final InvoiceRepository invoiceRepository;
  private final InvoiceItemRepository invoiceItemRepository;
  private final InvoiceNumberGenerator invoiceNumberGenerator;
  private final AuditLogService auditLogService;

  public InvoiceServiceImpl(
      BusinessAccessService businessAccessService,
      BusinessRepository businessRepository,
      FarmerRepository farmerRepository,
      CustomerRepository customerRepository,
      WorkEntryRepository workEntryRepository,
      WorkEntryItemRepository workEntryItemRepository,
      InvoiceRepository invoiceRepository,
      InvoiceItemRepository invoiceItemRepository,
      InvoiceNumberGenerator invoiceNumberGenerator,
      AuditLogService auditLogService) {

    this.businessAccessService = businessAccessService;
    this.businessRepository = businessRepository;
    this.farmerRepository = farmerRepository;
    this.customerRepository = customerRepository;
    this.workEntryRepository = workEntryRepository;
    this.workEntryItemRepository = workEntryItemRepository;
    this.invoiceRepository = invoiceRepository;
    this.invoiceItemRepository = invoiceItemRepository;
    this.invoiceNumberGenerator = invoiceNumberGenerator;
    this.auditLogService = auditLogService;
  }

  @Override
  @Transactional
  public InvoiceResponse createInvoice(Long businessId, CreateInvoiceRequest request) {

    validateRequest(request);

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(() -> new EntityNotFoundException("Active business not found"));

    FarmerEntity farmer =
        farmerRepository
            .findByIdAndBusinessId(request.farmerId(), businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Farmer not found in the selected business"));

    CustomerEntity customer =
        customerRepository
            .findByIdAndBusinessId(farmer.getCustomerId(), businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Customer not found for the selected farmer"));

    List<InvoiceItemEntity> invoiceItems = new ArrayList<>();
    BigDecimal subtotal = ZERO;
    int lineNumber = 1;

    List<Long> workItemIds = getWorkItemIds(request);

    if (!workItemIds.isEmpty()) {

      List<WorkEntryItemEntity> lockedWorkItems =
          workEntryItemRepository.findAllByIdsAndBusinessIdForUpdate(workItemIds, businessId);

      if (lockedWorkItems.size() != workItemIds.size()) {
        throw new IllegalArgumentException(
            "One or more selected work items do not belong to this business");
      }

      Map<Long, WorkEntryItemEntity> workItemsById = new HashMap<>();
      lockedWorkItems.forEach(item -> workItemsById.put(item.getId(), item));

      Map<Long, WorkEntryEntity> workEntryCache = new HashMap<>();

      for (Long workItemId : workItemIds) {

        WorkEntryItemEntity workItem = workItemsById.get(workItemId);

        if (invoiceItemRepository.existsActiveInvoiceForWorkEntryItem(
            workItem.getId(), businessId)) {

          throw new IllegalStateException(
              "Work item " + workItem.getId() + " has already been invoiced");
        }

        WorkEntryEntity workEntry = getWorkEntry(workItem, businessId, workEntryCache);

        validateWorkItemFarmer(workEntry, farmer);

        InvoiceItemEntity invoiceItem =
            createWorkInvoiceItem(businessId, customer.getId(), workItem, workEntry, lineNumber++);

        invoiceItems.add(invoiceItem);
        subtotal = subtotal.add(normalizeMoney(workItem.getAmount()));
      }
    }

    if (request.manualItems() != null) {

      for (ManualInvoiceItemRequest manualItem : request.manualItems()) {

        InvoiceItemEntity invoiceItem =
            createManualInvoiceItem(businessId, customer.getId(), manualItem, lineNumber++);

        invoiceItems.add(invoiceItem);
        subtotal = subtotal.add(normalizeMoney(manualItem.amount()));
      }
    }

    subtotal = normalizeMoney(subtotal);

    BigDecimal discountAmount = normalizeMoney(request.discountAmount());
    BigDecimal adjustmentAmount = normalizeMoney(request.adjustmentAmount());
    BigDecimal taxAmount = normalizeMoney(request.taxAmount());

    BigDecimal totalAmount = calculateTotal(subtotal, discountAmount, adjustmentAmount, taxAmount);

    InvoiceEntity invoice = new InvoiceEntity();

    invoice.setBusinessId(businessId);
    invoice.setCustomerId(customer.getId());
    invoice.setInvoiceNumber(invoiceNumberGenerator.generate(businessId, request.invoiceDate()));

    invoice.setInvoiceDate(request.invoiceDate());
    invoice.setDueDate(request.dueDate());
    invoice.setBillingPeriodStart(request.billingPeriodStart());
    invoice.setBillingPeriodEnd(request.billingPeriodEnd());

    invoice.setCurrencyCode("INR");
    invoice.setSubtotalAmount(subtotal);
    invoice.setDiscountAmount(discountAmount);
    invoice.setAdjustmentAmount(adjustmentAmount);
    invoice.setTaxLabel(request.taxLabel());
    invoice.setTaxAmount(taxAmount);
    invoice.setTotalAmount(totalAmount);

    invoice.setStatus(InvoiceStatus.DRAFT.name());
    invoice.setNotes(request.notes());
    invoice.setTerms(request.terms());
    invoice.setCustomerNameSnapshot(customer.getName());
    invoice.setCreatedBy(actorUserId);

    InvoiceEntity savedInvoice = invoiceRepository.save(invoice);

    for (InvoiceItemEntity invoiceItem : invoiceItems) {
      invoiceItem.setInvoiceId(savedInvoice.getId());
    }

    List<InvoiceItemEntity> savedItems = invoiceItemRepository.saveAll(invoiceItems);

    Map<String, Object> auditDetails = new HashMap<>();
    auditDetails.put("invoiceNumber", savedInvoice.getInvoiceNumber());
    auditDetails.put("farmerId", farmer.getId());
    auditDetails.put("customerId", customer.getId());
    auditDetails.put("itemCount", savedItems.size());
    auditDetails.put("subtotal", subtotal);
    auditDetails.put("totalAmount", totalAmount);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "INVOICE_CREATED",
        "INVOICE",
        savedInvoice.getId().toString(),
        auditDetails);

    return toResponse(savedInvoice, savedItems, ZERO, totalAmount);
  }

  @Override
  @Transactional
  public InvoiceResponse updateInvoice(
      Long businessId, Long invoiceId, CreateInvoiceRequest request) {

    validateRequest(request);

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(() -> new EntityNotFoundException("Active business not found"));

    InvoiceEntity invoice =
        invoiceRepository
            .findByIdAndBusinessId(invoiceId, businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Invoice not found with ID: " + invoiceId));

    if (!InvoiceStatus.DRAFT.name().equals(invoice.getStatus())) {
      throw new IllegalStateException("Only draft invoices can be updated");
    }

    FarmerEntity farmer =
        farmerRepository
            .findByIdAndBusinessId(request.farmerId(), businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Farmer not found in the selected business"));

    CustomerEntity customer =
        customerRepository
            .findByIdAndBusinessId(farmer.getCustomerId(), businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Customer not found for the selected farmer"));

    List<InvoiceItemEntity> existingItems =
        invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(invoiceId);

    /*
     * Index existing work-linked invoice rows by source work item ID.
     * Retain existing snapshots when their source work item remains selected.
     */
    Map<Long, InvoiceItemEntity> existingWorkItems = new LinkedHashMap<>();

    List<InvoiceItemEntity> itemsToDelete = new ArrayList<>();

    List<InvoiceItemEntity> retainedNonWorkItems = new ArrayList<>();

    for (InvoiceItemEntity existingItem : existingItems) {

      if (existingItem.getWorkEntryItemId() != null) {

        existingWorkItems.put(existingItem.getWorkEntryItemId(), existingItem);

      } else if (existingItem.getEventBookingId() != null) {

        // Preserve event-linked rows.
        retainedNonWorkItems.add(existingItem);

      } else {

        // Manual lines are recreated from the submitted request.
        itemsToDelete.add(existingItem);
      }
    }

    List<Long> workItemIds = getWorkItemIds(request);

    List<WorkEntryItemEntity> lockedWorkItems = List.of();

    if (!workItemIds.isEmpty()) {

      lockedWorkItems =
          workEntryItemRepository.findAllByIdsAndBusinessIdForUpdate(workItemIds, businessId);

      if (lockedWorkItems.size() != workItemIds.size()) {
        throw new IllegalArgumentException(
            "One or more selected work items do not belong to this business");
      }
    }

    Map<Long, WorkEntryItemEntity> workItemsById = new HashMap<>();

    lockedWorkItems.forEach(item -> workItemsById.put(item.getId(), item));

    Map<Long, WorkEntryEntity> workEntryCache = new HashMap<>();

    List<InvoiceItemEntity> finalItems = new ArrayList<>();

    Set<Long> retainedWorkItemIds = new HashSet<>();

    BigDecimal subtotal = ZERO;

    /*
     * Reconcile selected work items in the order submitted by the UI.
     */
    for (Long workItemId : workItemIds) {

      WorkEntryItemEntity workItem = workItemsById.get(workItemId);

      WorkEntryEntity workEntry = getWorkEntry(workItem, businessId, workEntryCache);

      validateWorkItemFarmer(workEntry, farmer);

      InvoiceItemEntity existingInvoiceItem = existingWorkItems.get(workItemId);

      if (existingInvoiceItem != null) {

        /*
         * Reuse the original invoice item snapshot.
         * Do not overwrite description, quantity or amount
         * from the potentially modified source work item.
         */
        finalItems.add(existingInvoiceItem);

        retainedWorkItemIds.add(workItemId);

        subtotal = subtotal.add(normalizeMoney(existingInvoiceItem.getAmount()));

      } else {

        /*
         * A newly selected work item must not belong to
         * another non-cancelled invoice.
         */
        if (invoiceItemRepository.existsActiveInvoiceForWorkEntryItemExcludingInvoice(
            workItemId, businessId, invoiceId)) {

          throw new IllegalStateException("Work item " + workItemId + " has already been invoiced");
        }

        InvoiceItemEntity newInvoiceItem =
            createWorkInvoiceItem(businessId, customer.getId(), workItem, workEntry, 0);

        finalItems.add(newInvoiceItem);

        subtotal = subtotal.add(normalizeMoney(newInvoiceItem.getAmount()));
      }
    }

    /*
     * Delete work-linked items that were removed from the invoice.
     */
    for (Map.Entry<Long, InvoiceItemEntity> entry : existingWorkItems.entrySet()) {

      if (!retainedWorkItemIds.contains(entry.getKey())) {
        itemsToDelete.add(entry.getValue());
      }
    }

    /*
     * Preserve event-linked rows, if present.
     */
    finalItems.addAll(retainedNonWorkItems);

    for (InvoiceItemEntity retainedItem : retainedNonWorkItems) {
      subtotal = subtotal.add(normalizeMoney(retainedItem.getAmount()));
    }

    /*
     * Recreate manual lines from the request.
     */
    if (request.manualItems() != null) {

      for (ManualInvoiceItemRequest manualItem : request.manualItems()) {

        InvoiceItemEntity manualInvoiceItem =
            createManualInvoiceItem(businessId, customer.getId(), manualItem, 0);

        finalItems.add(manualInvoiceItem);

        subtotal = subtotal.add(normalizeMoney(manualInvoiceItem.getAmount()));
      }
    }

    /*
     * SMALLINT UNSIGNED supports values from 0 to 65535.
     */
    if (finalItems.size() > MAX_LINE_NUMBER) {
      throw new IllegalArgumentException(
          "An invoice cannot contain more than " + MAX_LINE_NUMBER + " items");
    }

    subtotal = normalizeMoney(subtotal);

    BigDecimal discountAmount = normalizeMoney(request.discountAmount());

    BigDecimal adjustmentAmount = normalizeMoney(request.adjustmentAmount());

    BigDecimal taxAmount = normalizeMoney(request.taxAmount());

    BigDecimal totalAmount = calculateTotal(subtotal, discountAmount, adjustmentAmount, taxAmount);

    /*
     * Delete removed/manual rows and flush before reassigning line numbers.
     */
    if (!itemsToDelete.isEmpty()) {
      invoiceItemRepository.deleteAll(itemsToDelete);
      invoiceItemRepository.flush();
    }

    /*
     * Move retained rows to unused temporary line numbers.
     *
     * Temporary numbers are:
     * - Within the SMALLINT UNSIGNED range.
     * - Greater than the final sequential line-number range.
     * - Different from every currently occupied line number.
     */
    List<InvoiceItemEntity> existingFinalItems =
        finalItems.stream().filter(item -> item.getId() != null).toList();

    Set<Integer> occupiedLineNumbers = new HashSet<>();

    for (InvoiceItemEntity item : existingFinalItems) {

      if (item.getLineNumber() != null) {
        occupiedLineNumbers.add(item.getLineNumber());
      }
    }

    List<Integer> temporaryLineNumbers = new ArrayList<>();

    for (int candidate = MAX_LINE_NUMBER;
        candidate > finalItems.size() && temporaryLineNumbers.size() < existingFinalItems.size();
        candidate--) {

      if (!occupiedLineNumbers.contains(candidate)) {
        temporaryLineNumbers.add(candidate);
      }
    }

    if (temporaryLineNumbers.size() != existingFinalItems.size()) {
      throw new IllegalStateException("Unable to safely reorder invoice items");
    }

    for (int i = 0; i < existingFinalItems.size(); i++) {

      existingFinalItems.get(i).setLineNumber(temporaryLineNumbers.get(i));
    }

    /*
     * Flush temporary line numbers before applying final positions.
     */
    if (!existingFinalItems.isEmpty()) {
      invoiceItemRepository.saveAllAndFlush(existingFinalItems);
    }

    /*
     * Apply final sequential line numbers and attach new rows.
     */
    int lineNumber = 1;

    for (InvoiceItemEntity item : finalItems) {

      item.setInvoiceId(invoiceId);
      item.setBusinessId(businessId);
      item.setCustomerId(customer.getId());
      item.setLineNumber(lineNumber++);
    }

    /*
     * Update invoice header while preserving:
     * - Invoice number
     * - Original createdBy
     * - Original createdAt
     * - Invoice status
     */
    invoice.setCustomerId(customer.getId());

    invoice.setInvoiceDate(request.invoiceDate());
    invoice.setDueDate(request.dueDate());

    invoice.setBillingPeriodStart(request.billingPeriodStart());
    invoice.setBillingPeriodEnd(request.billingPeriodEnd());

    invoice.setSubtotalAmount(subtotal);
    invoice.setDiscountAmount(discountAmount);
    invoice.setAdjustmentAmount(adjustmentAmount);

    invoice.setTaxLabel(request.taxLabel());
    invoice.setTaxAmount(taxAmount);

    invoice.setTotalAmount(totalAmount);

    invoice.setNotes(request.notes());
    invoice.setTerms(request.terms());

    invoice.setCustomerNameSnapshot(customer.getName());

    InvoiceEntity savedInvoice = invoiceRepository.save(invoice);

    List<InvoiceItemEntity> savedItems = invoiceItemRepository.saveAllAndFlush(finalItems);

    /*
     * Record audit event.
     */
    Map<String, Object> auditDetails = new HashMap<>();

    auditDetails.put("invoiceNumber", savedInvoice.getInvoiceNumber());
    auditDetails.put("farmerId", farmer.getId());
    auditDetails.put("customerId", customer.getId());
    auditDetails.put("itemCount", savedItems.size());
    auditDetails.put("subtotal", subtotal);
    auditDetails.put("totalAmount", totalAmount);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "INVOICE_UPDATED",
        "INVOICE",
        savedInvoice.getId().toString(),
        auditDetails);

    return toResponse(savedInvoice, savedItems, ZERO, totalAmount);
  }

  private List<Long> getWorkItemIds(CreateInvoiceRequest request) {

    return request.workEntryItemIds() == null ? List.of() : request.workEntryItemIds();
  }

  private WorkEntryEntity getWorkEntry(
      WorkEntryItemEntity workItem, Long businessId, Map<Long, WorkEntryEntity> workEntryCache) {

    return workEntryCache.computeIfAbsent(
        workItem.getWorkEntryId(),
        workEntryId ->
            workEntryRepository
                .findByIdAndBusinessId(workEntryId, businessId)
                .orElseThrow(() -> new EntityNotFoundException("Work entry not found")));
  }

  private void validateWorkItemFarmer(WorkEntryEntity workEntry, FarmerEntity farmer) {

    if (!workEntry.getFarmerId().equals(farmer.getId())) {
      throw new IllegalArgumentException(
          "All selected work items must belong to the selected farmer");
    }
  }

  private InvoiceItemEntity createWorkInvoiceItem(
      Long businessId,
      Long customerId,
      WorkEntryItemEntity workItem,
      WorkEntryEntity workEntry,
      int lineNumber) {

    InvoiceItemEntity invoiceItem = new InvoiceItemEntity();

    invoiceItem.setBusinessId(businessId);
    invoiceItem.setCustomerId(customerId);
    invoiceItem.setWorkEntryItemId(workItem.getId());
    invoiceItem.setEventBookingId(null);
    invoiceItem.setLineNumber(lineNumber);
    invoiceItem.setDescription(buildWorkItemDescription(workItem));
    invoiceItem.setWorkDate(workEntry.getWorkDate());
    invoiceItem.setLocation(workEntry.getLocation());
    invoiceItem.setQuantity(workItem.getTotalWork());
    invoiceItem.setAmount(normalizeMoney(workItem.getAmount()));

    return invoiceItem;
  }

  private InvoiceItemEntity createManualInvoiceItem(
      Long businessId, Long customerId, ManualInvoiceItemRequest manualItem, int lineNumber) {

    InvoiceItemEntity invoiceItem = new InvoiceItemEntity();

    invoiceItem.setBusinessId(businessId);
    invoiceItem.setCustomerId(customerId);
    invoiceItem.setWorkEntryItemId(null);
    invoiceItem.setEventBookingId(null);
    invoiceItem.setLineNumber(lineNumber);
    invoiceItem.setDescription(manualItem.description().trim());
    invoiceItem.setWorkDate(manualItem.workDate());
    invoiceItem.setLocation(manualItem.location());
    invoiceItem.setQuantity(manualItem.quantity());
    invoiceItem.setAmount(normalizeMoney(manualItem.amount()));

    return invoiceItem;
  }

  private BigDecimal calculateTotal(
      BigDecimal subtotal,
      BigDecimal discountAmount,
      BigDecimal adjustmentAmount,
      BigDecimal taxAmount) {

    if (discountAmount.compareTo(subtotal) > 0) {
      throw new IllegalArgumentException("Discount cannot exceed invoice subtotal");
    }

    BigDecimal totalAmount = subtotal.subtract(discountAmount).add(adjustmentAmount).add(taxAmount);

    totalAmount = normalizeMoney(totalAmount);

    if (totalAmount.compareTo(ZERO) < 0) {
      throw new IllegalArgumentException("Invoice total cannot be negative");
    }

    return totalAmount;
  }

  private void validateRequest(CreateInvoiceRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Invoice request is required");
    }

    if (request.invoiceDate() == null) {
      throw new IllegalArgumentException("Invoice date is required");
    }

    if (request.dueDate() != null && request.dueDate().isBefore(request.invoiceDate())) {
      throw new IllegalArgumentException("Due date cannot be before invoice date");
    }

    if (request.billingPeriodStart() != null
        && request.billingPeriodEnd() != null
        && request.billingPeriodStart().isAfter(request.billingPeriodEnd())) {
      throw new IllegalArgumentException("Billing period start cannot be after billing period end");
    }

    List<Long> workItemIds = getWorkItemIds(request);

    List<ManualInvoiceItemRequest> manualItems =
        request.manualItems() == null ? List.of() : request.manualItems();

    if (workItemIds.isEmpty() && manualItems.isEmpty()) {
      throw new IllegalArgumentException(
          "At least one work item or manual invoice item is required");
    }

    if (workItemIds.stream().anyMatch(id -> id == null)) {
      throw new IllegalArgumentException("Work item IDs cannot contain null values");
    }

    Set<Long> uniqueIds = new HashSet<>(workItemIds);

    if (uniqueIds.size() != workItemIds.size()) {
      throw new IllegalArgumentException("Duplicate work item IDs are not allowed");
    }

    if (request.discountAmount() != null && request.discountAmount().compareTo(ZERO) < 0) {
      throw new IllegalArgumentException("Discount cannot be negative");
    }

    if (request.taxAmount() != null && request.taxAmount().compareTo(ZERO) < 0) {
      throw new IllegalArgumentException("Tax cannot be negative");
    }

    if (request.adjustmentAmount() != null && request.adjustmentAmount().compareTo(ZERO) < 0) {
      throw new IllegalArgumentException("Adjustment cannot be negative");
    }
  }

  private String buildWorkItemDescription(WorkEntryItemEntity workItem) {

    String workType = workItem.getWorkType();
    String workSubtype = workItem.getWorkSubtype();

    if (workSubtype == null || workSubtype.isBlank()) {
      return workType;
    }

    return workType + " - " + workSubtype;
  }

  private BigDecimal normalizeMoney(BigDecimal amount) {

    if (amount == null) {
      return ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    return amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
  }

  private InvoiceResponse toResponse(
      InvoiceEntity invoice,
      List<InvoiceItemEntity> items,
      BigDecimal paidAmount,
      BigDecimal outstandingAmount) {

    List<InvoiceItemResponse> itemResponses =
        items.stream()
            .map(item ->
                new InvoiceItemResponse(
                    item.getId(),
                    item.getWorkEntryItemId(),
                    item.getLineNumber(),
                    item.getDescription(),
                    item.getWorkDate(),
                    item.getLocation(),
                    item.getQuantity(),
                    item.getAmount()))
            .toList();

    return new InvoiceResponse(
        invoice.getId(),
        invoice.getBusinessId(),
        invoice.getCustomerId(),
        invoice.getInvoiceNumber(),
        invoice.getInvoiceDate(),
        invoice.getDueDate(),
        invoice.getBillingPeriodStart(),
        invoice.getBillingPeriodEnd(),
        invoice.getCurrencyCode(),
        invoice.getSubtotalAmount(),
        invoice.getDiscountAmount(),
        invoice.getAdjustmentAmount(),
        invoice.getTaxLabel(),
        invoice.getTaxAmount(),
        invoice.getTotalAmount(),
        paidAmount,
        outstandingAmount,
        InvoiceDisplayStatus.valueOf(invoice.getStatus()),
        invoice.getNotes(),
        invoice.getTerms(),
        invoice.getBusinessNameSnapshot(),
        invoice.getBusinessAddressSnapshot(),
        invoice.getBusinessPhoneSnapshot(),
        invoice.getBusinessEmailSnapshot(),
        invoice.getCustomerNameSnapshot(),
        invoice.getCustomerAddressSnapshot(),
        invoice.getCustomerPhoneSnapshot(),
        invoice.getIssuedAt(),
        invoice.getCreatedAt(),
        itemResponses);
  }

  @Override
  @Transactional(readOnly = true)
  public List<AvailableInvoiceWorkItemResponse> getAvailableWorkItems(
      Long businessId, Long farmerId) {

    businessAccessService.requireBusinessReadAccess(businessId);

    farmerRepository
        .findByIdAndBusinessId(farmerId, businessId)
        .orElseThrow(
            () -> new EntityNotFoundException("Farmer not found in the selected business"));

    return workEntryItemRepository.findAvailableInvoiceWorkItems(businessId, farmerId);
  }

  @Override
  @Transactional(readOnly = true)
  public InvoiceResponse getInvoiceDetails(Long businessId, Long invoiceId) {

    businessAccessService.requireBusinessReadAccess(businessId);

    InvoiceEntity invoice =
        invoiceRepository
            .findByIdAndBusinessId(invoiceId, businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Invoice not found with ID: " + invoiceId));

    List<InvoiceItemEntity> invoiceItems =
        invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(invoiceId);

    // Payment integration is not yet available.
    BigDecimal paidAmount = BigDecimal.ZERO;

    BigDecimal outstandingAmount =
        invoice.getTotalAmount().subtract(paidAmount).max(BigDecimal.ZERO);

    return toResponse(invoice, invoiceItems, paidAmount, outstandingAmount);
  }

  @Override
  @Transactional(readOnly = true)
  public Page<InvoiceResponse> getInvoices(
      Long businessId, Long customerId, String status, Pageable pageable) {

    businessAccessService.requireBusinessReadAccess(businessId);

    Page<InvoiceEntity> invoices;

    boolean hasCustomerFilter = customerId != null;
    boolean hasStatusFilter = status != null && !status.isBlank();

    String normalizedStatus = null;

    if (hasStatusFilter) {
      normalizedStatus = status.trim().toUpperCase();

      try {
        InvoiceStatus.valueOf(normalizedStatus);
      } catch (IllegalArgumentException exception) {
        throw new IllegalArgumentException("Invalid invoice status: " + status);
      }
    }

    if (hasCustomerFilter && hasStatusFilter) {
      invoices =
          invoiceRepository.findAllByBusinessIdAndCustomerIdAndStatus(
              businessId, customerId, normalizedStatus, pageable);

    } else if (hasCustomerFilter) {
      invoices =
          invoiceRepository.findAllByBusinessIdAndCustomerId(businessId, customerId, pageable);

    } else if (hasStatusFilter) {
      invoices =
          invoiceRepository.findAllByBusinessIdAndStatus(businessId, normalizedStatus, pageable);

    } else {
      invoices = invoiceRepository.findAllByBusinessId(businessId, pageable);
    }

    return invoices.map(invoice -> {
      List<InvoiceItemEntity> items =
          invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(invoice.getId());

      // Payment integration is not yet available.
      BigDecimal paidAmount = ZERO;

      BigDecimal outstandingAmount = invoice.getTotalAmount().subtract(paidAmount).max(ZERO);

      return toResponse(invoice, items, paidAmount, outstandingAmount);
    });
  }

  @Override
  @Transactional
  public InvoiceResponse cancelInvoice(Long businessId, Long invoiceId, String reason) {

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(() -> new EntityNotFoundException("Active business not found"));

    InvoiceEntity invoice =
        invoiceRepository
            .findByIdAndBusinessId(invoiceId, businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Invoice not found with ID: " + invoiceId));

    String currentStatus = invoice.getStatus();

    if (!InvoiceStatus.DRAFT.name().equals(currentStatus)
        && !InvoiceStatus.ISSUED.name().equals(currentStatus)) {
      throw new IllegalStateException("Only draft or issued invoices can be cancelled");
    }

    String normalizedReason = reason == null ? null : reason.trim();

    if (normalizedReason != null && normalizedReason.isBlank()) {
      normalizedReason = null;
    }

    if (normalizedReason != null && normalizedReason.length() > 1000) {
      throw new IllegalArgumentException("Cancellation reason cannot exceed 1000 characters");
    }

    invoice.setStatus(InvoiceStatus.CANCELLED.name());
    invoice.setCancelledAt(LocalDateTime.now());
    invoice.setCancelledBy(actorUserId);
    invoice.setCancellationReason(normalizedReason);

    InvoiceEntity savedInvoice = invoiceRepository.save(invoice);

    List<InvoiceItemEntity> invoiceItems =
        invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(invoiceId);

    Map<String, Object> auditDetails = new HashMap<>();
    auditDetails.put("invoiceNumber", savedInvoice.getInvoiceNumber());
    auditDetails.put("previousStatus", currentStatus);
    auditDetails.put("newStatus", InvoiceStatus.CANCELLED.name());
    auditDetails.put("reason", normalizedReason);
    auditDetails.put("itemCount", invoiceItems.size());

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "INVOICE_CANCELLED",
        "INVOICE",
        savedInvoice.getId().toString(),
        auditDetails);

    return toResponse(savedInvoice, invoiceItems, ZERO, savedInvoice.getTotalAmount());
  }

  @Override
  @Transactional
  public InvoiceResponse issueInvoice(Long businessId, Long invoiceId) {

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(() -> new EntityNotFoundException("Active business not found"));

    InvoiceEntity invoice =
        invoiceRepository
            .findByIdAndBusinessId(invoiceId, businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Invoice not found with ID: " + invoiceId));

    // Only DRAFT invoices can be issued.
    if (!InvoiceStatus.DRAFT.name().equals(invoice.getStatus())) {
      throw new IllegalStateException("Only draft invoices can be issued");
    }

    // Verify that the invoice contains at least one item.
    List<InvoiceItemEntity> invoiceItems =
        invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(invoiceId);

    if (invoiceItems == null || invoiceItems.isEmpty()) {
      throw new IllegalStateException("Cannot issue an invoice without invoice items");
    }

    // Update invoice status and issue timestamp.
    LocalDateTime issuedAt = LocalDateTime.now();

    invoice.setStatus(InvoiceStatus.ISSUED.name());
    invoice.setIssuedAt(issuedAt);

    InvoiceEntity savedInvoice = invoiceRepository.save(invoice);

    // Record audit event.
    Map<String, Object> auditDetails = new HashMap<>();
    auditDetails.put("invoiceNumber", savedInvoice.getInvoiceNumber());
    auditDetails.put("previousStatus", InvoiceStatus.DRAFT.name());
    auditDetails.put("newStatus", InvoiceStatus.ISSUED.name());
    auditDetails.put("issuedAt", issuedAt);
    auditDetails.put("itemCount", invoiceItems.size());
    auditDetails.put("totalAmount", savedInvoice.getTotalAmount());

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "INVOICE_ISSUED",
        "INVOICE",
        savedInvoice.getId().toString(),
        auditDetails);

    return toResponse(savedInvoice, invoiceItems, ZERO, savedInvoice.getTotalAmount());
  }
}
