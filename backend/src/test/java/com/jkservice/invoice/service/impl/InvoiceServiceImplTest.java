package com.jkservice.invoice.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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
import com.jkservice.invoice.dto.response.InvoiceResponse;
import com.jkservice.invoice.entity.InvoiceEntity;
import com.jkservice.invoice.entity.InvoiceItemEntity;
import com.jkservice.invoice.repository.InvoiceItemRepository;
import com.jkservice.invoice.repository.InvoiceRepository;
import com.jkservice.invoice.service.InvoiceNumberGenerator;
import com.jkservice.work.entity.WorkEntryEntity;
import com.jkservice.work.entity.WorkEntryItemEntity;
import com.jkservice.work.repository.WorkEntryItemRepository;
import com.jkservice.work.repository.WorkEntryRepository;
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
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceImplTest {

  @Mock private BusinessAccessService businessAccessService;

  @Mock private BusinessRepository businessRepository;

  @Mock private FarmerRepository farmerRepository;

  @Mock private CustomerRepository customerRepository;

  @Mock private WorkEntryRepository workEntryRepository;

  @Mock private WorkEntryItemRepository workEntryItemRepository;

  @Mock private InvoiceRepository invoiceRepository;

  @Mock private InvoiceItemRepository invoiceItemRepository;

  @Mock private InvoiceNumberGenerator invoiceNumberGenerator;

  @Mock private AuditLogService auditLogService;

  @InjectMocks private InvoiceServiceImpl invoiceService;

  private static final Long BUSINESS_ID = 10L;
  private static final Long FARMER_ID = 20L;
  private static final Long CUSTOMER_ID = 30L;
  private static final Long USER_ID = 40L;

  private static final LocalDate INVOICE_DATE = LocalDate.of(2026, 12, 20);

  private BusinessEntity business;
  private FarmerEntity farmer;
  private CustomerEntity customer;

  @BeforeEach
  void setUp() {
    // Create test entities only.
    // Mock behaviour is configured inside individual tests.
    business = new BusinessEntity();
    business.setOrganizationId(1L);

    farmer = new FarmerEntity();
    farmer.setId(FARMER_ID);
    farmer.setCustomerId(CUSTOMER_ID);

    customer = new CustomerEntity();
    customer.setId(CUSTOMER_ID);
    customer.setName("Test Customer");
  }

  /**
   * Common stubbing for tests that pass request validation and proceed to business/customer lookup.
   */
  private void stubInvoicePrerequisites() {

    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);

    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));

    when(farmerRepository.findByIdAndBusinessId(FARMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(farmer));

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(customer));
  }

  @Test
  void createInvoice_shouldCreateInvoiceWithWorkItemsAndManualItems() {

    stubInvoicePrerequisites();

    WorkEntryItemEntity workItem1 = createWorkItem(101L, 501L, "Nangarin", "Regular", "10", "1500");

    WorkEntryItemEntity workItem2 = createWorkItem(102L, 502L, "Trip", null, "2", "800");

    WorkEntryEntity entry1 = createWorkEntry(501L, FARMER_ID, LocalDate.of(2026, 12, 10), "Pune");

    WorkEntryEntity entry2 = createWorkEntry(502L, FARMER_ID, LocalDate.of(2026, 12, 12), "Satara");

    when(workEntryItemRepository.findAllByIdsAndBusinessIdForUpdate(
            List.of(101L, 102L), BUSINESS_ID))
        .thenReturn(List.of(workItem1, workItem2));

    when(invoiceItemRepository.existsActiveInvoiceForWorkEntryItem(anyLong(), eq(BUSINESS_ID)))
        .thenReturn(false);

    when(workEntryRepository.findByIdAndBusinessId(501L, BUSINESS_ID))
        .thenReturn(Optional.of(entry1));

    when(workEntryRepository.findByIdAndBusinessId(502L, BUSINESS_ID))
        .thenReturn(Optional.of(entry2));

    when(invoiceNumberGenerator.generate(BUSINESS_ID, INVOICE_DATE))
        .thenReturn("INV/2026-27/000001");

    when(invoiceRepository.save(any(InvoiceEntity.class)))
        .thenAnswer(invocation -> {
          InvoiceEntity invoice = invocation.getArgument(0);
          invoice.setId(100L);
          return invoice;
        });

    when(invoiceItemRepository.saveAll(anyList()))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ManualInvoiceItemRequest manualItem =
        new ManualInvoiceItemRequest(
            "Additional service", new BigDecimal("1"), new BigDecimal("200"), INVOICE_DATE, "Pune");

    CreateInvoiceRequest request =
        createRequest(List.of(101L, 102L), List.of(manualItem), "100", "50", "GST", "100");

    InvoiceResponse response = invoiceService.createInvoice(BUSINESS_ID, request);

    assertNotNull(response);
    assertEquals(100L, response.id());
    assertEquals("INV/2026-27/000001", response.invoiceNumber());
    assertEquals("DRAFT", response.status().name());

    // Subtotal = 1500 + 800 + 200 = 2500
    assertMoney("2500.00", response.subtotal());

    // Total = 2500 - 100 + 50 + 100 = 2550
    assertMoney("2550.00", response.totalAmount());

    assertMoney("0.00", response.paidAmount());
    assertMoney("2550.00", response.outstandingAmount());

    assertEquals(3, response.items().size());

    verify(businessAccessService).requireBusinessWriteAccess(BUSINESS_ID);

    verify(invoiceNumberGenerator).generate(BUSINESS_ID, INVOICE_DATE);

    verify(invoiceRepository).save(any(InvoiceEntity.class));
    verify(invoiceItemRepository).saveAll(anyList());

    verify(auditLogService)
        .record(
            eq(1L),
            eq(BUSINESS_ID),
            eq(USER_ID),
            eq("INVOICE_CREATED"),
            eq("INVOICE"),
            eq("100"),
            anyMap());
  }

  @Test
  void createInvoice_shouldRejectDuplicateWorkItemIds() {

    CreateInvoiceRequest request =
        createRequest(List.of(101L, 101L), List.of(), "0", "0", null, "0");

    assertThrows(
        IllegalArgumentException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verifyNoInteractions(businessAccessService);
    verifyNoInteractions(invoiceRepository);
    verifyNoInteractions(invoiceItemRepository);
  }

  @Test
  void createInvoice_shouldRejectWhenNoItemsAreProvided() {

    CreateInvoiceRequest request = createRequest(List.of(), List.of(), "0", "0", null, "0");

    assertThrows(
        IllegalArgumentException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verifyNoInteractions(businessAccessService);
    verifyNoInteractions(invoiceRepository);
  }

  @Test
  void createInvoice_shouldRejectWhenDueDateIsBeforeInvoiceDate() {

    CreateInvoiceRequest request =
        new CreateInvoiceRequest(
            FARMER_ID,
            INVOICE_DATE,
            INVOICE_DATE.minusDays(1),
            null,
            null,
            List.of(),
            List.of(
                new ManualInvoiceItemRequest(
                    "Service", BigDecimal.ONE, new BigDecimal("100"), INVOICE_DATE, null)),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            null,
            BigDecimal.ZERO,
            null,
            null);

    assertThrows(
        IllegalArgumentException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verifyNoInteractions(businessAccessService);
    verifyNoInteractions(invoiceRepository);
  }

  @Test
  void createInvoice_shouldRejectWhenWorkItemAlreadyInvoiced() {

    stubInvoicePrerequisites();

    WorkEntryItemEntity workItem = createWorkItem(101L, 501L, "Nangarin", null, "10", "1500");

    when(workEntryItemRepository.findAllByIdsAndBusinessIdForUpdate(List.of(101L), BUSINESS_ID))
        .thenReturn(List.of(workItem));

    when(invoiceItemRepository.existsActiveInvoiceForWorkEntryItem(101L, BUSINESS_ID))
        .thenReturn(true);

    CreateInvoiceRequest request = createRequest(List.of(101L), List.of(), "0", "0", null, "0");

    assertThrows(
        IllegalStateException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verify(invoiceRepository, never()).save(any());
    verify(invoiceItemRepository, never()).saveAll(anyList());
  }

  @Test
  void createInvoice_shouldRejectWorkItemFromAnotherFarmer() {

    stubInvoicePrerequisites();

    WorkEntryItemEntity workItem = createWorkItem(101L, 501L, "Nangarin", null, "10", "1500");

    WorkEntryEntity workEntry = createWorkEntry(501L, 999L, LocalDate.of(2026, 12, 10), "Pune");

    when(workEntryItemRepository.findAllByIdsAndBusinessIdForUpdate(List.of(101L), BUSINESS_ID))
        .thenReturn(List.of(workItem));

    when(invoiceItemRepository.existsActiveInvoiceForWorkEntryItem(101L, BUSINESS_ID))
        .thenReturn(false);

    when(workEntryRepository.findByIdAndBusinessId(501L, BUSINESS_ID))
        .thenReturn(Optional.of(workEntry));

    CreateInvoiceRequest request = createRequest(List.of(101L), List.of(), "0", "0", null, "0");

    assertThrows(
        IllegalArgumentException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verify(invoiceRepository, never()).save(any());
  }

  @Test
  void createInvoice_shouldRejectWhenSelectedItemsDoNotBelongToBusiness() {

    stubInvoicePrerequisites();

    when(workEntryItemRepository.findAllByIdsAndBusinessIdForUpdate(List.of(101L), BUSINESS_ID))
        .thenReturn(List.of());

    CreateInvoiceRequest request = createRequest(List.of(101L), List.of(), "0", "0", null, "0");

    assertThrows(
        IllegalArgumentException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verify(invoiceRepository, never()).save(any());
  }

  @Test
  void createInvoice_shouldRejectDiscountGreaterThanSubtotal() {

    stubInvoicePrerequisites();

    WorkEntryItemEntity workItem = createWorkItem(101L, 501L, "Nangarin", null, "10", "1500");

    WorkEntryEntity workEntry =
        createWorkEntry(501L, FARMER_ID, LocalDate.of(2026, 12, 10), "Pune");

    when(workEntryItemRepository.findAllByIdsAndBusinessIdForUpdate(List.of(101L), BUSINESS_ID))
        .thenReturn(List.of(workItem));

    when(invoiceItemRepository.existsActiveInvoiceForWorkEntryItem(101L, BUSINESS_ID))
        .thenReturn(false);

    when(workEntryRepository.findByIdAndBusinessId(501L, BUSINESS_ID))
        .thenReturn(Optional.of(workEntry));

    CreateInvoiceRequest request = createRequest(List.of(101L), List.of(), "2000", "0", null, "0");

    assertThrows(
        IllegalArgumentException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verify(invoiceRepository, never()).save(any());
  }

  @Test
  void createInvoice_shouldRejectNegativeFinalTotal() {

    CreateInvoiceRequest request =
        createRequest(
            List.of(),
            List.of(
                new ManualInvoiceItemRequest(
                    "Service", BigDecimal.ONE, new BigDecimal("100"), INVOICE_DATE, null)),
            "0",
            "-200",
            null,
            "0");

    assertThrows(
        IllegalArgumentException.class, () -> invoiceService.createInvoice(BUSINESS_ID, request));

    verify(invoiceRepository, never()).save(any());
    verify(invoiceItemRepository, never()).saveAll(anyList());
  }

  private CreateInvoiceRequest createRequest(
      List<Long> workItemIds,
      List<ManualInvoiceItemRequest> manualItems,
      String discount,
      String adjustment,
      String taxLabel,
      String tax) {

    return new CreateInvoiceRequest(
        FARMER_ID,
        INVOICE_DATE,
        INVOICE_DATE.plusDays(15),
        null,
        null,
        workItemIds,
        manualItems,
        new BigDecimal(discount),
        new BigDecimal(adjustment),
        taxLabel,
        new BigDecimal(tax),
        "Test invoice",
        "Payment due within 15 days");
  }

  private WorkEntryItemEntity createWorkItem(
      Long id,
      Long workEntryId,
      String workType,
      String workSubtype,
      String quantity,
      String amount) {

    WorkEntryItemEntity item = new WorkEntryItemEntity();
    item.setId(id);
    item.setWorkEntryId(workEntryId);
    item.setWorkType(workType);
    item.setWorkSubtype(workSubtype);
    item.setTotalWork(new BigDecimal(quantity));
    item.setAmount(new BigDecimal(amount));

    return item;
  }

  private WorkEntryEntity createWorkEntry(
      Long id, Long farmerId, LocalDate workDate, String location) {

    WorkEntryEntity entry = new WorkEntryEntity();
    entry.setId(id);
    entry.setFarmerId(farmerId);
    entry.setWorkDate(workDate);
    entry.setLocation(location);

    return entry;
  }

  private void assertMoney(String expected, BigDecimal actual) {
    assertNotNull(actual);
    assertEquals(0, new BigDecimal(expected).compareTo(actual));
  }

  @Test
  void getInvoiceDetails_shouldReturnInvoiceWithItemsAndPaymentTotals() {
    InvoiceEntity invoice = mock(InvoiceEntity.class);
    InvoiceItemEntity item = mock(InvoiceItemEntity.class);

    when(invoiceRepository.findByIdAndBusinessId(100L, BUSINESS_ID))
        .thenReturn(Optional.of(invoice));

    when(invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(100L))
        .thenReturn(List.of(item));

    when(invoice.getId()).thenReturn(100L);
    when(invoice.getBusinessId()).thenReturn(BUSINESS_ID);
    when(invoice.getCustomerId()).thenReturn(CUSTOMER_ID);
    when(invoice.getInvoiceNumber()).thenReturn("INV/2026-27/000001");
    when(invoice.getInvoiceDate()).thenReturn(INVOICE_DATE);
    when(invoice.getDueDate()).thenReturn(INVOICE_DATE.plusDays(15));
    when(invoice.getCurrencyCode()).thenReturn("INR");
    when(invoice.getSubtotalAmount()).thenReturn(new BigDecimal("1500.00"));
    when(invoice.getDiscountAmount()).thenReturn(BigDecimal.ZERO);
    when(invoice.getAdjustmentAmount()).thenReturn(BigDecimal.ZERO);
    when(invoice.getTaxAmount()).thenReturn(BigDecimal.ZERO);
    when(invoice.getTotalAmount()).thenReturn(new BigDecimal("1500.00"));
    when(invoice.getStatus()).thenReturn("ISSUED");
    when(invoice.getBusinessNameSnapshot()).thenReturn("Test Business");
    when(invoice.getCustomerNameSnapshot()).thenReturn("Test Customer");
    when(invoice.getCreatedAt()).thenReturn(LocalDateTime.now());

    when(item.getId()).thenReturn(501L);
    when(item.getWorkEntryItemId()).thenReturn(101L);
    when(item.getLineNumber()).thenReturn(1);
    when(item.getDescription()).thenReturn("Nangarin");
    when(item.getWorkDate()).thenReturn(INVOICE_DATE);
    when(item.getLocation()).thenReturn("Pune");
    when(item.getQuantity()).thenReturn(BigDecimal.TEN);
    when(item.getAmount()).thenReturn(new BigDecimal("1500.00"));

    InvoiceResponse response = invoiceService.getInvoiceDetails(BUSINESS_ID, 100L);

    assertNotNull(response);
    assertEquals(100L, response.id());
    assertEquals(BUSINESS_ID, response.businessId());
    assertEquals(CUSTOMER_ID, response.customerId());
    assertEquals("INV/2026-27/000001", response.invoiceNumber());
    assertEquals("ISSUED", response.status().name());

    assertMoney("1500.00", response.totalAmount());
    assertMoney("0.00", response.paidAmount());
    assertMoney("1500.00", response.outstandingAmount());

    assertEquals(1, response.items().size());

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verify(invoiceRepository).findByIdAndBusinessId(100L, BUSINESS_ID);
    verify(invoiceItemRepository).findAllByInvoiceIdOrderByLineNumberAsc(100L);
  }

  @Test
  void getInvoiceDetails_shouldThrowNotFound_whenInvoiceDoesNotExist() {
    when(invoiceRepository.findByIdAndBusinessId(100L, BUSINESS_ID)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> invoiceService.getInvoiceDetails(BUSINESS_ID, 100L));

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verify(invoiceRepository).findByIdAndBusinessId(100L, BUSINESS_ID);
    verifyNoInteractions(invoiceItemRepository);
  }

  @Test
  void getInvoiceDetails_shouldCheckBusinessReadAccessBeforeLoadingInvoice() {
    doThrow(new org.springframework.security.access.AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessReadAccess(BUSINESS_ID);

    assertThrows(
        org.springframework.security.access.AccessDeniedException.class,
        () -> invoiceService.getInvoiceDetails(BUSINESS_ID, 100L));

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verifyNoInteractions(invoiceRepository, invoiceItemRepository);
  }

  @Test
  void getInvoices_shouldReturnAllInvoices() {
    InvoiceEntity invoice = createListInvoice(100L, "DRAFT");

    Pageable pageable = PageRequest.of(0, 10);

    when(invoiceRepository.findAllByBusinessId(BUSINESS_ID, pageable))
        .thenReturn(new PageImpl<>(List.of(invoice), pageable, 1));

    when(invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(100L)).thenReturn(List.of());

    Page<InvoiceResponse> result = invoiceService.getInvoices(BUSINESS_ID, null, null, pageable);

    assertEquals(1, result.getTotalElements());
    assertEquals(1, result.getContent().size());
    assertEquals(100L, result.getContent().get(0).id());
    assertEquals("DRAFT", result.getContent().get(0).status().name());

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verify(invoiceRepository).findAllByBusinessId(BUSINESS_ID, pageable);
    verify(invoiceItemRepository).findAllByInvoiceIdOrderByLineNumberAsc(100L);
  }

  @Test
  void getInvoices_shouldFilterByCustomer() {
    InvoiceEntity invoice = createListInvoice(100L, "DRAFT");

    Pageable pageable = PageRequest.of(0, 10);

    when(invoiceRepository.findAllByBusinessIdAndCustomerId(BUSINESS_ID, CUSTOMER_ID, pageable))
        .thenReturn(new PageImpl<>(List.of(invoice), pageable, 1));

    when(invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(100L)).thenReturn(List.of());

    Page<InvoiceResponse> result =
        invoiceService.getInvoices(BUSINESS_ID, CUSTOMER_ID, null, pageable);

    assertEquals(1, result.getTotalElements());
    assertEquals(CUSTOMER_ID, result.getContent().get(0).customerId());

    verify(invoiceRepository).findAllByBusinessIdAndCustomerId(BUSINESS_ID, CUSTOMER_ID, pageable);
  }

  @Test
  void getInvoices_shouldFilterByStatus() {
    InvoiceEntity invoice = createListInvoice(100L, "ISSUED");

    Pageable pageable = PageRequest.of(0, 10);

    when(invoiceRepository.findAllByBusinessIdAndStatus(BUSINESS_ID, "ISSUED", pageable))
        .thenReturn(new PageImpl<>(List.of(invoice), pageable, 1));

    when(invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(100L)).thenReturn(List.of());

    Page<InvoiceResponse> result =
        invoiceService.getInvoices(BUSINESS_ID, null, "ISSUED", pageable);

    assertEquals(1, result.getTotalElements());
    assertEquals("ISSUED", result.getContent().get(0).status().name());

    verify(invoiceRepository).findAllByBusinessIdAndStatus(BUSINESS_ID, "ISSUED", pageable);
  }

  @Test
  void getInvoices_shouldFilterByCustomerAndStatus() {
    InvoiceEntity invoice = createListInvoice(100L, "PAID");

    Pageable pageable = PageRequest.of(0, 10);

    when(invoiceRepository.findAllByBusinessIdAndCustomerIdAndStatus(
            BUSINESS_ID, CUSTOMER_ID, "PAID", pageable))
        .thenReturn(new PageImpl<>(List.of(invoice), pageable, 1));

    when(invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(100L)).thenReturn(List.of());

    Page<InvoiceResponse> result =
        invoiceService.getInvoices(BUSINESS_ID, CUSTOMER_ID, "PAID", pageable);

    assertEquals(1, result.getTotalElements());
    assertEquals("PAID", result.getContent().get(0).status().name());

    verify(invoiceRepository)
        .findAllByBusinessIdAndCustomerIdAndStatus(BUSINESS_ID, CUSTOMER_ID, "PAID", pageable);
  }

  @Test
  void getInvoices_shouldReturnEmptyPageWhenNoInvoicesExist() {
    Pageable pageable = PageRequest.of(0, 10);

    when(invoiceRepository.findAllByBusinessId(BUSINESS_ID, pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    Page<InvoiceResponse> result = invoiceService.getInvoices(BUSINESS_ID, null, null, pageable);

    assertNotNull(result);
    assertTrue(result.isEmpty());
    assertEquals(0, result.getTotalElements());

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verify(invoiceRepository).findAllByBusinessId(BUSINESS_ID, pageable);
    verifyNoInteractions(invoiceItemRepository);
  }

  @Test
  void getInvoices_shouldRejectInvalidStatus() {
    Pageable pageable = PageRequest.of(0, 10);

    assertThrows(
        IllegalArgumentException.class,
        () -> invoiceService.getInvoices(BUSINESS_ID, null, "INVALID_STATUS", pageable));

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verifyNoInteractions(invoiceRepository, invoiceItemRepository);
  }

  @Test
  void getInvoices_shouldCheckBusinessReadAccessBeforeQuerying() {
    Pageable pageable = PageRequest.of(0, 10);

    doThrow(new org.springframework.security.access.AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessReadAccess(BUSINESS_ID);

    assertThrows(
        org.springframework.security.access.AccessDeniedException.class,
        () -> invoiceService.getInvoices(BUSINESS_ID, null, null, pageable));

    verify(businessAccessService).requireBusinessReadAccess(BUSINESS_ID);
    verifyNoInteractions(invoiceRepository, invoiceItemRepository);
  }

  private InvoiceEntity createListInvoice(Long invoiceId, String status) {
    InvoiceEntity invoice = new InvoiceEntity();

    invoice.setId(invoiceId);
    invoice.setBusinessId(BUSINESS_ID);
    invoice.setCustomerId(CUSTOMER_ID);
    invoice.setInvoiceNumber("INV/2026-27/000001");
    invoice.setInvoiceDate(INVOICE_DATE);
    invoice.setCurrencyCode("INR");
    invoice.setSubtotalAmount(new BigDecimal("1500.00"));
    invoice.setDiscountAmount(BigDecimal.ZERO);
    invoice.setAdjustmentAmount(BigDecimal.ZERO);
    invoice.setTaxAmount(BigDecimal.ZERO);
    invoice.setTotalAmount(new BigDecimal("1500.00"));
    invoice.setStatus(status);
    invoice.setCustomerNameSnapshot("Test Customer");

    return invoice;
  }

  @Test
  void issueInvoice_shouldIssueDraftInvoiceSuccessfully() {

    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));

    InvoiceEntity invoice = createListInvoice(100L, "DRAFT");
    invoice.setBusinessNameSnapshot("Test Business");

    when(invoiceRepository.findByIdAndBusinessId(100L, BUSINESS_ID))
        .thenReturn(Optional.of(invoice));

    InvoiceItemEntity item = mock(InvoiceItemEntity.class);

    when(item.getId()).thenReturn(501L);
    when(item.getWorkEntryItemId()).thenReturn(101L);
    when(item.getLineNumber()).thenReturn(1);
    when(item.getDescription()).thenReturn("Nangarin");
    when(item.getWorkDate()).thenReturn(INVOICE_DATE);
    when(item.getLocation()).thenReturn("Pune");
    when(item.getQuantity()).thenReturn(BigDecimal.TEN);
    when(item.getAmount()).thenReturn(new BigDecimal("1500.00"));

    when(invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(100L))
        .thenReturn(List.of(item));

    when(invoiceRepository.save(any(InvoiceEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    InvoiceResponse response = invoiceService.issueInvoice(BUSINESS_ID, 100L);

    assertNotNull(response);
    assertEquals(100L, response.id());
    assertEquals("ISSUED", response.status().name());
    assertNotNull(invoice.getIssuedAt());

    verify(businessAccessService).requireBusinessWriteAccess(BUSINESS_ID);
    verify(businessAccessService).getCurrentUserId();

    verify(invoiceRepository).findByIdAndBusinessId(100L, BUSINESS_ID);
    verify(invoiceItemRepository).findAllByInvoiceIdOrderByLineNumberAsc(100L);
    verify(invoiceRepository).save(invoice);

    verify(auditLogService)
        .record(
            eq(1L),
            eq(BUSINESS_ID),
            eq(USER_ID),
            eq("INVOICE_ISSUED"),
            eq("INVOICE"),
            eq("100"),
            anyMap());
  }

  @Test
  void issueInvoice_shouldRejectAlreadyIssuedInvoice() {
    assertIssueInvoiceRejectedForStatus("ISSUED");
  }

  @Test
  void issueInvoice_shouldRejectCancelledInvoice() {
    assertIssueInvoiceRejectedForStatus("CANCELLED");
  }

  @Test
  void issueInvoice_shouldRejectPartiallyPaidInvoice() {
    assertIssueInvoiceRejectedForStatus("PARTIALLY_PAID");
  }

  @Test
  void issueInvoice_shouldRejectPaidInvoice() {
    assertIssueInvoiceRejectedForStatus("PAID");
  }

  @Test
  void issueInvoice_shouldRejectInvoiceWithoutItems() {

    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));

    InvoiceEntity invoice = createListInvoice(100L, "DRAFT");

    when(invoiceRepository.findByIdAndBusinessId(100L, BUSINESS_ID))
        .thenReturn(Optional.of(invoice));

    when(invoiceItemRepository.findAllByInvoiceIdOrderByLineNumberAsc(100L)).thenReturn(List.of());

    assertThrows(IllegalStateException.class, () -> invoiceService.issueInvoice(BUSINESS_ID, 100L));

    assertEquals("DRAFT", invoice.getStatus());

    verify(invoiceRepository, never()).save(any());
    verifyNoInteractions(auditLogService);
  }

  @Test
  void issueInvoice_shouldThrowNotFoundWhenInvoiceDoesNotExist() {

    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));

    when(invoiceRepository.findByIdAndBusinessId(100L, BUSINESS_ID)).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> invoiceService.issueInvoice(BUSINESS_ID, 100L));

    verify(invoiceItemRepository, never()).findAllByInvoiceIdOrderByLineNumberAsc(anyLong());

    verify(invoiceRepository, never()).save(any());
    verifyNoInteractions(auditLogService);
  }

  @Test
  void issueInvoice_shouldCheckWriteAccessBeforeLoadingInvoice() {

    doThrow(new org.springframework.security.access.AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessWriteAccess(BUSINESS_ID);

    assertThrows(
        org.springframework.security.access.AccessDeniedException.class,
        () -> invoiceService.issueInvoice(BUSINESS_ID, 100L));

    verify(businessAccessService).requireBusinessWriteAccess(BUSINESS_ID);
    verifyNoInteractions(businessRepository, invoiceRepository, invoiceItemRepository);
    verifyNoInteractions(auditLogService);
  }


  private void assertIssueInvoiceRejectedForStatus(String status) {

    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID))
            .thenReturn(Optional.of(business));

    InvoiceEntity invoice = createListInvoice(100L, status);

    when(invoiceRepository.findByIdAndBusinessId(100L, BUSINESS_ID))
            .thenReturn(Optional.of(invoice));

    assertThrows(
            IllegalStateException.class,
            () -> invoiceService.issueInvoice(BUSINESS_ID, 100L));

    assertEquals(status, invoice.getStatus());

    verify(invoiceRepository, never()).save(any());
    verifyNoInteractions(invoiceItemRepository);
    verifyNoInteractions(auditLogService);
  }

}
