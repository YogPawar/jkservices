package com.jkservice.invoice.controller;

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
import com.jkservice.invoice.dto.request.CreateInvoiceRequest;
import com.jkservice.invoice.dto.response.InvoiceResponse;
import com.jkservice.invoice.enums.InvoiceDisplayStatus;
import com.jkservice.invoice.service.InvoiceService;
import jakarta.persistence.EntityNotFoundException;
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
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InvoiceController.class)
@AutoConfigureMockMvc(addFilters = false)
class InvoiceControllerTest {

  private static final Long BUSINESS_ID = 1L;
  private static final Long INVOICE_ID = 100L;
  private static final Long CUSTOMER_ID = 10L;

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private InvoiceService invoiceService;

  // Required by JwtAuthenticationFilter loaded through application security.
  @MockitoBean private JwtService jwtService;

  private InvoiceResponse invoiceResponse;

  @BeforeEach
  void setUp() {
    invoiceResponse =
        new InvoiceResponse(
            INVOICE_ID,
            BUSINESS_ID,
            CUSTOMER_ID,
            "INV/2026-27/000001",
            LocalDate.of(2026, 12, 20),
            LocalDate.of(2027, 1, 19),
            null,
            null,
            "INR",
            new BigDecimal("2500.00"),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            null,
            BigDecimal.ZERO,
            new BigDecimal("2500.00"),
            BigDecimal.ZERO,
            new BigDecimal("2500.00"),
            InvoiceDisplayStatus.ISSUED,
            null,
            null,
            "Test Business",
            null,
            null,
            null,
            "Test Farmer",
            null,
            null,
            LocalDateTime.now(),
            LocalDateTime.now(),
            List.of());
  }

  private CreateInvoiceRequest validRequest() {
    return new CreateInvoiceRequest(
        10L,
        LocalDate.of(2026, 12, 20),
        LocalDate.of(2027, 1, 19),
        null,
        null,
        List.of(101L, 102L),
        List.of(),
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null,
        null);
  }

  @Test
  void createInvoice_shouldReturn201_whenRequestIsValid() throws Exception {
    when(invoiceService.createInvoice(eq(BUSINESS_ID), any(CreateInvoiceRequest.class)))
        .thenReturn(invoiceResponse);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(INVOICE_ID))
        .andExpect(jsonPath("$.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID))
        .andExpect(jsonPath("$.invoiceNumber").value("INV/2026-27/000001"))
        .andExpect(jsonPath("$.subtotal").value(2500.00))
        .andExpect(jsonPath("$.totalAmount").value(2500.00))
        .andExpect(jsonPath("$.paidAmount").value(0))
        .andExpect(jsonPath("$.outstandingAmount").value(2500.00));

    verify(invoiceService).createInvoice(eq(BUSINESS_ID), any(CreateInvoiceRequest.class));
  }

  @Test
  void createInvoice_shouldReturn400_whenBusinessIdIsZero() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", 0)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void createInvoice_shouldReturn400_whenFarmerIdIsMissing() throws Exception {
    CreateInvoiceRequest request =
        new CreateInvoiceRequest(
            null,
            LocalDate.of(2026, 12, 20),
            LocalDate.of(2027, 1, 19),
            null,
            null,
            List.of(101L),
            List.of(),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            null,
            BigDecimal.ZERO,
            null,
            null);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void createInvoice_shouldReturn400_whenInvoiceDateIsMissing() throws Exception {
    CreateInvoiceRequest request =
        new CreateInvoiceRequest(
            10L,
            null,
            LocalDate.of(2027, 1, 19),
            null,
            null,
            List.of(101L),
            List.of(),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            null,
            BigDecimal.ZERO,
            null,
            null);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void createInvoice_shouldReturn400_whenWorkEntryItemIdsAreMissing() throws Exception {
    CreateInvoiceRequest request =
        new CreateInvoiceRequest(
            10L,
            LocalDate.of(2026, 12, 20),
            LocalDate.of(2027, 1, 19),
            null,
            null,
            null,
            List.of(),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            null,
            BigDecimal.ZERO,
            null,
            null);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void createInvoice_shouldReturn400_whenRequestBodyIsEmpty() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void createInvoice_shouldReturn400_whenRequestBodyIsMalformed() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void createInvoice_shouldReturn400_whenServiceRejectsRequest() throws Exception {
    when(invoiceService.createInvoice(eq(BUSINESS_ID), any(CreateInvoiceRequest.class)))
        .thenThrow(new IllegalArgumentException("Discount cannot exceed subtotal"));

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest())))
        .andExpect(status().isBadRequest());

    verify(invoiceService).createInvoice(eq(BUSINESS_ID), any(CreateInvoiceRequest.class));
  }

  @Test
  void getInvoiceDetails_shouldReturn200_whenInvoiceExists() throws Exception {
    when(invoiceService.getInvoiceDetails(BUSINESS_ID, INVOICE_ID)).thenReturn(invoiceResponse);

    mockMvc
        .perform(
            get("/api/v1/businesses/{businessId}/invoices/{invoiceId}", BUSINESS_ID, INVOICE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(INVOICE_ID))
        .andExpect(jsonPath("$.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.customerId").value(CUSTOMER_ID))
        .andExpect(jsonPath("$.invoiceNumber").value("INV/2026-27/000001"))
        .andExpect(jsonPath("$.totalAmount").value(2500.00))
        .andExpect(jsonPath("$.paidAmount").value(0))
        .andExpect(jsonPath("$.outstandingAmount").value(2500.00));

    verify(invoiceService).getInvoiceDetails(BUSINESS_ID, INVOICE_ID);
  }

  @Test
  void getInvoiceDetails_shouldReturn400_whenBusinessIdIsZero() throws Exception {
    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/invoices/{invoiceId}", 0, INVOICE_ID))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void getInvoiceDetails_shouldReturn400_whenInvoiceIdIsZero() throws Exception {
    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/invoices/{invoiceId}", BUSINESS_ID, 0))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void getInvoices_shouldReturn200_whenInvoicesExist() throws Exception {
    Page<InvoiceResponse> invoicePage =
        new PageImpl<>(List.of(invoiceResponse), PageRequest.of(0, 10), 1);

    when(invoiceService.getInvoices(eq(BUSINESS_ID), isNull(), isNull(), any(Pageable.class)))
        .thenReturn(invoicePage);

    mockMvc
        .perform(
            get("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .param("page", "0")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isArray())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].id").value(INVOICE_ID))
        .andExpect(jsonPath("$.content[0].invoiceNumber").value("INV/2026-27/000001"))
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.totalPages").value(1))
        .andExpect(jsonPath("$.number").value(0))
        .andExpect(jsonPath("$.size").value(10));

    verify(invoiceService).getInvoices(eq(BUSINESS_ID), isNull(), isNull(), any(Pageable.class));
  }

  @Test
  void getInvoices_shouldApplyCustomerAndStatusFilters() throws Exception {
    Page<InvoiceResponse> invoicePage =
        new PageImpl<>(List.of(invoiceResponse), PageRequest.of(0, 20), 1);

    when(invoiceService.getInvoices(
            eq(BUSINESS_ID), eq(CUSTOMER_ID), eq("ISSUED"), any(Pageable.class)))
        .thenReturn(invoicePage);

    mockMvc
        .perform(
            get("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID)
                .param("customerId", CUSTOMER_ID.toString())
                .param("status", "ISSUED")
                .param("page", "0")
                .param("size", "20"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].customerId").value(CUSTOMER_ID));

    verify(invoiceService)
        .getInvoices(eq(BUSINESS_ID), eq(CUSTOMER_ID), eq("ISSUED"), any(Pageable.class));
  }

  @Test
  void getInvoices_shouldReturn200_whenNoInvoicesExist() throws Exception {
    Page<InvoiceResponse> emptyPage =
        new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 10), 0);

    when(invoiceService.getInvoices(eq(BUSINESS_ID), isNull(), isNull(), any(Pageable.class)))
        .thenReturn(emptyPage);

    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(0));

    verify(invoiceService).getInvoices(eq(BUSINESS_ID), isNull(), isNull(), any(Pageable.class));
  }

  @Test
  void getInvoices_shouldReturn400_whenBusinessIdIsZero() throws Exception {
    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/invoices", 0))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void getInvoices_shouldReturn400_whenCustomerIdIsZero() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID).param("customerId", "0"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void getInvoices_shouldReturn400_whenPageIsNegative() throws Exception {
    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID).param("page", "-1"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void getInvoices_shouldReturn400_whenSizeIsZero() throws Exception {
    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID).param("size", "0"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void getInvoices_shouldReturn400_whenSizeExceedsMaximum() throws Exception {
    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/invoices", BUSINESS_ID).param("size", "101"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void issueInvoice_shouldReturn200_whenDraftInvoiceIsIssued() throws Exception {
    when(invoiceService.issueInvoice(BUSINESS_ID, INVOICE_ID)).thenReturn(invoiceResponse);

    mockMvc
        .perform(
            post(
                "/api/v1/businesses/{businessId}/invoices/{invoiceId}/issue",
                BUSINESS_ID,
                INVOICE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(INVOICE_ID))
        .andExpect(jsonPath("$.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.invoiceNumber").value("INV/2026-27/000001"));

    verify(invoiceService).issueInvoice(BUSINESS_ID, INVOICE_ID);
  }

  @Test
  void issueInvoice_shouldReturn400_whenBusinessIdIsZero() throws Exception {
    mockMvc
        .perform(post("/api/v1/businesses/{businessId}/invoices/{invoiceId}/issue", 0, INVOICE_ID))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void issueInvoice_shouldReturn400_whenInvoiceIdIsZero() throws Exception {
    mockMvc
        .perform(post("/api/v1/businesses/{businessId}/invoices/{invoiceId}/issue", BUSINESS_ID, 0))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(invoiceService);
  }

  @Test
  void issueInvoice_shouldReturn400_whenInvoiceCannotBeIssued() throws Exception {
    when(invoiceService.issueInvoice(BUSINESS_ID, INVOICE_ID))
        .thenThrow(new IllegalStateException("Only draft invoices can be issued"));

    mockMvc
        .perform(
            post(
                "/api/v1/businesses/{businessId}/invoices/{invoiceId}/issue",
                BUSINESS_ID,
                INVOICE_ID))
        .andExpect(status().isBadRequest());

    verify(invoiceService).issueInvoice(BUSINESS_ID, INVOICE_ID);
  }

  @Test
  void issueInvoice_shouldReturn404_whenInvoiceDoesNotExist() throws Exception {
    when(invoiceService.issueInvoice(BUSINESS_ID, INVOICE_ID))
        .thenThrow(new EntityNotFoundException("Invoice not found"));

    mockMvc
        .perform(
            post(
                "/api/v1/businesses/{businessId}/invoices/{invoiceId}/issue",
                BUSINESS_ID,
                INVOICE_ID))
        .andExpect(status().isNotFound());

    verify(invoiceService).issueInvoice(BUSINESS_ID, INVOICE_ID);
  }

  @Test
  void issueInvoice_shouldReturn403_whenAccessIsDenied() throws Exception {
    when(invoiceService.issueInvoice(BUSINESS_ID, INVOICE_ID))
        .thenThrow(new AccessDeniedException("Access denied"));

    mockMvc
        .perform(
            post(
                "/api/v1/businesses/{businessId}/invoices/{invoiceId}/issue",
                BUSINESS_ID,
                INVOICE_ID))
        .andExpect(status().isForbidden());

    verify(invoiceService).issueInvoice(BUSINESS_ID, INVOICE_ID);
  }
}
