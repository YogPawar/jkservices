package com.jkservice.work.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.jkservice.work.dto.response.WorkEntryResponse;
import com.jkservice.work.dto.response.WorkEntrySummaryResponse;
import com.jkservice.work.entity.WorkEntryEntity;
import com.jkservice.work.entity.WorkEntryItemEntity;
import com.jkservice.work.repository.WorkEntryItemAggregateProjection;
import com.jkservice.work.repository.WorkEntryItemRepository;
import com.jkservice.work.repository.WorkEntryRepository;
import com.jkservice.work.service.impl.WorkEntryServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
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
class WorkEntryServiceImplTest {

  private static final Long BUSINESS_ID = 10L;
  private static final Long ORGANIZATION_ID = 1L;
  private static final Long USER_ID = 100L;
  private static final Long FARMER_ID = 20L;
  private static final Long CUSTOMER_ID = 30L;
  private static final Long WORK_ENTRY_ID = 60L;

  @Mock private BusinessAccessService businessAccessService;
  @Mock private BusinessRepository businessRepository;
  @Mock private FarmerRepository farmerRepository;
  @Mock private CustomerRepository customerRepository;
  @Mock private WorkEntryRepository workEntryRepository;
  @Mock private WorkEntryItemRepository workEntryItemRepository;
  @Mock private AuditLogService auditLogService;

  @InjectMocks private WorkEntryServiceImpl workEntryService;

  private BusinessEntity business;
  private FarmerEntity farmer;
  private CustomerEntity customer;

  @BeforeEach
  void setUp() {
    business = new BusinessEntity();
    business.setId(BUSINESS_ID);
    business.setOrganizationId(ORGANIZATION_ID);
    business.setActive(true);

    farmer = new FarmerEntity();
    farmer.setId(FARMER_ID);
    farmer.setBusinessId(BUSINESS_ID);
    farmer.setCustomerId(CUSTOMER_ID);

    customer = new CustomerEntity();
    customer.setId(CUSTOMER_ID);
    customer.setBusinessId(BUSINESS_ID);
    customer.setName("Ramesh Patil");
  }

  @Test
  void createWorkEntry_shouldCreateEntryWithItemsAndRecordAudit() {
    WorkEntryRequest request = validRequest();

    mockCommonCreateDependencies();

    when(workEntryRepository.saveAndFlush(any(WorkEntryEntity.class)))
        .thenAnswer(invocation -> {
          WorkEntryEntity entry = invocation.getArgument(0);
          entry.setId(WORK_ENTRY_ID);
          return entry;
        });

    WorkEntryResponse response = workEntryService.createWorkEntry(BUSINESS_ID, request);

    assertThat(response).isNotNull();
    assertThat(response.id()).isEqualTo(WORK_ENTRY_ID);
    assertThat(response.businessId()).isEqualTo(BUSINESS_ID);
    assertThat(response.farmerId()).isEqualTo(FARMER_ID);
    assertThat(response.farmerName()).isEqualTo("Ramesh Patil");
    assertThat(response.items()).hasSize(2);

    assertThat(response.items().get(0).workType()).isEqualTo("Nangarin");
    assertThat(response.items().get(0).workSubtype()).isEqualTo("Tractor Work");
    assertThat(response.items().get(1).workType()).isEqualTo("Trip");
    assertThat(response.items().get(1).workSubtype()).isEqualTo("Tractor");

    assertThat(response.totalAmount()).isEqualByComparingTo("4500.00");

    verify(workEntryRepository).saveAndFlush(any(WorkEntryEntity.class));
    verify(workEntryItemRepository).saveAll(any());
    verify(workEntryItemRepository).flush();

    verify(auditLogService)
        .record(
            eq(ORGANIZATION_ID),
            eq(BUSINESS_ID),
            eq(USER_ID),
            eq("WORK_ENTRY_CREATED"),
            eq("WORK_ENTRY"),
            eq(WORK_ENTRY_ID.toString()),
            anyMap());
  }

  @Test
  void createWorkEntry_shouldRejectWhenBusinessWriteAccessIsDenied() {
    WorkEntryRequest request = validRequest();

    doThrow(new AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessWriteAccess(BUSINESS_ID);

    assertThatThrownBy(() -> workEntryService.createWorkEntry(BUSINESS_ID, request))
        .isInstanceOf(AccessDeniedException.class);

    verify(businessRepository, never()).findByIdAndActiveTrue(any());
    verify(workEntryRepository, never()).saveAndFlush(any());
  }

  @Test
  void createWorkEntry_shouldThrowWhenBusinessDoesNotExist() {
    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> workEntryService.createWorkEntry(BUSINESS_ID, validRequest()))
        .isInstanceOf(EntityNotFoundException.class)
        .hasMessage("Active business not found");

    verify(workEntryRepository, never()).saveAndFlush(any());
  }

  @Test
  void createWorkEntry_shouldThrowWhenFarmerDoesNotExist() {
    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);
    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));
    when(farmerRepository.findByIdAndBusinessId(FARMER_ID, BUSINESS_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> workEntryService.createWorkEntry(BUSINESS_ID, validRequest()))
        .isInstanceOf(EntityNotFoundException.class)
        .hasMessage("Farmer not found in this business");

    verify(workEntryRepository, never()).saveAndFlush(any());
  }

  @Test
  void createWorkEntry_shouldAcceptWorkItemWithoutSubtype() {
    WorkEntryRequest request =
        new WorkEntryRequest(
            FARMER_ID,
            LocalDate.of(2026, 12, 19),
            "Wagholi",
            "Work completed",
            List.of(
                new WorkEntryItemRequest(
                    "Nangarin", null, new BigDecimal("12.500"), new BigDecimal("2500.00"))));

    mockCommonCreateDependencies();

    when(workEntryRepository.saveAndFlush(any(WorkEntryEntity.class)))
        .thenAnswer(invocation -> {
          WorkEntryEntity entry = invocation.getArgument(0);
          entry.setId(WORK_ENTRY_ID);
          return entry;
        });

    WorkEntryResponse response = workEntryService.createWorkEntry(BUSINESS_ID, request);

    assertThat(response.items()).hasSize(1);
    assertThat(response.items().get(0).workType()).isEqualTo("Nangarin");
    assertThat(response.items().get(0).workSubtype()).isNull();
    assertThat(response.totalAmount()).isEqualByComparingTo("2500.00");

    verify(workEntryItemRepository).saveAll(any());
    verify(auditLogService)
        .record(
            eq(ORGANIZATION_ID),
            eq(BUSINESS_ID),
            eq(USER_ID),
            eq("WORK_ENTRY_CREATED"),
            eq("WORK_ENTRY"),
            eq(WORK_ENTRY_ID.toString()),
            anyMap());
  }

  @Test
  void getFarmerWorkHistory_shouldReturnPaginatedSummariesWithAggregates() {
    WorkEntryEntity entry = new WorkEntryEntity();
    entry.setId(WORK_ENTRY_ID);
    entry.setBusinessId(BUSINESS_ID);
    entry.setFarmerId(FARMER_ID);
    entry.setWorkDate(LocalDate.of(2026, 12, 19));
    entry.setLocation("Wagholi");

    PageRequest pageable = PageRequest.of(0, 10);
    Page<WorkEntryEntity> entryPage = new PageImpl<>(List.of(entry), pageable, 1);

    WorkEntryItemAggregateProjection aggregate =
        org.mockito.Mockito.mock(WorkEntryItemAggregateProjection.class);

    when(aggregate.getWorkEntryId()).thenReturn(WORK_ENTRY_ID);
    when(aggregate.getItemCount()).thenReturn(2L);
    when(aggregate.getTotalAmount()).thenReturn(new BigDecimal("4500.00"));

    when(farmerRepository.findByIdAndBusinessId(FARMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(farmer));

    when(workEntryRepository.findAllByBusinessIdAndFarmerIdOrderByWorkDateDescIdDesc(
            BUSINESS_ID, FARMER_ID, pageable))
        .thenReturn(entryPage);

    when(workEntryItemRepository.findAggregatesByBusinessIdAndWorkEntryIdIn(
            eq(BUSINESS_ID), anyCollection()))
        .thenReturn(List.of(aggregate));

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(customer));

    Page<WorkEntrySummaryResponse> result =
        workEntryService.getFarmerWorkHistory(BUSINESS_ID, FARMER_ID, pageable);

    assertThat(result.getContent()).hasSize(1);

    WorkEntrySummaryResponse summary = result.getContent().get(0);

    assertThat(summary.id()).isEqualTo(WORK_ENTRY_ID);
    assertThat(summary.farmerId()).isEqualTo(FARMER_ID);
    assertThat(summary.farmerName()).isEqualTo("Ramesh Patil");
    assertThat(summary.itemCount()).isEqualTo(2);
    assertThat(summary.totalAmount()).isEqualByComparingTo("4500.00");
  }

  @Test
  void getFarmerWorkHistory_shouldReturnEmptyPageWhenFarmerHasNoEntries() {
    PageRequest pageable = PageRequest.of(0, 10);

    when(farmerRepository.findByIdAndBusinessId(FARMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(farmer));

    when(workEntryRepository.findAllByBusinessIdAndFarmerIdOrderByWorkDateDescIdDesc(
            BUSINESS_ID, FARMER_ID, pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    Page<WorkEntrySummaryResponse> result =
        workEntryService.getFarmerWorkHistory(BUSINESS_ID, FARMER_ID, pageable);

    assertThat(result).isEmpty();

    verify(workEntryItemRepository, never())
        .findAggregatesByBusinessIdAndWorkEntryIdIn(any(), anyCollection());

    verify(customerRepository, never()).findByIdAndBusinessId(any(), any());
  }

  @Test
  void getWorkEntry_shouldReturnEntryWithItemsAndTotalAmount() {
    WorkEntryEntity entry = new WorkEntryEntity();
    entry.setId(WORK_ENTRY_ID);
    entry.setBusinessId(BUSINESS_ID);
    entry.setFarmerId(FARMER_ID);
    entry.setWorkDate(LocalDate.of(2026, 12, 19));
    entry.setLocation("Wagholi");

    WorkEntryItemEntity item = new WorkEntryItemEntity();
    item.setId(70L);
    item.setWorkEntryId(WORK_ENTRY_ID);
    item.setBusinessId(BUSINESS_ID);
    item.setLineNumber(1);
    item.setWorkType("Nangarin");
    item.setWorkSubtype("Tractor Work");
    item.setTotalWork(new BigDecimal("12.500"));
    item.setAmount(new BigDecimal("2500.00"));

    when(farmerRepository.findByIdAndBusinessId(FARMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(farmer));

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(customer));

    when(workEntryRepository.findByIdAndBusinessIdAndFarmerId(
            WORK_ENTRY_ID, BUSINESS_ID, FARMER_ID))
        .thenReturn(Optional.of(entry));

    when(workEntryItemRepository.findAllByWorkEntryIdAndBusinessIdOrderByLineNumberAsc(
            WORK_ENTRY_ID, BUSINESS_ID))
        .thenReturn(List.of(item));

    WorkEntryResponse response =
        workEntryService.getWorkEntry(BUSINESS_ID, FARMER_ID, WORK_ENTRY_ID);

    assertThat(response.id()).isEqualTo(WORK_ENTRY_ID);
    assertThat(response.farmerName()).isEqualTo("Ramesh Patil");
    assertThat(response.items()).hasSize(1);

    assertThat(response.items().get(0).workType()).isEqualTo("Nangarin");
    assertThat(response.items().get(0).workSubtype()).isEqualTo("Tractor Work");
    assertThat(response.items().get(0).totalWork()).isEqualByComparingTo("12.500");
    assertThat(response.items().get(0).amount()).isEqualByComparingTo("2500.00");

    assertThat(response.totalAmount()).isEqualByComparingTo("2500.00");
  }

  @Test
  void getWorkEntry_shouldThrowWhenEntryDoesNotBelongToFarmer() {
    when(farmerRepository.findByIdAndBusinessId(FARMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(farmer));

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(customer));

    when(workEntryRepository.findByIdAndBusinessIdAndFarmerId(
            WORK_ENTRY_ID, BUSINESS_ID, FARMER_ID))
        .thenReturn(Optional.empty());

    assertThatThrownBy(() -> workEntryService.getWorkEntry(BUSINESS_ID, FARMER_ID, WORK_ENTRY_ID))
        .isInstanceOf(EntityNotFoundException.class)
        .hasMessage("Work entry not found");

    verify(workEntryItemRepository, never())
        .findAllByWorkEntryIdAndBusinessIdOrderByLineNumberAsc(any(), any());
  }

  private void mockCommonCreateDependencies() {
    when(businessAccessService.getCurrentUserId()).thenReturn(USER_ID);

    when(businessRepository.findByIdAndActiveTrue(BUSINESS_ID)).thenReturn(Optional.of(business));

    when(farmerRepository.findByIdAndBusinessId(FARMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(farmer));

    when(customerRepository.findByIdAndBusinessId(CUSTOMER_ID, BUSINESS_ID))
        .thenReturn(Optional.of(customer));
  }

  private WorkEntryRequest validRequest() {
    return new WorkEntryRequest(
        FARMER_ID,
        LocalDate.of(2026, 12, 19),
        "Wagholi",
        "Work completed",
        List.of(
            new WorkEntryItemRequest(
                "Nangarin", "Tractor Work", new BigDecimal("12.500"), new BigDecimal("2500.00")),
            new WorkEntryItemRequest(
                "Trip", "Tractor", new BigDecimal("10.000"), new BigDecimal("2000.00"))));
  }

  @Test
  void getBusinessWorkEntries_shouldReturnEntriesForMultipleFarmers() {
    Long secondFarmerId = 21L;
    Long secondCustomerId = 31L;
    Long secondEntryId = 61L;

    FarmerEntity secondFarmer = new FarmerEntity();
    secondFarmer.setId(secondFarmerId);
    secondFarmer.setBusinessId(BUSINESS_ID);
    secondFarmer.setCustomerId(secondCustomerId);

    CustomerEntity secondCustomer = new CustomerEntity();
    secondCustomer.setId(secondCustomerId);
    secondCustomer.setBusinessId(BUSINESS_ID);
    secondCustomer.setName("Suresh Jadhav");

    WorkEntryEntity firstEntry = new WorkEntryEntity();
    firstEntry.setId(WORK_ENTRY_ID);
    firstEntry.setBusinessId(BUSINESS_ID);
    firstEntry.setFarmerId(FARMER_ID);
    firstEntry.setWorkDate(LocalDate.of(2026, 12, 19));
    firstEntry.setLocation("Wagholi");

    WorkEntryEntity secondEntry = new WorkEntryEntity();
    secondEntry.setId(secondEntryId);
    secondEntry.setBusinessId(BUSINESS_ID);
    secondEntry.setFarmerId(secondFarmerId);
    secondEntry.setWorkDate(LocalDate.of(2026, 12, 18));
    secondEntry.setLocation("Lohegaon");

    PageRequest pageable = PageRequest.of(0, 10);
    Page<WorkEntryEntity> entryPage = new PageImpl<>(List.of(firstEntry, secondEntry), pageable, 2);

    WorkEntryItemAggregateProjection firstAggregate =
        org.mockito.Mockito.mock(WorkEntryItemAggregateProjection.class);

    when(firstAggregate.getWorkEntryId()).thenReturn(WORK_ENTRY_ID);
    when(firstAggregate.getItemCount()).thenReturn(2L);
    when(firstAggregate.getTotalAmount()).thenReturn(new BigDecimal("4500.00"));

    WorkEntryItemAggregateProjection secondAggregate =
        org.mockito.Mockito.mock(WorkEntryItemAggregateProjection.class);

    when(secondAggregate.getWorkEntryId()).thenReturn(secondEntryId);
    when(secondAggregate.getItemCount()).thenReturn(1L);
    when(secondAggregate.getTotalAmount()).thenReturn(new BigDecimal("2500.00"));

    when(workEntryRepository.findAllByBusinessIdOrderByWorkDateDescIdDesc(BUSINESS_ID, pageable))
        .thenReturn(entryPage);

    when(farmerRepository.findAllByBusinessIdAndIdIn(eq(BUSINESS_ID), anyCollection()))
        .thenReturn(List.of(farmer, secondFarmer));

    when(customerRepository.findAllByBusinessIdAndIdIn(eq(BUSINESS_ID), anyCollection()))
        .thenReturn(List.of(customer, secondCustomer));

    when(workEntryItemRepository.findAggregatesByBusinessIdAndWorkEntryIdIn(
            eq(BUSINESS_ID), anyCollection()))
        .thenReturn(List.of(firstAggregate, secondAggregate));

    Page<WorkEntrySummaryResponse> result =
        workEntryService.getBusinessWorkEntries(BUSINESS_ID, pageable);

    assertThat(result.getTotalElements()).isEqualTo(2);
    assertThat(result.getContent()).hasSize(2);

    WorkEntrySummaryResponse first = result.getContent().get(0);
    assertThat(first.id()).isEqualTo(WORK_ENTRY_ID);
    assertThat(first.farmerId()).isEqualTo(FARMER_ID);
    assertThat(first.farmerName()).isEqualTo("Ramesh Patil");
    assertThat(first.itemCount()).isEqualTo(2);
    assertThat(first.totalAmount()).isEqualByComparingTo("4500.00");

    WorkEntrySummaryResponse second = result.getContent().get(1);
    assertThat(second.id()).isEqualTo(secondEntryId);
    assertThat(second.farmerId()).isEqualTo(secondFarmerId);
    assertThat(second.farmerName()).isEqualTo("Suresh Jadhav");
    assertThat(second.itemCount()).isEqualTo(1);
    assertThat(second.totalAmount()).isEqualByComparingTo("2500.00");

    verify(farmerRepository).findAllByBusinessIdAndIdIn(eq(BUSINESS_ID), anyCollection());

    verify(customerRepository).findAllByBusinessIdAndIdIn(eq(BUSINESS_ID), anyCollection());

    verify(workEntryItemRepository)
        .findAggregatesByBusinessIdAndWorkEntryIdIn(eq(BUSINESS_ID), anyCollection());
  }

  @Test
  void getBusinessWorkEntries_shouldReturnEmptyPageWhenNoEntriesExist() {
    PageRequest pageable = PageRequest.of(0, 10);

    when(workEntryRepository.findAllByBusinessIdOrderByWorkDateDescIdDesc(BUSINESS_ID, pageable))
        .thenReturn(new PageImpl<>(List.of(), pageable, 0));

    Page<WorkEntrySummaryResponse> result =
        workEntryService.getBusinessWorkEntries(BUSINESS_ID, pageable);

    assertThat(result).isEmpty();

    verify(farmerRepository, never()).findAllByBusinessIdAndIdIn(any(), anyCollection());

    verify(customerRepository, never()).findAllByBusinessIdAndIdIn(any(), anyCollection());

    verify(workEntryItemRepository, never())
        .findAggregatesByBusinessIdAndWorkEntryIdIn(any(), anyCollection());
  }

  @Test
  void getBusinessWorkEntries_shouldRejectWhenReadAccessIsDenied() {
    PageRequest pageable = PageRequest.of(0, 10);

    doThrow(new AccessDeniedException("Access denied"))
        .when(businessAccessService)
        .requireBusinessReadAccess(BUSINESS_ID);

    assertThatThrownBy(() -> workEntryService.getBusinessWorkEntries(BUSINESS_ID, pageable))
        .isInstanceOf(AccessDeniedException.class);

    verify(workEntryRepository, never()).findAllByBusinessIdOrderByWorkDateDescIdDesc(any(), any());
  }

  @Test
  void getBusinessWorkEntries_shouldThrowWhenFarmerRecordIsMissing() {
    WorkEntryEntity entry = new WorkEntryEntity();
    entry.setId(WORK_ENTRY_ID);
    entry.setBusinessId(BUSINESS_ID);
    entry.setFarmerId(FARMER_ID);
    entry.setWorkDate(LocalDate.of(2026, 12, 19));

    PageRequest pageable = PageRequest.of(0, 10);

    when(workEntryRepository.findAllByBusinessIdOrderByWorkDateDescIdDesc(BUSINESS_ID, pageable))
        .thenReturn(new PageImpl<>(List.of(entry), pageable, 1));

    when(farmerRepository.findAllByBusinessIdAndIdIn(eq(BUSINESS_ID), anyCollection()))
        .thenReturn(List.of());

    assertThatThrownBy(() -> workEntryService.getBusinessWorkEntries(BUSINESS_ID, pageable))
        .isInstanceOf(EntityNotFoundException.class)
        .hasMessage("Farmer not found for work entry: " + WORK_ENTRY_ID);
  }

  @Test
  void getBusinessWorkEntries_shouldThrowWhenCustomerRecordIsMissing() {
    WorkEntryEntity entry = new WorkEntryEntity();
    entry.setId(WORK_ENTRY_ID);
    entry.setBusinessId(BUSINESS_ID);
    entry.setFarmerId(FARMER_ID);
    entry.setWorkDate(LocalDate.of(2026, 12, 19));

    PageRequest pageable = PageRequest.of(0, 10);

    when(workEntryRepository.findAllByBusinessIdOrderByWorkDateDescIdDesc(
            BUSINESS_ID, pageable))
            .thenReturn(new PageImpl<>(List.of(entry), pageable, 1));

    when(farmerRepository.findAllByBusinessIdAndIdIn(
            eq(BUSINESS_ID), anyCollection()))
            .thenReturn(List.of(farmer));

    when(customerRepository.findAllByBusinessIdAndIdIn(
            eq(BUSINESS_ID), anyCollection()))
            .thenReturn(List.of());

    assertThatThrownBy(
            () -> workEntryService.getBusinessWorkEntries(BUSINESS_ID, pageable))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessage("Customer record not found for farmer: " + FARMER_ID);
  }
}
