package com.jkservice.payment.service.impl;

import com.jkservice.audit.service.AuditLogService;
import com.jkservice.business.entity.BusinessEntity;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.business.service.BusinessAccessService;
import com.jkservice.customer.entity.CustomerEntity;
import com.jkservice.customer.repository.CustomerRepository;
import com.jkservice.invoice.entity.InvoiceEntity;
import com.jkservice.invoice.repository.InvoiceRepository;
import com.jkservice.payment.dto.request.AllocatePaymentRequest;
import com.jkservice.payment.dto.request.RecordPaymentRequest;
import com.jkservice.payment.dto.request.ReversePaymentRequest;
import com.jkservice.payment.dto.response.PaymentAllocationResponse;
import com.jkservice.payment.dto.response.PaymentResponse;
import com.jkservice.payment.dto.response.PaymentReversalResponse;
import com.jkservice.payment.dto.response.PaymentSummaryResponse;
import com.jkservice.payment.entity.InvoiceAdjustmentEntity;
import com.jkservice.payment.entity.PaymentAllocationEntity;
import com.jkservice.payment.entity.PaymentEntity;
import com.jkservice.payment.entity.PaymentReversalEntity;
import com.jkservice.payment.repository.InvoiceAdjustmentRepository;
import com.jkservice.payment.repository.PaymentAllocationRepository;
import com.jkservice.payment.repository.PaymentRepository;
import com.jkservice.payment.repository.PaymentReversalRepository;
import com.jkservice.payment.service.PaymentService;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentServiceImpl implements PaymentService {

  private static final Set<String> SUPPORTED_PAYMENT_MODES =
      Set.of("CASH", "UPI", "BANK_TRANSFER", "CHEQUE", "CARD", "OTHER");

  private final PaymentRepository paymentRepository;
  private final BusinessRepository businessRepository;
  private final CustomerRepository customerRepository;
  private final BusinessAccessService businessAccessService;
  private final AuditLogService auditLogService;
  private final PaymentAllocationRepository paymentAllocationRepository;
  private final PaymentReversalRepository paymentReversalRepository;
  private final InvoiceRepository invoiceRepository;
  private final InvoiceAdjustmentRepository invoiceAdjustmentRepository;

  public PaymentServiceImpl(
      PaymentRepository paymentRepository,
      BusinessRepository businessRepository,
      CustomerRepository customerRepository,
      BusinessAccessService businessAccessService,
      AuditLogService auditLogService,
      PaymentAllocationRepository paymentAllocationRepository,
      PaymentReversalRepository paymentReversalRepository,
      InvoiceRepository invoiceRepository,
      InvoiceAdjustmentRepository invoiceAdjustmentRepository) {

    this.paymentRepository = paymentRepository;
    this.businessRepository = businessRepository;
    this.customerRepository = customerRepository;
    this.businessAccessService = businessAccessService;
    this.auditLogService = auditLogService;
    this.paymentAllocationRepository = paymentAllocationRepository;
    this.paymentReversalRepository = paymentReversalRepository;
    this.invoiceRepository = invoiceRepository;
    this.invoiceAdjustmentRepository = invoiceAdjustmentRepository;
  }

  @Override
  @Transactional
  public PaymentResponse recordPayment(
      Long businessId, Long customerId, RecordPaymentRequest request) {

    validateRequest(request);

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Active business not found: " + businessId));

    CustomerEntity customer =
        customerRepository
            .findByIdAndBusinessId(customerId, businessId)
            .orElseThrow(() ->
                new EntityNotFoundException("Customer not found in this business: " + customerId));

    if (!customer.isActive()) {
      throw new IllegalStateException("Cannot record payment for an inactive customer");
    }

    String paymentMode = normalize(request.paymentMode());
    String referenceNumber = normalizeNullable(request.referenceNumber());
    String notes = normalizeNullable(request.notes());

    BigDecimal amount = request.amount().setScale(2);

    String requestHash =
        calculateRequestHash(
            businessId.toString(),
            customerId.toString(),
            request.paymentDate().toString(),
            amount.toPlainString(),
            paymentMode,
            referenceNumber,
            notes,
            business.getCurrencyCode());

    String idempotencyKey = request.idempotencyKey().trim();

    // Return the original result when the same request is submitted again.
    var existingPayment =
        paymentRepository.findByBusinessIdAndIdempotencyKey(businessId, idempotencyKey);

    if (existingPayment.isPresent()) {
      PaymentEntity existing = existingPayment.get();

      if (!existing.getRequestHash().equals(requestHash)) {
        throw new IllegalStateException(
            "Idempotency key has already been used with a different payment request");
      }

      if (!existing.getCustomerId().equals(customerId)) {
        throw new IllegalStateException("Idempotency key belongs to a different customer");
      }

      return toResponse(existing);
    }

    PaymentEntity payment = new PaymentEntity();

    payment.setBusinessId(businessId);
    payment.setCustomerId(customerId);
    payment.setPaymentDate(request.paymentDate());
    payment.setAmount(amount);
    payment.setPaymentMode(paymentMode);
    payment.setReferenceNumber(referenceNumber);
    payment.setIdempotencyKey(idempotencyKey);
    payment.setRequestHash(requestHash);
    payment.setCurrencyCode(business.getCurrencyCode());
    payment.setNotes(notes);
    payment.setCreatedBy(actorUserId);

    PaymentEntity savedPayment = paymentRepository.saveAndFlush(payment);

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "PAYMENT_RECORDED",
        "PAYMENT",
        savedPayment.getId().toString(),
        java.util.Map.of(
            "customerId", customerId,
            "paymentDate", request.paymentDate().toString(),
            "amount", amount.toPlainString(),
            "paymentMode", paymentMode,
            "currencyCode", business.getCurrencyCode()));

    return toResponse(savedPayment);
  }

  private void validateRequest(RecordPaymentRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Payment request is required");
    }

    if (request.paymentDate() == null) {
      throw new IllegalArgumentException("Payment date is required");
    }

    if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Payment amount must be greater than zero");
    }

    if (request.amount().scale() > 2) {
      throw new IllegalArgumentException("Payment amount cannot have more than 2 decimal places");
    }

    if (request.paymentMode() == null || request.paymentMode().isBlank()) {
      throw new IllegalArgumentException("Payment mode is required");
    }

    String paymentMode = normalize(request.paymentMode());

    if (!SUPPORTED_PAYMENT_MODES.contains(paymentMode)) {
      throw new IllegalArgumentException("Unsupported payment mode: " + paymentMode);
    }

    if (request.idempotencyKey() == null
        || request.idempotencyKey().isBlank()
        || request.idempotencyKey().length() > 100) {
      throw new IllegalArgumentException("A valid idempotency key is required");
    }

    if (request.referenceNumber() != null && request.referenceNumber().length() > 100) {
      throw new IllegalArgumentException("Reference number cannot exceed 100 characters");
    }
  }

  private PaymentResponse toResponse(PaymentEntity payment) {

    return new PaymentResponse(
        payment.getId(),
        payment.getBusinessId(),
        payment.getCustomerId(),
        payment.getPaymentDate(),
        payment.getAmount(),
        payment.getPaymentMode(),
        payment.getReferenceNumber(),
        payment.getCurrencyCode(),
        payment.getNotes(),
        payment.getCreatedAt());
  }

  private String normalize(String value) {
    return value.trim().toUpperCase(java.util.Locale.ROOT);
  }

  private String normalizeNullable(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private String calculateRequestHash(String... values) {

    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");

      for (String value : values) {
        String normalized = value == null ? "" : value;

        // Length-prefix each field to avoid ambiguous concatenations.
        byte[] bytes = normalized.getBytes(StandardCharsets.UTF_8);
        digest.update(java.nio.ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        digest.update(bytes);
      }

      return HexFormat.of().formatHex(digest.digest());

    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
    }
  }

  @Override
  @Transactional(readOnly = true)
  public Page<PaymentResponse> getPayments(Long businessId, Long customerId, Pageable pageable) {
    businessAccessService.requireBusinessReadAccess(businessId);

    return paymentRepository
        .findByBusinessIdAndCustomerId(businessId, customerId, pageable)
        .map(this::toResponse);
  }

  @Override
  @Transactional(readOnly = true)
  public PaymentResponse getPayment(Long businessId, Long customerId, Long paymentId) {
    businessAccessService.requireBusinessReadAccess(businessId);

    PaymentEntity payment =
        paymentRepository
            .findByIdAndBusinessIdAndCustomerId(paymentId, businessId, customerId)
            .orElseThrow(
                () -> new EntityNotFoundException("Payment not found with id: " + paymentId));

    return toResponse(payment);
  }

  @Override
  @Transactional(readOnly = true)
  public PaymentSummaryResponse getPaymentSummary(
      Long businessId, Long customerId, Long paymentId) {
    businessAccessService.requireBusinessReadAccess(businessId);

    PaymentEntity payment =
        paymentRepository
            .findByIdAndBusinessIdAndCustomerId(paymentId, businessId, customerId)
            .orElseThrow(
                () -> new EntityNotFoundException("Payment not found with id: " + paymentId));

    List<PaymentAllocationEntity> allocations =
        paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            paymentId, businessId, customerId);

    List<PaymentReversalEntity> reversals =
        paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            paymentId, businessId, customerId);

    BigDecimal totalReceived = payment.getAmount();

    BigDecimal totalAllocated = calculateNetAllocation(allocations);

    BigDecimal totalReversed = calculateNetReversal(reversals);

    BigDecimal availableAmount = totalReceived.subtract(totalAllocated).subtract(totalReversed);

    if (availableAmount.signum() < 0) {
      throw new IllegalStateException(
          "Payment financial transactions are inconsistent. "
              + "Available amount cannot be negative.");
    }

    return new PaymentSummaryResponse(
        totalReceived, totalAllocated, availableAmount, totalReversed, payment.getCurrencyCode());
  }

  private BigDecimal calculateNetAllocation(List<PaymentAllocationEntity> transactions) {
    Map<Long, Integer> signs = new HashMap<>();
    BigDecimal netAmount = BigDecimal.ZERO;

    for (PaymentAllocationEntity transaction : transactions) {
      int sign;

      if ("ALLOCATION".equals(transaction.getTransactionType())) {
        sign = 1;
      } else if ("COMPENSATION".equals(transaction.getTransactionType())) {
        Integer parentSign = signs.get(transaction.getRelatedTransactionId());

        if (parentSign == null) {
          throw new IllegalStateException(
              "Invalid allocation compensation chain. "
                  + "Parent transaction not found: "
                  + transaction.getRelatedTransactionId());
        }

        sign = -parentSign;
      } else {
        throw new IllegalStateException(
            "Unsupported allocation transaction type: " + transaction.getTransactionType());
      }

      signs.put(transaction.getId(), sign);

      BigDecimal amount = transaction.getAllocatedAmount();

      netAmount = sign > 0 ? netAmount.add(amount) : netAmount.subtract(amount);
    }

    return netAmount;
  }

  private BigDecimal calculateNetReversal(List<PaymentReversalEntity> transactions) {
    Map<Long, Integer> signs = new HashMap<>();
    BigDecimal netAmount = BigDecimal.ZERO;

    for (PaymentReversalEntity transaction : transactions) {
      int sign;

      if ("REVERSAL".equals(transaction.getTransactionType())) {
        sign = 1;
      } else if ("COMPENSATION".equals(transaction.getTransactionType())) {
        Integer parentSign = signs.get(transaction.getRelatedTransactionId());

        if (parentSign == null) {
          throw new IllegalStateException(
              "Invalid reversal compensation chain. "
                  + "Parent transaction not found: "
                  + transaction.getRelatedTransactionId());
        }

        sign = -parentSign;
      } else {
        throw new IllegalStateException(
            "Unsupported reversal transaction type: " + transaction.getTransactionType());
      }

      signs.put(transaction.getId(), sign);

      BigDecimal amount = transaction.getAmount();

      netAmount = sign > 0 ? netAmount.add(amount) : netAmount.subtract(amount);
    }

    return netAmount;
  }

  @Override
  @Transactional
  public PaymentAllocationResponse allocatePayment(
      Long businessId, Long customerId, Long paymentId, AllocatePaymentRequest request) {

    validateAllocationRequest(request);

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    String idempotencyKey = request.idempotencyKey().trim();
    BigDecimal amount = request.amount().setScale(2);

    // Lock payment first.
    PaymentEntity payment =
        paymentRepository
            .findByIdAndBusinessIdAndCustomerIdForUpdate(paymentId, businessId, customerId)
            .orElseThrow(
                () -> new EntityNotFoundException("Payment not found with id: " + paymentId));

    // Lock invoice second.
    InvoiceEntity invoice =
        invoiceRepository
            .findByIdAndBusinessIdAndCustomerIdForUpdate(
                request.invoiceId(), businessId, customerId)
            .orElseThrow(() ->
                new EntityNotFoundException("Invoice not found with id: " + request.invoiceId()));

    // Calculate request fingerprint.
    String requestHash =
        calculateRequestHash(
            businessId.toString(),
            customerId.toString(),
            paymentId.toString(),
            invoice.getId().toString(),
            amount.toPlainString());

    // Handle idempotent retry.
    var existingAllocation =
        paymentAllocationRepository.findByBusinessIdAndIdempotencyKey(businessId, idempotencyKey);

    if (existingAllocation.isPresent()) {
      PaymentAllocationEntity existing = existingAllocation.get();

      if (!existing.getRequestHash().equals(requestHash)) {
        throw new IllegalStateException(
            "Idempotency key has already been used with a different allocation request");
      }

      if (!existing.getPaymentId().equals(paymentId)
          || !existing.getInvoiceId().equals(invoice.getId())
          || !existing.getCustomerId().equals(customerId)) {
        throw new IllegalStateException("Idempotency key belongs to a different allocation");
      }

      return toAllocationResponse(existing);
    }

    // Verify payment and invoice currency.
    if (!payment.getCurrencyCode().equals(invoice.getCurrencyCode())) {
      throw new IllegalStateException("Payment and invoice currencies do not match");
    }

    // Draft and cancelled invoices cannot receive allocations.
    if ("DRAFT".equals(invoice.getStatus()) || "CANCELLED".equals(invoice.getStatus())) {
      throw new IllegalStateException(
          "Payment cannot be allocated to a draft or cancelled invoice");
    }

    // Calculate available payment balance.
    List<PaymentAllocationEntity> paymentAllocations =
        paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            paymentId, businessId, customerId);

    List<PaymentReversalEntity> paymentReversals =
        paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            paymentId, businessId, customerId);

    BigDecimal netAllocated = calculateNetAllocation(paymentAllocations);

    BigDecimal netReversed = calculateNetReversal(paymentReversals);

    BigDecimal availableAmount = payment.getAmount().subtract(netAllocated).subtract(netReversed);

    if (availableAmount.signum() < 0) {
      throw new IllegalStateException("Payment financial transactions are inconsistent");
    }

    if (amount.compareTo(availableAmount) > 0) {
      throw new IllegalStateException(
          "Allocation amount exceeds available payment balance. Available: " + availableAmount);
    }

    // Calculate invoice outstanding balance.
    List<PaymentAllocationEntity> invoiceAllocations =
        paymentAllocationRepository.findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            invoice.getId(), businessId, customerId);

    List<InvoiceAdjustmentEntity> adjustments =
        invoiceAdjustmentRepository.findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            invoice.getId(), businessId, customerId);

    BigDecimal invoiceAllocated = calculateNetAllocation(invoiceAllocations);

    BigDecimal invoiceAdjustments = calculateNetAdjustment(adjustments);

    BigDecimal outstandingAmount =
        invoice.getTotalAmount().subtract(invoiceAllocated).subtract(invoiceAdjustments);

    if (outstandingAmount.signum() < 0) {
      throw new IllegalStateException("Invoice financial transactions are inconsistent");
    }

    if (amount.compareTo(outstandingAmount) > 0) {
      throw new IllegalStateException(
          "Allocation amount exceeds invoice outstanding balance. Outstanding: "
              + outstandingAmount);
    }

    // Persist original allocation transaction.
    PaymentAllocationEntity allocation = new PaymentAllocationEntity();

    allocation.setBusinessId(businessId);
    allocation.setCustomerId(customerId);
    allocation.setPaymentId(paymentId);
    allocation.setInvoiceId(invoice.getId());
    allocation.setTransactionType("ALLOCATION");
    allocation.setRelatedTransactionId(null);
    allocation.setAllocatedAmount(amount);
    allocation.setIdempotencyKey(idempotencyKey);
    allocation.setRequestHash(requestHash);
    allocation.setCreatedBy(actorUserId);

    PaymentAllocationEntity saved = paymentAllocationRepository.saveAndFlush(allocation);

    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Active business not found: " + businessId));

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "PAYMENT_ALLOCATED",
        "PAYMENT_ALLOCATION",
        saved.getId().toString(),
        Map.of(
            "paymentId", paymentId,
            "invoiceId", invoice.getId(),
            "customerId", customerId,
            "allocatedAmount", amount.toPlainString(),
            "currencyCode", payment.getCurrencyCode()));

    return toAllocationResponse(saved);
  }

  private void validateAllocationRequest(AllocatePaymentRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Allocation request is required");
    }

    if (request.invoiceId() == null || request.invoiceId() <= 0) {
      throw new IllegalArgumentException("A valid invoice ID is required");
    }

    if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Allocation amount must be greater than zero");
    }

    if (request.amount().scale() > 2) {
      throw new IllegalArgumentException(
          "Allocation amount cannot have more than 2 decimal places");
    }

    if (request.idempotencyKey() == null
        || request.idempotencyKey().isBlank()
        || request.idempotencyKey().length() > 100) {
      throw new IllegalArgumentException("A valid idempotency key is required");
    }
  }

  private PaymentAllocationResponse toAllocationResponse(PaymentAllocationEntity allocation) {

    return new PaymentAllocationResponse(
        allocation.getId(),
        allocation.getBusinessId(),
        allocation.getCustomerId(),
        allocation.getPaymentId(),
        allocation.getInvoiceId(),
        allocation.getTransactionType(),
        allocation.getRelatedTransactionId(),
        allocation.getAllocatedAmount(),
        allocation.getCreatedAt());
  }

  @Override
  @Transactional
  public PaymentReversalResponse reversePayment(
      Long businessId, Long customerId, Long paymentId, ReversePaymentRequest request) {

    validateReversalRequest(request);

    businessAccessService.requireBusinessWriteAccess(businessId);

    Long actorUserId = businessAccessService.getCurrentUserId();

    String idempotencyKey = request.idempotencyKey().trim();
    BigDecimal amount = request.amount().setScale(2);

    // Lock payment to prevent concurrent financial modifications.
    PaymentEntity payment =
        paymentRepository
            .findByIdAndBusinessIdAndCustomerIdForUpdate(paymentId, businessId, customerId)
            .orElseThrow(
                () -> new EntityNotFoundException("Payment not found with id: " + paymentId));

    // Calculate request hash using all business-relevant request fields.
    String requestHash =
        calculateRequestHash(
            businessId.toString(),
            customerId.toString(),
            paymentId.toString(),
            request.transactionDate().toString(),
            amount.toPlainString(),
            normalizeOptional(request.transactionMode()),
            normalizeOptional(request.referenceNumber()),
            request.reason().trim());

    // Handle idempotent retries before financial validation.
    var existingReversal =
        paymentReversalRepository.findByBusinessIdAndIdempotencyKey(businessId, idempotencyKey);

    if (existingReversal.isPresent()) {

      PaymentReversalEntity existing = existingReversal.get();

      if (!existing.getRequestHash().equals(requestHash)) {
        throw new IllegalStateException(
            "Idempotency key has already been used with a different reversal request");
      }

      if (!existing.getPaymentId().equals(paymentId)
          || !existing.getCustomerId().equals(customerId)) {
        throw new IllegalStateException("Idempotency key belongs to a different payment reversal");
      }

      return toPaymentReversalResponse(existing);
    }

    // Read existing financial transactions.
    List<PaymentAllocationEntity> paymentAllocations =
        paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            paymentId, businessId, customerId);

    List<PaymentReversalEntity> paymentReversals =
        paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            paymentId, businessId, customerId);

    BigDecimal netAllocated = calculateNetAllocation(paymentAllocations);

    BigDecimal netReversed = calculateNetReversal(paymentReversals);

    // Only unallocated and unreversed funds can be reversed.
    BigDecimal availableReversibleAmount =
        payment.getAmount().subtract(netAllocated).subtract(netReversed);

    if (availableReversibleAmount.signum() < 0) {
      throw new IllegalStateException("Payment financial transactions are inconsistent");
    }

    if (amount.compareTo(availableReversibleAmount) > 0) {
      throw new IllegalStateException(
          "Reversal amount exceeds available reversible balance. Available: "
              + availableReversibleAmount);
    }

    // Create reversal ledger entry.
    PaymentReversalEntity reversal = new PaymentReversalEntity();

    reversal.setBusinessId(businessId);
    reversal.setCustomerId(customerId);
    reversal.setPaymentId(paymentId);
    reversal.setTransactionType("REVERSAL");
    reversal.setRelatedTransactionId(null);
    reversal.setTransactionDate(request.transactionDate());
    reversal.setAmount(amount);
    reversal.setTransactionMode(normalizeOptional(request.transactionMode()));
    reversal.setReferenceNumber(normalizeOptional(request.referenceNumber()));
    reversal.setReason(request.reason().trim());
    reversal.setIdempotencyKey(idempotencyKey);
    reversal.setRequestHash(requestHash);
    reversal.setCreatedBy(actorUserId);

    PaymentReversalEntity saved = paymentReversalRepository.saveAndFlush(reversal);

    // Audit logging.
    BusinessEntity business =
        businessRepository
            .findByIdAndActiveTrue(businessId)
            .orElseThrow(
                () -> new EntityNotFoundException("Active business not found: " + businessId));

    Map<String, Object> auditDetails = new HashMap<>();
    auditDetails.put("paymentId", paymentId);
    auditDetails.put("customerId", customerId);
    auditDetails.put("reversalAmount", amount.toPlainString());
    auditDetails.put("currencyCode", payment.getCurrencyCode());
    auditDetails.put("transactionDate", request.transactionDate().toString());

    if (saved.getTransactionMode() != null) {
      auditDetails.put("transactionMode", saved.getTransactionMode());
    }

    if (saved.getReferenceNumber() != null) {
      auditDetails.put("referenceNumber", saved.getReferenceNumber());
    }

    auditDetails.put("reason", saved.getReason());

    auditLogService.record(
        business.getOrganizationId(),
        businessId,
        actorUserId,
        "PAYMENT_REVERSED",
        "PAYMENT_REVERSAL",
        saved.getId().toString(),
        auditDetails);

    return toPaymentReversalResponse(saved);
  }

  private void validateReversalRequest(ReversePaymentRequest request) {

    if (request == null) {
      throw new IllegalArgumentException("Reversal request is required");
    }

    if (request.transactionDate() == null) {
      throw new IllegalArgumentException("Transaction date is required");
    }

    if (request.transactionDate().isAfter(LocalDate.now())) {
      throw new IllegalArgumentException("Reversal date cannot be in the future");
    }

    if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Reversal amount must be greater than zero");
    }

    if (request.amount().scale() > 2) {
      throw new IllegalArgumentException(
          "Reversal amount cannot have more than two decimal places");
    }

    if (request.reason() == null || request.reason().isBlank()) {
      throw new IllegalArgumentException("Reversal reason is required");
    }

    if (request.reason().length() > 1000) {
      throw new IllegalArgumentException("Reversal reason cannot exceed 1000 characters");
    }

    if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
      throw new IllegalArgumentException("Idempotency key is required");
    }

    if (request.idempotencyKey().length() > 100) {
      throw new IllegalArgumentException("Idempotency key cannot exceed 100 characters");
    }

    if (request.transactionMode() != null && request.transactionMode().length() > 30) {
      throw new IllegalArgumentException("Transaction mode cannot exceed 30 characters");
    }

    if (request.referenceNumber() != null && request.referenceNumber().length() > 100) {
      throw new IllegalArgumentException("Reference number cannot exceed 100 characters");
    }
  }

  private String normalizeOptional(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }

  private PaymentReversalResponse toPaymentReversalResponse(PaymentReversalEntity reversal) {

    return new PaymentReversalResponse(
        reversal.getId(),
        reversal.getBusinessId(),
        reversal.getCustomerId(),
        reversal.getPaymentId(),
        reversal.getTransactionType(),
        reversal.getRelatedTransactionId(),
        reversal.getTransactionDate(),
        reversal.getAmount(),
        reversal.getTransactionMode(),
        reversal.getReferenceNumber(),
        reversal.getReason(),
        reversal.getCreatedAt());
  }

  private BigDecimal calculateNetAdjustment(List<InvoiceAdjustmentEntity> transactions) {

    Map<Long, Integer> signs = new HashMap<>();
    BigDecimal netAmount = BigDecimal.ZERO;

    for (InvoiceAdjustmentEntity transaction : transactions) {

      int sign;

      if ("ADJUSTMENT".equals(transaction.getTransactionType())) {
        sign = 1;

      } else if ("COMPENSATION".equals(transaction.getTransactionType())) {

        Integer parentSign = signs.get(transaction.getRelatedTransactionId());

        if (parentSign == null) {
          throw new IllegalStateException(
              "Invalid invoice adjustment compensation chain. Parent transaction not found: "
                  + transaction.getRelatedTransactionId());
        }

        sign = -parentSign;

      } else {
        throw new IllegalStateException(
            "Unsupported invoice adjustment transaction type: " + transaction.getTransactionType());
      }

      signs.put(transaction.getId(), sign);

      BigDecimal amount = transaction.getAmount();

      netAmount = sign > 0 ? netAmount.add(amount) : netAmount.subtract(amount);
    }

    return netAmount;
  }
}
