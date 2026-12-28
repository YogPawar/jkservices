package com.jkservice.payment.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jkservice.authentication.service.JwtService;
import com.jkservice.payment.dto.request.AllocatePaymentRequest;
import com.jkservice.payment.dto.request.RecordPaymentRequest;
import com.jkservice.payment.dto.request.ReversePaymentRequest;
import com.jkservice.payment.dto.response.PaymentAllocationResponse;
import com.jkservice.payment.dto.response.PaymentResponse;
import com.jkservice.payment.dto.response.PaymentReversalResponse;
import com.jkservice.payment.dto.response.PaymentSummaryResponse;
import com.jkservice.payment.service.PaymentService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {

  private static final Long BUSINESS_ID = 1L;
  private static final Long CUSTOMER_ID = 25L;
  private static final Long INVOICE_ID = 201L;
  private static final Long ALLOCATION_ID = 501L;
  private static final Long PAYMENT_ID = 101L;
  private static final Long REVERSAL_ID = 601L;
  private static final String BASE_URL =
      "/api/v1/businesses/{businessId}/customers/{customerId}/payments";
  private static final String REVERSAL_URL = BASE_URL + "/{paymentId}/reversals";

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private PaymentService paymentService;

  // Required by JwtAuthenticationFilter loaded through application security.
  @MockitoBean private JwtService jwtService;

  private PaymentResponse paymentResponse;

  @BeforeEach
  void setUp() {
    paymentResponse =
        new PaymentResponse(
            PAYMENT_ID,
            BUSINESS_ID,
            CUSTOMER_ID,
            LocalDate.of(2026, 12, 28),
            new BigDecimal("1500.00"),
            "UPI",
            "UPI-REF-101",
            "INR",
            "December payment",
            LocalDateTime.of(2026, 12, 28, 10, 30));
  }

  private RecordPaymentRequest validRequest() {
    return new RecordPaymentRequest(
        LocalDate.of(2026, 12, 28),
        new BigDecimal("1500.00"),
        "UPI",
        "UPI-REF-101",
        "PAYMENT-KEY-101",
        "December payment");
  }

  private PaymentSummaryResponse paymentSummaryResponse() {
    return new PaymentSummaryResponse(
        new BigDecimal("1500.00"),
        new BigDecimal("1000.00"),
        new BigDecimal("500.00"),
        BigDecimal.ZERO,
        "INR");
  }

  // ---------------------------------------------------------
  // Record payment
  // ---------------------------------------------------------

  @Test
  void recordPayment_shouldReturn201_whenRequestIsValid() throws Exception {

    when(paymentService.recordPayment(
            eq(BUSINESS_ID), eq(CUSTOMER_ID), any(RecordPaymentRequest.class)))
        .thenReturn(paymentResponse);

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(PAYMENT_ID))
        .andExpect(jsonPath("$.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID))
        .andExpect(jsonPath("$.paymentDate").value("2026-12-28"))
        .andExpect(jsonPath("$.amount").value(1500.00))
        .andExpect(jsonPath("$.paymentMode").value("UPI"))
        .andExpect(jsonPath("$.referenceNumber").value("UPI-REF-101"))
        .andExpect(jsonPath("$.currencyCode").value("INR"))
        .andExpect(jsonPath("$.notes").value("December payment"));

    verify(paymentService)
        .recordPayment(eq(BUSINESS_ID), eq(CUSTOMER_ID), any(RecordPaymentRequest.class));
  }

  @Test
  void recordPayment_shouldReturn400_whenBusinessIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, 0, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenCustomerIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, 0)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenAmountIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "paymentDate": "2026-12-28",
                      "amount": 0,
                      "paymentMode": "UPI",
                      "referenceNumber": "UPI-REF-101",
                      "idempotencyKey": "PAYMENT-KEY-101",
                      "notes": "December payment"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenAmountIsNegative() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "paymentDate": "2026-12-28",
                      "amount": -100,
                      "paymentMode": "UPI",
                      "referenceNumber": "UPI-REF-101",
                      "idempotencyKey": "PAYMENT-KEY-101",
                      "notes": "December payment"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenPaymentDateIsMissing() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "amount": 1500,
                      "paymentMode": "UPI",
                      "referenceNumber": "UPI-REF-101",
                      "idempotencyKey": "PAYMENT-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenPaymentModeIsMissing() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "paymentDate": "2026-12-28",
                      "amount": 1500,
                      "referenceNumber": "UPI-REF-101",
                      "idempotencyKey": "PAYMENT-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenIdempotencyKeyIsMissing() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "paymentDate": "2026-12-28",
                      "amount": 1500,
                      "paymentMode": "UPI",
                      "referenceNumber": "UPI-REF-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenRequestBodyIsEmpty() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void recordPayment_shouldReturn400_whenRequestBodyIsMalformed() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL, BUSINESS_ID, CUSTOMER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  // ---------------------------------------------------------
  // Get payments
  // ---------------------------------------------------------

  @Test
  void getPayments_shouldReturn200_whenPaymentsExist() throws Exception {

    Page<PaymentResponse> paymentPage =
        new PageImpl<>(
            List.of(paymentResponse),
            PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "paymentDate")),
            1);

    when(paymentService.getPayments(eq(BUSINESS_ID), eq(CUSTOMER_ID), any(Pageable.class)))
        .thenReturn(paymentPage);

    mockMvc
        .perform(get(BASE_URL, BUSINESS_ID, CUSTOMER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].id").value(PAYMENT_ID))
        .andExpect(jsonPath("$.content[0].amount").value(1500.00))
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.totalPages").value(1))
        .andExpect(jsonPath("$.number").value(0))
        .andExpect(jsonPath("$.size").value(20));

    verify(paymentService).getPayments(eq(BUSINESS_ID), eq(CUSTOMER_ID), any(Pageable.class));
  }

  @Test
  void getPayments_shouldReturn200_whenNoPaymentsExist() throws Exception {

    Page<PaymentResponse> emptyPage =
        new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 20), 0);

    when(paymentService.getPayments(eq(BUSINESS_ID), eq(CUSTOMER_ID), any(Pageable.class)))
        .thenReturn(emptyPage);

    mockMvc
        .perform(get(BASE_URL, BUSINESS_ID, CUSTOMER_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(0));

    verify(paymentService).getPayments(eq(BUSINESS_ID), eq(CUSTOMER_ID), any(Pageable.class));
  }

  @Test
  void getPayments_shouldApplyCustomPagination() throws Exception {

    Page<PaymentResponse> paymentPage =
        new PageImpl<>(List.of(paymentResponse), PageRequest.of(1, 5), 6);

    when(paymentService.getPayments(eq(BUSINESS_ID), eq(CUSTOMER_ID), any(Pageable.class)))
        .thenReturn(paymentPage);

    mockMvc
        .perform(get(BASE_URL, BUSINESS_ID, CUSTOMER_ID).param("page", "1").param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.number").value(1))
        .andExpect(jsonPath("$.size").value(5))
        .andExpect(jsonPath("$.totalElements").value(6));

    verify(paymentService).getPayments(eq(BUSINESS_ID), eq(CUSTOMER_ID), any(Pageable.class));
  }

  @Test
  void getPayments_shouldReturn400_whenBusinessIdIsZero() throws Exception {

    mockMvc.perform(get(BASE_URL, 0, CUSTOMER_ID)).andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void getPayments_shouldReturn400_whenCustomerIdIsZero() throws Exception {

    mockMvc.perform(get(BASE_URL, BUSINESS_ID, 0)).andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void getPayments_shouldReturn400_whenPageIsNegative() throws Exception {

    mockMvc
        .perform(get(BASE_URL, BUSINESS_ID, CUSTOMER_ID).param("page", "-1"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  // ---------------------------------------------------------
  // Get payment summary
  // ---------------------------------------------------------

  @Test
  void getPaymentSummary_shouldReturn200_whenPaymentExists() throws Exception {

    when(paymentService.getPaymentSummary(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID))
        .thenReturn(paymentSummaryResponse());

    mockMvc
        .perform(get(BASE_URL + "/{paymentId}/summary", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalReceived").value(1500.00))
        .andExpect(jsonPath("$.totalAllocated").value(1000.00))
        .andExpect(jsonPath("$.availableAmount").value(500.00))
        .andExpect(jsonPath("$.totalReversed").value(0))
        .andExpect(jsonPath("$.currencyCode").value("INR"));

    verify(paymentService).getPaymentSummary(BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID);
  }

  @Test
  void getPaymentSummary_shouldReturn400_whenBusinessIdIsZero() throws Exception {

    mockMvc
        .perform(get(BASE_URL + "/{paymentId}/summary", 0, CUSTOMER_ID, PAYMENT_ID))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void getPaymentSummary_shouldReturn400_whenCustomerIdIsZero() throws Exception {

    mockMvc
        .perform(get(BASE_URL + "/{paymentId}/summary", BUSINESS_ID, 0, PAYMENT_ID))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void getPaymentSummary_shouldReturn400_whenPaymentIdIsZero() throws Exception {

    mockMvc
        .perform(get(BASE_URL + "/{paymentId}/summary", BUSINESS_ID, CUSTOMER_ID, 0))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  // ---------------------------------------------------------
  // Allocate payment
  // ---------------------------------------------------------

  @Test
  void allocatePayment_shouldReturn201_whenRequestIsValid() throws Exception {

    when(paymentService.allocatePayment(
            eq(BUSINESS_ID), eq(CUSTOMER_ID), eq(PAYMENT_ID), any(AllocatePaymentRequest.class)))
        .thenReturn(allocationResponse());

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validAllocationRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(ALLOCATION_ID))
        .andExpect(jsonPath("$.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID))
        .andExpect(jsonPath("$.paymentId").value(PAYMENT_ID))
        .andExpect(jsonPath("$.invoiceId").value(INVOICE_ID))
        .andExpect(jsonPath("$.transactionType").value("ALLOCATION"))
        .andExpect(jsonPath("$.allocatedAmount").value(500.00));

    verify(paymentService)
        .allocatePayment(
            eq(BUSINESS_ID), eq(CUSTOMER_ID), eq(PAYMENT_ID), any(AllocatePaymentRequest.class));
  }

  @Test
  void allocatePayment_shouldReturn400_whenBusinessIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", 0, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validAllocationRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenCustomerIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, 0, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validAllocationRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenPaymentIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, 0)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validAllocationRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  private AllocatePaymentRequest validAllocationRequest() {
    return new AllocatePaymentRequest(INVOICE_ID, new BigDecimal("500.00"), "ALLOCATION-KEY-101");
  }

  private PaymentAllocationResponse allocationResponse() {
    return new PaymentAllocationResponse(
        ALLOCATION_ID,
        BUSINESS_ID,
        CUSTOMER_ID,
        PAYMENT_ID,
        INVOICE_ID,
        "ALLOCATION",
        null,
        new BigDecimal("500.00"),
        LocalDateTime.of(2026, 12, 28, 11, 30));
  }

  @Test
  void allocatePayment_shouldReturn400_whenInvoiceIdIsMissing() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "amount": 500.00,
                      "idempotencyKey": "ALLOCATION-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenInvoiceIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "invoiceId": 0,
                      "amount": 500.00,
                      "idempotencyKey": "ALLOCATION-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenAmountIsZero() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "invoiceId": 201,
                      "amount": 0,
                      "idempotencyKey": "ALLOCATION-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenAmountIsNegative() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "invoiceId": 201,
                      "amount": -100,
                      "idempotencyKey": "ALLOCATION-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenAmountHasMoreThanTwoDecimalPlaces() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "invoiceId": 201,
                      "amount": 500.123,
                      "idempotencyKey": "ALLOCATION-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenIdempotencyKeyIsMissing() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "invoiceId": 201,
                      "amount": 500.00
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenIdempotencyKeyIsBlank() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "invoiceId": 201,
                      "amount": 500.00,
                      "idempotencyKey": " "
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenRequestBodyIsEmpty() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void allocatePayment_shouldReturn400_whenRequestBodyIsMalformed() throws Exception {

    mockMvc
        .perform(
            post(BASE_URL + "/{paymentId}/allocations", BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  // ---------------------------------------------------------
  // Reverse payment
  // ---------------------------------------------------------

  @Test
  void reversePayment_shouldReturn201_whenRequestIsValid() throws Exception {

    when(paymentService.reversePayment(
            eq(BUSINESS_ID), eq(CUSTOMER_ID), eq(PAYMENT_ID), any(ReversePaymentRequest.class)))
        .thenReturn(reversalResponse());

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validReversalRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(REVERSAL_ID))
        .andExpect(jsonPath("$.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID))
        .andExpect(jsonPath("$.paymentId").value(PAYMENT_ID))
        .andExpect(jsonPath("$.transactionType").value("REVERSAL"))
        .andExpect(jsonPath("$.relatedTransactionId").doesNotExist())
        .andExpect(jsonPath("$.transactionDate").value("2026-12-28"))
        .andExpect(jsonPath("$.amount").value(500.00))
        .andExpect(jsonPath("$.transactionMode").value("UPI"))
        .andExpect(jsonPath("$.referenceNumber").value("REFUND-UPI-101"))
        .andExpect(jsonPath("$.reason").value("Customer payment refunded"));

    verify(paymentService)
        .reversePayment(
            eq(BUSINESS_ID), eq(CUSTOMER_ID), eq(PAYMENT_ID), any(ReversePaymentRequest.class));
  }

  @Test
  void reversePayment_shouldReturn400_whenBusinessIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, 0, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validReversalRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenCustomerIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, 0, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validReversalRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenPaymentIdIsZero() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, 0)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validReversalRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenTransactionDateIsMissing() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "amount": 500.00,
                      "transactionMode": "UPI",
                      "reason": "Refund",
                      "idempotencyKey": "REVERSAL-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenTransactionDateIsInFuture() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-29",
                      "amount": 500.00,
                      "transactionMode": "UPI",
                      "reason": "Refund",
                      "idempotencyKey": "REVERSAL-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenAmountIsZero() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-28",
                      "amount": 0,
                      "reason": "Refund",
                      "idempotencyKey": "REVERSAL-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenAmountIsNegative() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-28",
                      "amount": -100,
                      "reason": "Refund",
                      "idempotencyKey": "REVERSAL-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenAmountHasMoreThanTwoDecimalPlaces() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-28",
                      "amount": 500.123,
                      "reason": "Refund",
                      "idempotencyKey": "REVERSAL-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenReasonIsMissing() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-28",
                      "amount": 500.00,
                      "idempotencyKey": "REVERSAL-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenReasonIsBlank() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-28",
                      "amount": 500.00,
                      "reason": " ",
                      "idempotencyKey": "REVERSAL-KEY-101"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenIdempotencyKeyIsMissing() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-28",
                      "amount": 500.00,
                      "reason": "Refund"
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenIdempotencyKeyIsBlank() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "transactionDate": "2026-12-28",
                      "amount": 500.00,
                      "reason": "Refund",
                      "idempotencyKey": " "
                    }
                    """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenRequestBodyIsEmpty() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void reversePayment_shouldReturn400_whenRequestBodyIsMalformed() throws Exception {

    mockMvc
        .perform(
            post(REVERSAL_URL, BUSINESS_ID, CUSTOMER_ID, PAYMENT_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  private ReversePaymentRequest validReversalRequest() {
    return new ReversePaymentRequest(
        LocalDate.of(2026, 12, 28),
        new BigDecimal("500.00"),
        "UPI",
        "REFUND-UPI-101",
        "Customer payment refunded",
        "REVERSAL-KEY-101");
  }

  private PaymentReversalResponse reversalResponse() {
    return new PaymentReversalResponse(
        REVERSAL_ID,
        BUSINESS_ID,
        CUSTOMER_ID,
        PAYMENT_ID,
        "REVERSAL",
        null,
        LocalDate.of(2026, 12, 28),
        new BigDecimal("500.00"),
        "UPI",
        "REFUND-UPI-101",
        "Customer payment refunded",
        LocalDateTime.of(2026, 12, 28, 12, 30));
  }
}
