package com.jkservice.work.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.jkservice.work.dto.request.WorkEntryItemRequest;
import com.jkservice.work.dto.request.WorkEntryRequest;
import com.jkservice.work.dto.response.WorkEntryItemResponse;
import com.jkservice.work.dto.response.WorkEntryResponse;
import com.jkservice.work.dto.response.WorkEntrySummaryResponse;
import com.jkservice.work.service.WorkEntryService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class WorkEntryControllerTest {

  private static final Long BUSINESS_ID = 1L;
  private static final Long FARMER_ID = 15L;
  private static final Long WORK_ENTRY_ID = 100L;

  @Mock private WorkEntryService workEntryService;

  @InjectMocks private WorkEntryController workEntryController;

  private MockMvc mockMvc;
  private ObjectMapper objectMapper;
  private LocalValidatorFactoryBean validator;

  @BeforeEach
  void setUp() {
    objectMapper = new ObjectMapper();
    objectMapper.registerModule(new JavaTimeModule());

    validator = new LocalValidatorFactoryBean();
    validator.afterPropertiesSet();

    mockMvc =
        MockMvcBuilders.standaloneSetup(workEntryController)
            .setValidator(validator)
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();
  }

  @Test
  void createWorkEntry_shouldReturnCreatedResponse() throws Exception {
    WorkEntryRequest request = validRequest();
    WorkEntryResponse response = workEntryResponse();

    when(workEntryService.createWorkEntry(BUSINESS_ID, request)).thenReturn(response);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/work-entries", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work entry created successfully"))
        .andExpect(jsonPath("$.data.id").value(WORK_ENTRY_ID))
        .andExpect(jsonPath("$.data.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.data.farmerId").value(FARMER_ID))
        .andExpect(jsonPath("$.data.totalAmount").value(4500.00))
        .andExpect(jsonPath("$.data.items.length()").value(2))
        .andExpect(jsonPath("$.data.items[0].workType").value("Nangarin"))
        .andExpect(jsonPath("$.data.items[0].workSubtype").value("Regular"))
        .andExpect(jsonPath("$.data.items[1].workType").value("Trip"))
        .andExpect(jsonPath("$.data.items[1].workSubtype").value("Tractor"));

    verify(workEntryService).createWorkEntry(BUSINESS_ID, request);
  }

  @Test
  void createWorkEntry_shouldReturnBadRequestForInvalidRequest() throws Exception {
    String invalidRequest =
        """
        {
          "location": "Village - Wagholi",
          "notes": "Invalid work entry"
        }
        """;

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/work-entries", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(workEntryService);
  }

  @Test
  void createWorkEntry_shouldReturnBadRequestWhenWorkTypeIsMissing() throws Exception {

    String invalidRequest =
        """
        {
          "farmerId": 15,
          "workDate": "2026-12-19",
          "location": "Village - Wagholi",
          "items": [
            {
              "workSubtype": "Regular",
              "totalWork": 10.000,
              "amount": 2500.00
            }
          ]
        }
        """;

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/work-entries", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(workEntryService);
  }

  @Test
  void createWorkEntry_shouldAcceptWorkItemWithoutSubtype() throws Exception {
    WorkEntryRequest request =
        new WorkEntryRequest(
            FARMER_ID,
            LocalDate.of(2026, 12, 19),
            "Village - Wagholi",
            null,
            List.of(
                new WorkEntryItemRequest(
                    "Nangarin", null, new BigDecimal("10.000"), new BigDecimal("2500.00"))));

    WorkEntryResponse response =
        new WorkEntryResponse(
            WORK_ENTRY_ID,
            BUSINESS_ID,
            FARMER_ID,
            "Test Farmer",
            LocalDate.of(2026, 12, 19),
            "Village - Wagholi",
            null,
            List.of(
                new WorkEntryItemResponse(
                    1L, 1, "Nangarin", null, new BigDecimal("10.000"), new BigDecimal("2500.00"))),
            new BigDecimal("2500.00"),
            10L,
            null,
            null,
            0L);

    when(workEntryService.createWorkEntry(BUSINESS_ID, request)).thenReturn(response);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/work-entries", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.items[0].workType").value("Nangarin"))
        .andExpect(jsonPath("$.data.items[0].workSubtype").doesNotExist())
        .andExpect(jsonPath("$.data.totalAmount").value(2500.00));

    verify(workEntryService).createWorkEntry(BUSINESS_ID, request);
  }

  @Test
  void getFarmerWorkHistory_shouldReturnPaginatedHistory() throws Exception {
    WorkEntrySummaryResponse summary =
        new WorkEntrySummaryResponse(
            WORK_ENTRY_ID,
            FARMER_ID,
            "Test Farmer",
            LocalDate.of(2026, 12, 19),
            "Village - Wagholi",
            2,
            new BigDecimal("4500.00"));

    Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "workDate"));

    Page<WorkEntrySummaryResponse> page = new PageImpl<>(List.of(summary), pageable, 1);

    when(workEntryService.getFarmerWorkHistory(BUSINESS_ID, FARMER_ID, pageable)).thenReturn(page);

    mockMvc
        .perform(
            get(
                    "/api/v1/businesses/{businessId}/farmers/{farmerId}/work-entries",
                    BUSINESS_ID,
                    FARMER_ID)
                .param("page", "0")
                .param("size", "10")
                .param("sort", "workDate,desc"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Farmer work history retrieved successfully"))
        .andExpect(jsonPath("$.data.content.length()").value(1))
        .andExpect(jsonPath("$.data.content[0].id").value(WORK_ENTRY_ID))
        .andExpect(jsonPath("$.data.content[0].farmerId").value(FARMER_ID))
        .andExpect(jsonPath("$.data.content[0].farmerName").value("Test Farmer"))
        .andExpect(jsonPath("$.data.content[0].itemCount").value(2))
        .andExpect(jsonPath("$.data.content[0].totalAmount").value(4500.00))
        .andExpect(jsonPath("$.data.totalElements").value(1));

    verify(workEntryService).getFarmerWorkHistory(BUSINESS_ID, FARMER_ID, pageable);
  }

  @Test
  void getWorkEntry_shouldReturnWorkEntryDetails() throws Exception {
    WorkEntryResponse response = workEntryResponse();

    when(workEntryService.getWorkEntry(BUSINESS_ID, FARMER_ID, WORK_ENTRY_ID)).thenReturn(response);

    mockMvc
        .perform(
            get(
                "/api/v1/businesses/{businessId}/farmers/{farmerId}/work-entries/{workEntryId}",
                BUSINESS_ID,
                FARMER_ID,
                WORK_ENTRY_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work entry retrieved successfully"))
        .andExpect(jsonPath("$.data.id").value(WORK_ENTRY_ID))
        .andExpect(jsonPath("$.data.businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.data.farmerId").value(FARMER_ID))
        .andExpect(jsonPath("$.data.items.length()").value(2))
        .andExpect(jsonPath("$.data.items[0].workType").value("Nangarin"))
        .andExpect(jsonPath("$.data.items[0].workSubtype").value("Regular"))
        .andExpect(jsonPath("$.data.items[0].totalWork").value(10.000))
        .andExpect(jsonPath("$.data.items[0].amount").value(2500.00))
        .andExpect(jsonPath("$.data.items[1].workType").value("Trip"))
        .andExpect(jsonPath("$.data.items[1].workSubtype").value("Tractor"))
        .andExpect(jsonPath("$.data.items[1].totalWork").value(5.000))
        .andExpect(jsonPath("$.data.items[1].amount").value(2000.00))
        .andExpect(jsonPath("$.data.totalAmount").value(4500.00));

    verify(workEntryService).getWorkEntry(BUSINESS_ID, FARMER_ID, WORK_ENTRY_ID);
  }

  @Test
  void getBusinessWorkEntries_shouldReturnPaginatedEntries() throws Exception {
    WorkEntrySummaryResponse summary =
        new WorkEntrySummaryResponse(
            WORK_ENTRY_ID,
            FARMER_ID,
            "Test Farmer",
            LocalDate.of(2026, 12, 19),
            "Village - Wagholi",
            2,
            new BigDecimal("4500.00"));

    Pageable pageable = PageRequest.of(0, 10);

    Page<WorkEntrySummaryResponse> page = new PageImpl<>(List.of(summary), pageable, 1);

    when(workEntryService.searchBusinessWorkEntries(
            eq(BUSINESS_ID),
            eq("Test"),
            eq(LocalDate.of(2026, 12, 1)),
            eq(LocalDate.of(2026, 12, 31)),
            eq(new BigDecimal("1000")),
            eq(new BigDecimal("5000")),
            eq("AMOUNT_DESC"),
            any(Pageable.class)))
        .thenReturn(page);

    mockMvc
        .perform(
            get("/api/v1/businesses/{businessId}/work-entries", BUSINESS_ID)
                .param("search", "Test")
                .param("fromDate", "2026-12-01")
                .param("toDate", "2026-12-31")
                .param("minAmount", "1000")
                .param("maxAmount", "5000")
                .param("sortBy", "AMOUNT_DESC")
                .param("page", "0")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Business work entries retrieved successfully"))
        .andExpect(jsonPath("$.data.content.length()").value(1))
        .andExpect(jsonPath("$.data.content[0].id").value(WORK_ENTRY_ID))
        .andExpect(jsonPath("$.data.content[0].farmerId").value(FARMER_ID))
        .andExpect(jsonPath("$.data.content[0].farmerName").value("Test Farmer"))
        .andExpect(jsonPath("$.data.content[0].workDate[0]").value(2026))
        .andExpect(jsonPath("$.data.content[0].workDate[1]").value(12))
        .andExpect(jsonPath("$.data.content[0].workDate[2]").value(19))
        .andExpect(jsonPath("$.data.content[0].location").value("Village - Wagholi"))
        .andExpect(jsonPath("$.data.content[0].itemCount").value(2))
        .andExpect(jsonPath("$.data.content[0].totalAmount").value(4500.00))
        .andExpect(jsonPath("$.data.totalElements").value(1));

    verify(workEntryService)
        .searchBusinessWorkEntries(
            eq(BUSINESS_ID),
            eq("Test"),
            eq(LocalDate.of(2026, 12, 1)),
            eq(LocalDate.of(2026, 12, 31)),
            eq(new BigDecimal("1000")),
            eq(new BigDecimal("5000")),
            eq("AMOUNT_DESC"),
            argThat(p -> p.getPageNumber() == 0 && p.getPageSize() == 10));
  }

  @Test
  void getBusinessWorkEntries_shouldReturnEmptyPage() throws Exception {
    Pageable pageable = PageRequest.of(0, 20);

    Page<WorkEntrySummaryResponse> emptyPage = new PageImpl<>(List.of(), pageable, 0);

    when(workEntryService.searchBusinessWorkEntries(
            eq(BUSINESS_ID),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            eq("DATE_DESC"),
            any(Pageable.class)))
        .thenReturn(emptyPage);

    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/work-entries", BUSINESS_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Business work entries retrieved successfully"))
        .andExpect(jsonPath("$.data.content.length()").value(0))
        .andExpect(jsonPath("$.data.totalElements").value(0));

    verify(workEntryService)
        .searchBusinessWorkEntries(
            eq(BUSINESS_ID),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            eq("DATE_DESC"),
            argThat(p -> p.getPageNumber() == 0 && p.getPageSize() == 20));
  }

  @Test
  void getBusinessWorkEntries_shouldForwardPaginationParameters() throws Exception {
    Pageable pageable = PageRequest.of(1, 5);

    Page<WorkEntrySummaryResponse> emptyPage = new PageImpl<>(List.of(), pageable, 0);

    when(workEntryService.searchBusinessWorkEntries(
            eq(BUSINESS_ID),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            eq("DATE_DESC"),
            any(Pageable.class)))
        .thenReturn(emptyPage);

    mockMvc
        .perform(
            get("/api/v1/businesses/{businessId}/work-entries", BUSINESS_ID)
                .param("page", "1")
                .param("size", "5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.number").value(1))
        .andExpect(jsonPath("$.data.size").value(5));

    verify(workEntryService)
        .searchBusinessWorkEntries(
            eq(BUSINESS_ID),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            isNull(),
            eq("DATE_DESC"),
            argThat(p -> p.getPageNumber() == 1 && p.getPageSize() == 5));
  }

  private WorkEntryRequest validRequest() {
    return new WorkEntryRequest(
        FARMER_ID,
        LocalDate.of(2026, 12, 19),
        "Village - Wagholi",
        "Work completed successfully",
        List.of(
            new WorkEntryItemRequest(
                "Nangarin", "Regular", new BigDecimal("10.000"), new BigDecimal("2500.00")),
            new WorkEntryItemRequest(
                "Trip", "Tractor", new BigDecimal("5.000"), new BigDecimal("2000.00"))));
  }

  private WorkEntryResponse workEntryResponse() {
    List<WorkEntryItemResponse> items =
        List.of(
            new WorkEntryItemResponse(
                1L, 1, "Nangarin", "Regular", new BigDecimal("10.000"), new BigDecimal("2500.00")),
            new WorkEntryItemResponse(
                2L, 2, "Trip", "Tractor", new BigDecimal("5.000"), new BigDecimal("2000.00")));

    return new WorkEntryResponse(
        WORK_ENTRY_ID,
        BUSINESS_ID,
        FARMER_ID,
        "Test Farmer",
        LocalDate.of(2026, 12, 19),
        "Village - Wagholi",
        "Work completed successfully",
        items,
        new BigDecimal("4500.00"),
        10L,
        null,
        null,
        0L);
  }
}
