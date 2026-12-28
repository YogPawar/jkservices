package com.jkservice.payment.service;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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
import com.jkservice.payment.entity.PaymentAllocationEntity;
import com.jkservice.payment.entity.PaymentEntity;
import com.jkservice.payment.entity.PaymentReversalEntity;
import com.jkservice.payment.repository.InvoiceAdjustmentRepository;
import com.jkservice.payment.repository.PaymentAllocationRepository;
import com.jkservice.payment.repository.PaymentRepository;
import com.jkservice.payment.repository.PaymentReversalRepository;
import com.jkservice.payment.service.impl.PaymentServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

  private static final Long BUSINESS_ID = 1L;
  private static final Long CUSTOMER_ID = 25L;
  private static final Long PAYMENT_ID = 101L;
  private static final Long ACTOR_ID = 5L;

  private static final LocalDate PAYMENT_DATE = LocalDate.of(2026, 12, 27);

  private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 27, 14, 30);

  @Mock private PaymentRepository paymentRepository;

  @Mock private BusinessRepository businessRepository;

  @Mock private CustomerRepository customerRepository;

  @Mock private BusinessAccessService businessAccessService;

  @Mock private AuditLogService auditLogService;

  @Mock private PaymentAllocationRepository paymentAllocationRepository;

  @Mock private PaymentReversalRepository paymentReversalRepository;

  @InjectMocks private PaymentServiceImpl paymentService;

  @Mock private InvoiceRepository invoiceRepository;
  @Mock private InvoiceAdjustmentRepository invoiceAdjustmentRepository;

  private PaymentEntity payment;

  @BeforeEach
  void setUp() {
    payment = mock(PaymentEntity.class);
  }

  private void stubPaymentResponseFields() {
    when(payment.getId()).thenReturn(PAYMENT_ID);
    when(payment.getBusinessId()).thenReturn(BUSINESS_ID);
    when(payment.getCustomerId()).thenReturn(CUSTOMER_ID);
    when(payment.getPaymentDate()).thenReturn(PAYMENT_DATE);
    when(payment.getAmount()).thenReturn(new BigDecimal("10000.00"));
    when(payment.getPaymentMode()).thenReturn("UPI");
    when(payment.getReferenceNumber()).thenReturn("UPI-123");
    when(payment.getCurrencyCode()).thenReturn("INR");
    when(payment.getNotes()).thenReturn("Customer payment");
    when(payment.getCreatedAt()).thenReturn(CREATED_AT);
  }

  private RecordPaymentRequest validRequest() {
    return new RecordPaymentRequest(
        PAYMENT_DATE,
        new BigDecimal("10000.00"),
        "UPI",
        "UPI-123",
        "payment-test-001",
        "Customer payment");
  }

  private void assertMoney(String expected, BigDecimal actual) {
    assertNotNull(actual);
    assertEquals(
        0,
        new BigDecimal(expected).compareTo(actual),
        "Expected monetary value " + expected + " but was " + actual);
  }

  @Test
  void recordPayment_shouldSavePaymentAndAudit_whenRequestIsValid() {
    BusinessEntity business = mock(BusinessEntity.class);
    CustomerEntity customer = mock(CustomerEntity.class);

    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));
    when(business.getOrganizationId()).thenReturn(10L);
    when(business.getCurrencyCode()).thenReturn("INR");

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(customer));
    when(customer.isActive()).thenReturn(true);

    when(paymentRepository.findByBusinessIdAndIdempotencyKey(BUSINESS_ID, "payment-test-001"))
        .thenReturn(Optional.empty());

    when(paymentRepository.saveAndFlush(any(PaymentEntity.class)))
        .thenAnswer(invocation -> {
          PaymentEntity saved = invocation.getArgument(0);
          saved.setId(PAYMENT_ID);
          return saved;
        });

    PaymentResponse response =
        paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, validRequest());

    assertNotNull(response);
    assertEquals(PAYMENT_ID, response.id());
    assertEquals(BUSINESS_ID, response.businessId());
    assertEquals(CUSTOMER_ID, response.customerId());
    assertMoney("10000.00", response.amount());
    assertEquals("UPI", response.paymentMode());
    assertEquals("INR", response.currencyCode());

    verify(paymentRepository).saveAndFlush(any(PaymentEntity.class));

    verify(auditLogService)
        .record(
            eq(10L),
            eq(BUSINESS_ID),
            eq(ACTOR_ID),
            eq("PAYMENT_RECORDED"),
            eq("PAYMENT"),
            eq(String.valueOf(PAYMENT_ID)),
            anyMap());
  }

  @Test
  void recordPayment_shouldRejectNullRequest() {
    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, null));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void recordPayment_shouldRejectUnsupportedPaymentMode() {
    RecordPaymentRequest request =
        new RecordPaymentRequest(
            PAYMENT_DATE, new BigDecimal("100.00"), "CRYPTO", null, "payment-test-001", null);

    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, request));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void recordPayment_shouldRejectAmountWithMoreThanTwoDecimalPlaces() {
    RecordPaymentRequest request =
        new RecordPaymentRequest(
            PAYMENT_DATE, new BigDecimal("100.123"), "UPI", null, "payment-test-001", null);

    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, request));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void recordPayment_shouldRejectInactiveCustomer() {
    BusinessEntity business = mock(BusinessEntity.class);
    CustomerEntity customer = mock(CustomerEntity.class);

    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(customer));

    when(customer.isActive()).thenReturn(false);

    assertThrows(
        IllegalStateException.class,
        () -> paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, validRequest()));

    verify(paymentRepository, never()).saveAndFlush(any());
  }

  @Test
  void recordPayment_shouldRejectWhenBusinessIsNotFound() {
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, validRequest()));

    verify(paymentRepository, never()).saveAndFlush(any());
  }

  @Test
  void recordPayment_shouldRejectWhenCustomerDoesNotBelongToBusiness() {
    BusinessEntity business = mock(BusinessEntity.class);

    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, validRequest()));

    verify(paymentRepository, never()).saveAndFlush(any());
  }

  @Test
  void recordPayment_shouldRejectWhenWriteAccessIsDenied() {
    doThrow(new AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessWriteAccess(BUSINESS_ID);

    assertThrows(
        AccessDeniedException.class,
        () -> paymentService.recordPayment(BUSINESS_ID, CUSTOMER_ID, validRequest()));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void getPayments_shouldReturnPaginatedPaymentResponses() {
    stubPaymentResponseFields();

    PageRequest pageable = PageRequest.of(0, 10);
    Page<PaymentEntity> paymentPage = new PageImpl<>(List.of(payment), pageable, 1);

    when(paymentRepository.findByBusinessIdAndCustomerId(BUSINESS_ID, CUSTOMER_ID, pageable))
        .thenReturn(paymentPage);

    Page<PaymentResponse> response = paymentService.getPayments(BUSINESS_ID, CUSTOMER_ID, pageable);

    assertEquals(1, response.getTotalElements());
    assertEquals(1, response.getContent().size());
    assertEquals(PAYMENT_ID, response.getContent().get(0).id());
    assertMoney("10000.00", response.getContent().get(0).amount());

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verify(paymentRepository).findByBusinessIdAndCustomerId(BUSINESS_ID, CUSTOMER_ID, pageable);
  }

  @Test
  void getPayments_shouldReturnEmptyPageWhenNoPaymentsExist() {
    PageRequest pageable = PageRequest.of(0, 10);

    when(paymentRepository.findByBusinessIdAndCustomerId(BUSINESS_ID, CUSTOMER_ID, pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    Page<PaymentResponse> response = paymentService.getPayments(BUSINESS_ID, CUSTOMER_ID, pageable);

    assertTrue(response.isEmpty());
    assertEquals(0, response.getTotalElements());
  }

  @Test
  void getPayment_shouldReturnPaymentWhenFound() {
    stubPaymentResponseFields();

    when(paymentRepository.findByIdAndBusinessIdAndCustomerId(PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(payment));

    PaymentResponse response = paymentService.getPayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID);

    assertEquals(PAYMENT_ID, response.id());
    assertEquals(CUSTOMER_ID, response.customerId());
    assertMoney("10000.00", response.amount());

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
  }

  @Test
  void getPayment_shouldThrowWhenPaymentDoesNotExist() {
    when(paymentRepository.findByIdAndBusinessIdAndCustomerId(PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> paymentService.getPayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID));
  }

  @Test
  void getPayment_shouldRejectWhenReadAccessIsDenied() {
    doThrow(new AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessReadAccess(BUSINESS_ID);

    assertThrows(
        AccessDeniedException.class,
        () -> paymentService.getPayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void getPaymentSummary_shouldReturnEntireReceiptAsAvailableWhenNoTransactionsExist() {
    when(payment.getAmount()).thenReturn(new BigDecimal("10000.00"));
    when(payment.getCurrencyCode()).thenReturn("INR");

    when(paymentRepository.findByIdAndBusinessIdAndCustomerId(PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(payment));

    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    PaymentSummaryResponse response =
        paymentService.getPaymentSummary(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID);

    assertMoney("10000.00", response.totalReceived());
    assertMoney("0.00", response.totalAllocated());
    assertMoney("10000.00", response.availableAmount());
    assertMoney("0.00", response.totalReversed());
    assertEquals("INR", response.currencyCode());
  }

  @Test
  void getPaymentSummary_shouldCalculateNetAllocationAndReversalCompensations() {
    PaymentEntity receipt = mock(PaymentEntity.class);

    when(receipt.getAmount()).thenReturn(new BigDecimal("200.00"));
    when(receipt.getCurrencyCode()).thenReturn("INR");

    when(paymentRepository.findByIdAndBusinessIdAndCustomerId(PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));

    PaymentAllocationEntity allocation =
        allocation(1L, "ALLOCATION", null, new BigDecimal("100.00"));

    PaymentAllocationEntity allocationCompensation =
        allocation(2L, "COMPENSATION", 1L, new BigDecimal("40.00"));

    PaymentAllocationEntity compensationOfCompensation =
        allocation(3L, "COMPENSATION", 2L, new BigDecimal("10.00"));

    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of(allocation, allocationCompensation, compensationOfCompensation));

    PaymentReversalEntity reversal = reversal(4L, "REVERSAL", null, new BigDecimal("20.00"));

    PaymentReversalEntity reversalCompensation =
        reversal(5L, "COMPENSATION", 4L, new BigDecimal("5.00"));

    when(paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of(reversal, reversalCompensation));

    PaymentSummaryResponse response =
        paymentService.getPaymentSummary(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID);

    // Allocation: 100 - 40 + 10 = 70
    assertMoney("70.00", response.totalAllocated());

    // Reversal: 20 - 5 = 15
    assertMoney("15.00", response.totalReversed());

    // Available: 200 - 70 - 15 = 115
    assertMoney("115.00", response.availableAmount());
  }

  @Test
  void getPaymentSummary_shouldRejectAllocationWithMissingParent() {
    PaymentEntity receipt = mock(PaymentEntity.class);

    when(receipt.getAmount()).thenReturn(new BigDecimal("100.00"));

    when(paymentRepository.findByIdAndBusinessIdAndCustomerId(PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));

    PaymentAllocationEntity invalidCompensation =
        allocation(2L, "COMPENSATION", 999L, new BigDecimal("10.00"));

    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of(invalidCompensation));

    assertThrows(
        IllegalStateException.class,
        () -> paymentService.getPaymentSummary(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID));
  }

  @Test
  void getPaymentSummary_shouldRejectNegativeAvailableAmount() {
    PaymentEntity receipt = mock(PaymentEntity.class);

    when(receipt.getAmount()).thenReturn(new BigDecimal("100.00"));

    when(paymentRepository.findByIdAndBusinessIdAndCustomerId(PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));

    PaymentAllocationEntity excessiveAllocation =
        allocation(1L, "ALLOCATION", null, new BigDecimal("120.00"));

    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of(excessiveAllocation));

    assertThrows(
        IllegalStateException.class,
        () -> paymentService.getPaymentSummary(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID));
  }

  @Test
  void getPaymentSummary_shouldRejectWhenPaymentDoesNotExist() {
    when(paymentRepository.findByIdAndBusinessIdAndCustomerId(PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> paymentService.getPaymentSummary(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID));

    verifyNoInteractions(paymentAllocationRepository);
    verifyNoInteractions(paymentReversalRepository);
  }

  private PaymentAllocationEntity allocation(
      Long id, String transactionType, Long relatedTransactionId, BigDecimal amount) {

    PaymentAllocationEntity entity = new PaymentAllocationEntity();
    entity.setId(id);
    entity.setTransactionType(transactionType);
    entity.setRelatedTransactionId(relatedTransactionId);
    entity.setAllocatedAmount(amount);

    return entity;
  }

  private PaymentReversalEntity reversal(
      Long id, String transactionType, Long relatedTransactionId, BigDecimal amount) {

    PaymentReversalEntity entity = new PaymentReversalEntity();
    entity.setId(id);
    entity.setTransactionType(transactionType);
    entity.setRelatedTransactionId(relatedTransactionId);
    entity.setAmount(amount);

    return entity;
  }

  private static final Long INVOICE_ID = 201L;
  private static final Long ALLOCATION_ID = 501L;

  private AllocatePaymentRequest validAllocationRequest() {
    return new AllocatePaymentRequest(INVOICE_ID, new BigDecimal("500.00"), "allocation-test-001");
  }

  private PaymentEntity stubAllocationPayment(BigDecimal paymentAmount) {
    PaymentEntity receipt = mock(PaymentEntity.class);

    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));

    when(receipt.getAmount()).thenReturn(paymentAmount);
    when(receipt.getCurrencyCode()).thenReturn("INR");

    return receipt;
  }

  private void stubAllocationAccess() {
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);
  }

  private InvoiceEntity stubAllocationInvoice(
      String status, BigDecimal totalAmount, String currencyCode) {

    InvoiceEntity invoice = mock(InvoiceEntity.class);

    when(invoiceRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(invoice));

    when(invoice.getId()).thenReturn(INVOICE_ID);
    when(invoice.getStatus()).thenReturn(status);
    when(invoice.getTotalAmount()).thenReturn(totalAmount);
    when(invoice.getCurrencyCode()).thenReturn(currencyCode);

    return invoice;
  }

  private void stubEmptyAllocationLedgers() {
    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentAllocationRepository.findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(invoiceAdjustmentRepository.findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());
  }

  @Test
  void allocatePayment_shouldSaveAllocationAndAudit_whenRequestIsValid() {
    stubAllocationAccess();
    stubAllocationPayment(new BigDecimal("1000.00"));
    stubAllocationInvoice("ISSUED", new BigDecimal("800.00"), "INR");
    stubEmptyAllocationLedgers();

    when(paymentAllocationRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "allocation-test-001"))
        .thenReturn(Optional.empty());

    when(paymentAllocationRepository.saveAndFlush(any(PaymentAllocationEntity.class)))
        .thenAnswer(invocation -> {
          PaymentAllocationEntity saved = invocation.getArgument(0);
          saved.setId(ALLOCATION_ID);
          return saved;
        });

    BusinessEntity business = mock(BusinessEntity.class);

    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));
    when(business.getOrganizationId()).thenReturn(10L);

    PaymentAllocationResponse response =
        paymentService.allocatePayment(
            BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest());

    assertNotNull(response);
    assertEquals(ALLOCATION_ID, response.id());
    assertEquals(BUSINESS_ID, response.businessId());
    assertEquals(CUSTOMER_ID, response.customerId());
    assertEquals(PAYMENT_ID, response.paymentId());
    assertEquals(INVOICE_ID, response.invoiceId());
    assertEquals("ALLOCATION", response.transactionType());
    assertNull(response.relatedTransactionId());
    assertMoney("500.00", response.allocatedAmount());

    verify(paymentAllocationRepository)
        .saveAndFlush(
            argThat(allocation ->
                allocation.getBusinessId().equals(BUSINESS_ID)
                    && allocation.getCustomerId().equals(CUSTOMER_ID)
                    && allocation.getPaymentId().equals(PAYMENT_ID)
                    && allocation.getInvoiceId().equals(INVOICE_ID)
                    && allocation.getTransactionType().equals("ALLOCATION")
                    && allocation.getAllocatedAmount().compareTo(new BigDecimal("500.00")) == 0
                    && allocation.getIdempotencyKey().equals("allocation-test-001")
                    && allocation.getCreatedBy().equals(ACTOR_ID)));

    verify(auditLogService)
        .record(
            eq(10L),
            eq(BUSINESS_ID),
            eq(ACTOR_ID),
            eq("PAYMENT_ALLOCATED"),
            eq("PAYMENT_ALLOCATION"),
            eq(String.valueOf(ALLOCATION_ID)),
            anyMap());
  }

  @Test
  void allocatePayment_shouldRejectNullRequest() {
    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.allocatePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, null));

    verifyNoInteractions(paymentRepository);
    verifyNoInteractions(invoiceRepository);
  }

  @Test
  void allocatePayment_shouldRejectZeroAmount() {
    AllocatePaymentRequest request =
        new AllocatePaymentRequest(INVOICE_ID, BigDecimal.ZERO, "allocation-test-001");

    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.allocatePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, request));

    verifyNoInteractions(paymentRepository);
    verifyNoInteractions(invoiceRepository);
  }

  @Test
  void allocatePayment_shouldRejectAmountWithMoreThanTwoDecimalPlaces() {
    AllocatePaymentRequest request =
        new AllocatePaymentRequest(INVOICE_ID, new BigDecimal("100.123"), "allocation-test-001");

    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.allocatePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, request));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void allocatePayment_shouldRejectBlankIdempotencyKey() {
    AllocatePaymentRequest request =
        new AllocatePaymentRequest(INVOICE_ID, new BigDecimal("100.00"), " ");

    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.allocatePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, request));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void allocatePayment_shouldRejectWhenPaymentDoesNotExist() {
    stubAllocationAccess();

    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () ->
            paymentService.allocatePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest()));

    verifyNoInteractions(invoiceRepository);
    verify(paymentAllocationRepository, never()).saveAndFlush(any());
  }

  @Test
  void allocatePayment_shouldRejectWhenInvoiceDoesNotExist() {
    stubAllocationAccess();

    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(mock(PaymentEntity.class)));

    when(invoiceRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () ->
            paymentService.allocatePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest()));

    verify(paymentAllocationRepository, never()).saveAndFlush(any());
  }

  @Test
  void allocatePayment_shouldRejectCurrencyMismatch() {
    stubAllocationAccess();

    PaymentEntity receipt = mock(PaymentEntity.class);
    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));
    when(receipt.getCurrencyCode()).thenReturn("INR");

    InvoiceEntity invoice = mock(InvoiceEntity.class);
    when(invoiceRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(invoice));
    when(invoice.getCurrencyCode()).thenReturn("USD");

    assertThrows(
        IllegalStateException.class,
        () ->
            paymentService.allocatePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest()));

    verify(paymentAllocationRepository, never()).saveAndFlush(any());
  }

  @Test
  void allocatePayment_shouldRejectDraftInvoice() {
    stubAllocationAccess();

    PaymentEntity receipt = mock(PaymentEntity.class);
    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));
    when(receipt.getCurrencyCode()).thenReturn("INR");

    InvoiceEntity invoice = mock(InvoiceEntity.class);
    when(invoiceRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(invoice));
    when(invoice.getId()).thenReturn(INVOICE_ID);
    when(invoice.getCurrencyCode()).thenReturn("INR");
    when(invoice.getStatus()).thenReturn("DRAFT");

    when(paymentAllocationRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "allocation-test-001"))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() ->
            paymentService.allocatePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("draft or cancelled");
  }

  @Test
  void allocatePayment_shouldRejectCancelledInvoice() {
    stubAllocationAccess();

    PaymentEntity receipt = mock(PaymentEntity.class);
    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));
    when(receipt.getCurrencyCode()).thenReturn("INR");

    InvoiceEntity invoice = mock(InvoiceEntity.class);
    when(invoiceRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(invoice));
    when(invoice.getId()).thenReturn(INVOICE_ID);
    when(invoice.getCurrencyCode()).thenReturn("INR");
    when(invoice.getStatus()).thenReturn("CANCELLED");

    when(paymentAllocationRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "allocation-test-001"))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() ->
            paymentService.allocatePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("draft or cancelled");
  }

  @Test
  void allocatePayment_shouldRejectWhenAmountExceedsAvailablePaymentBalance() {
    stubAllocationAccess();

    PaymentEntity receipt = mock(PaymentEntity.class);
    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));
    when(receipt.getAmount()).thenReturn(new BigDecimal("100.00"));
    when(receipt.getCurrencyCode()).thenReturn("INR");

    InvoiceEntity invoice = mock(InvoiceEntity.class);
    when(invoiceRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(invoice));
    when(invoice.getId()).thenReturn(INVOICE_ID);
    when(invoice.getCurrencyCode()).thenReturn("INR");
    when(invoice.getStatus()).thenReturn("ISSUED");

    when(paymentAllocationRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "allocation-test-001"))
        .thenReturn(Optional.empty());

    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    assertThatThrownBy(() ->
            paymentService.allocatePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("exceeds available payment balance");
  }

  @Test
  void allocatePayment_shouldRejectWhenAmountExceedsInvoiceOutstandingBalance() {
    stubAllocationAccess();
    stubAllocationPayment(new BigDecimal("1000.00"));
    stubAllocationInvoice("ISSUED", new BigDecimal("400.00"), "INR");

    when(paymentAllocationRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "allocation-test-001"))
        .thenReturn(Optional.empty());

    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentAllocationRepository.findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(invoiceAdjustmentRepository.findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    assertThrows(
        IllegalStateException.class,
        () ->
            paymentService.allocatePayment(
                BUSINESS_ID,
                CUSTOMER_ID,
                PAYMENT_ID,
                new AllocatePaymentRequest(
                    INVOICE_ID, new BigDecimal("500.00"), "allocation-test-001")));

    verify(paymentAllocationRepository, never()).saveAndFlush(any());
  }

  @Test
  void allocatePayment_shouldRejectIdempotencyKeyReusedWithDifferentRequest() {
    stubAllocationAccess();

    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(mock(PaymentEntity.class)));

    InvoiceEntity invoice = mock(InvoiceEntity.class);
    when(invoiceRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            INVOICE_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(invoice));
    when(invoice.getId()).thenReturn(INVOICE_ID);

    PaymentAllocationEntity existing = mock(PaymentAllocationEntity.class);
    when(existing.getRequestHash()).thenReturn("different-request-hash");

    when(paymentAllocationRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "allocation-test-001"))
        .thenReturn(Optional.of(existing));

    assertThrows(
        IllegalStateException.class,
        () ->
            paymentService.allocatePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validAllocationRequest()));

    verify(paymentAllocationRepository, never()).saveAndFlush(any());
  }

  private static final Long REVERSAL_ID = 601L;

  private ReversePaymentRequest validReversalRequest() {
    return new ReversePaymentRequest(
        LocalDate.of(2026, 12, 28),
        new BigDecimal("300.00"),
        "UPI",
        "REFUND-UPI-101",
        "Customer payment refunded",
        "reversal-test-001");
  }

  private void stubReversalAccess() {
    when(businessAccessService.getCurrentUserId()).thenReturn(ACTOR_ID);
  }

  private void stubEmptyReversalLedgers() {
    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());
  }

  @Test
  void reversePayment_shouldSaveReversalAndAudit_whenRequestIsValid() {
    stubReversalAccess();
    stubLockedReversalPayment(new BigDecimal("1000.00"));
    stubEmptyReversalLedgers();

    when(paymentReversalRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "reversal-test-001"))
        .thenReturn(Optional.empty());

    when(paymentReversalRepository.saveAndFlush(any(PaymentReversalEntity.class)))
        .thenAnswer(invocation -> {
          PaymentReversalEntity saved = invocation.getArgument(0);
          saved.setId(REVERSAL_ID);
          return saved;
        });

    BusinessEntity business = mock(BusinessEntity.class);

    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));
    when(business.getOrganizationId()).thenReturn(10L);

    PaymentReversalResponse response =
        paymentService.reversePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validReversalRequest());

    assertNotNull(response);
    assertEquals(REVERSAL_ID, response.id());
    assertEquals(BUSINESS_ID, response.businessId());
    assertEquals(CUSTOMER_ID, response.customerId());
    assertEquals(PAYMENT_ID, response.paymentId());
    assertEquals("REVERSAL", response.transactionType());
    assertNull(response.relatedTransactionId());
    assertEquals(LocalDate.of(2026, 12, 28), response.transactionDate());
    assertMoney("300.00", response.amount());
    assertEquals("UPI", response.transactionMode());
    assertEquals("REFUND-UPI-101", response.referenceNumber());
    assertEquals("Customer payment refunded", response.reason());

    verify(paymentReversalRepository)
        .saveAndFlush(
            argThat(reversal ->
                reversal.getBusinessId().equals(BUSINESS_ID)
                    && reversal.getCustomerId().equals(CUSTOMER_ID)
                    && reversal.getPaymentId().equals(PAYMENT_ID)
                    && reversal.getTransactionType().equals("REVERSAL")
                    && reversal.getRelatedTransactionId() == null
                    && reversal.getAmount().compareTo(new BigDecimal("300.00")) == 0
                    && reversal.getIdempotencyKey().equals("reversal-test-001")
                    && reversal.getCreatedBy().equals(ACTOR_ID)));

    verify(auditLogService)
        .record(
            eq(10L),
            eq(BUSINESS_ID),
            eq(ACTOR_ID),
            eq("PAYMENT_REVERSED"),
            eq("PAYMENT_REVERSAL"),
            eq(String.valueOf(REVERSAL_ID)),
            anyMap());
  }

  @Test
  void reversePayment_shouldRejectNullRequest() {
    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.reversePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, null));

    verifyNoInteractions(paymentRepository);
    verifyNoInteractions(paymentReversalRepository);
  }

  @Test
  void reversePayment_shouldRejectAmountWithMoreThanTwoDecimalPlaces() {
    ReversePaymentRequest request =
        new ReversePaymentRequest(
            LocalDate.of(2026, 12, 28),
            new BigDecimal("100.123"),
            "UPI",
            null,
            "Refund",
            "reversal-test-001");

    assertThrows(
        IllegalArgumentException.class,
        () -> paymentService.reversePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, request));

    verifyNoInteractions(paymentRepository);
  }

  @Test
  void reversePayment_shouldRejectWhenPaymentDoesNotExist() {
    stubReversalAccess();

    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () ->
            paymentService.reversePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validReversalRequest()));

    verify(paymentReversalRepository, never()).saveAndFlush(any());
  }

  @Test
  void reversePayment_shouldRejectWhenReversalExceedsAvailableBalance() {
    stubReversalAccess();
    stubLockedReversalPayment(new BigDecimal("1000.00"));
    stubEmptyReversalLedgers();

    when(paymentReversalRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "reversal-test-001"))
        .thenReturn(Optional.empty());

    ReversePaymentRequest request =
        new ReversePaymentRequest(
            LocalDate.of(2026, 12, 28),
            new BigDecimal("1100.00"),
            "UPI",
            null,
            "Refund",
            "reversal-test-001");

    assertThatThrownBy(
            () -> paymentService.reversePayment(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, request))
        .isInstanceOf(IllegalStateException.class);

    verify(paymentReversalRepository, never()).saveAndFlush(any());
  }

  @Test
  void reversePayment_shouldRejectWhenAmountExceedsUnallocatedPaymentBalance() {
    stubReversalAccess();
    stubLockedReversalPayment(new BigDecimal("1000.00"));

    PaymentAllocationEntity allocation =
        allocation(1L, "ALLOCATION", null, new BigDecimal("800.00"));

    when(paymentAllocationRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of(allocation));

    when(paymentReversalRepository.findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(List.of());

    when(paymentReversalRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "reversal-test-001"))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() ->
            paymentService.reversePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validReversalRequest()))
        .isInstanceOf(IllegalStateException.class);

    verify(paymentReversalRepository, never()).saveAndFlush(any());
  }

  @Test
  void reversePayment_shouldRejectIdempotencyKeyReusedWithDifferentRequest() {
    stubReversalAccess();
    stubLockedReversalPayment();

    PaymentReversalEntity existing = mock(PaymentReversalEntity.class);
    when(existing.getRequestHash()).thenReturn("different-request-hash");

    when(paymentReversalRepository.findByBusinessIdAndIdempotencyKey(
            BUSINESS_ID, "reversal-test-001"))
        .thenReturn(Optional.of(existing));

    assertThatThrownBy(() ->
            paymentService.reversePayment(
                BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID, validReversalRequest()))
        .isInstanceOf(IllegalStateException.class);

    verify(paymentReversalRepository, never()).saveAndFlush(any());
  }

  private PaymentEntity stubLockedReversalPayment() {
    PaymentEntity receipt = mock(PaymentEntity.class);

    when(paymentRepository.findByIdAndBusinessIdAndCustomerIdForUpdate(
            PAYMENT_ID, BUSINESS_ID, CUSTOMER_ID))
        .thenReturn(Optional.of(receipt));

    return receipt;
  }

  private PaymentEntity stubLockedReversalPayment(BigDecimal amount) {
    PaymentEntity receipt = stubLockedReversalPayment();
    when(receipt.getAmount()).thenReturn(amount);
    return receipt;
  }
}
