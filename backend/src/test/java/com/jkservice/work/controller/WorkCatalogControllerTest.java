package com.jkservice.work.controller;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jkservice.work.dto.request.WorkSubtypeRequest;
import com.jkservice.work.dto.request.WorkTypeRequest;
import com.jkservice.work.dto.response.WorkSubtypeResponse;
import com.jkservice.work.dto.response.WorkTypeResponse;
import com.jkservice.work.service.WorkCatalogService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class WorkCatalogControllerTest {

  private static final Long BUSINESS_ID = 10L;
  private static final Long WORK_TYPE_ID = 1L;
  private static final Long WORK_SUBTYPE_ID = 100L;

  @Mock private WorkCatalogService workCatalogService;

  private MockMvc mockMvc;

  private ObjectMapper objectMapper;

  private LocalValidatorFactoryBean validator;

  private WorkTypeResponse workTypeResponse;

  private WorkSubtypeResponse workSubtypeResponse;

  @BeforeEach
  void setUp() {
    objectMapper = new ObjectMapper();

    validator = new LocalValidatorFactoryBean();
    validator.afterPropertiesSet();

    WorkCatalogController controller = new WorkCatalogController(workCatalogService);

    mockMvc = MockMvcBuilders.standaloneSetup(controller).setValidator(validator).build();

    workTypeResponse = new WorkTypeResponse(WORK_TYPE_ID, BUSINESS_ID, "Nangarin", true);

    workSubtypeResponse =
        new WorkSubtypeResponse(WORK_SUBTYPE_ID, BUSINESS_ID, WORK_TYPE_ID, "Tractor Work", true);
  }

  // ---------------------------------------------------------
  // Get work types
  // ---------------------------------------------------------

  @Test
  void getWorkTypes_shouldReturnActiveWorkTypes() throws Exception {
    when(workCatalogService.getWorkTypes(BUSINESS_ID)).thenReturn(List.of(workTypeResponse));

    mockMvc
        .perform(get("/api/v1/businesses/{businessId}/work-types", BUSINESS_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work types retrieved successfully"))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].id").value(WORK_TYPE_ID))
        .andExpect(jsonPath("$.data[0].businessId").value(BUSINESS_ID))
        .andExpect(jsonPath("$.data[0].name").value("Nangarin"))
        .andExpect(jsonPath("$.data[0].active").value(true))
        .andExpect(jsonPath("$.timestamp").exists());

    verify(workCatalogService).getWorkTypes(BUSINESS_ID);
  }

  // ---------------------------------------------------------
  // Create work type
  // ---------------------------------------------------------

  @Test
  void createWorkType_shouldReturnCreated() throws Exception {
    WorkTypeRequest request = new WorkTypeRequest("Nangarin");

    when(workCatalogService.createWorkType(BUSINESS_ID, request)).thenReturn(workTypeResponse);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/work-types", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work type created successfully"))
        .andExpect(jsonPath("$.data.id").value(WORK_TYPE_ID))
        .andExpect(jsonPath("$.data.name").value("Nangarin"));

    verify(workCatalogService).createWorkType(BUSINESS_ID, request);
  }

  // ---------------------------------------------------------
  // Update work type
  // ---------------------------------------------------------

  @Test
  void updateWorkType_shouldReturnUpdatedWorkType() throws Exception {
    WorkTypeRequest request = new WorkTypeRequest("Updated Nangarin");

    WorkTypeResponse updatedResponse =
        new WorkTypeResponse(WORK_TYPE_ID, BUSINESS_ID, "Updated Nangarin", true);

    when(workCatalogService.updateWorkType(BUSINESS_ID, WORK_TYPE_ID, request))
        .thenReturn(updatedResponse);

    mockMvc
        .perform(
            put(
                    "/api/v1/businesses/{businessId}/work-types/{workTypeId}",
                    BUSINESS_ID,
                    WORK_TYPE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work type updated successfully"))
        .andExpect(jsonPath("$.data.name").value("Updated Nangarin"));

    verify(workCatalogService).updateWorkType(BUSINESS_ID, WORK_TYPE_ID, request);
  }

  // ---------------------------------------------------------
  // Deactivate work type
  // ---------------------------------------------------------

  @Test
  void deactivateWorkType_shouldReturnSuccess() throws Exception {
    doNothing().when(workCatalogService).deactivateWorkType(BUSINESS_ID, WORK_TYPE_ID);

    mockMvc
        .perform(
            delete(
                "/api/v1/businesses/{businessId}/work-types/{workTypeId}",
                BUSINESS_ID,
                WORK_TYPE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work type deactivated successfully"))
        .andExpect(jsonPath("$.data").doesNotExist());

    verify(workCatalogService).deactivateWorkType(BUSINESS_ID, WORK_TYPE_ID);
  }

  // ---------------------------------------------------------
  // Get work subtypes
  // ---------------------------------------------------------

  @Test
  void getWorkSubtypes_shouldReturnActiveSubtypes() throws Exception {
    when(workCatalogService.getWorkSubtypes(BUSINESS_ID, WORK_TYPE_ID))
        .thenReturn(List.of(workSubtypeResponse));

    mockMvc
        .perform(
            get(
                "/api/v1/businesses/{businessId}/work-types/{workTypeId}/subtypes",
                BUSINESS_ID,
                WORK_TYPE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work subtypes retrieved successfully"))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data.length()").value(1))
        .andExpect(jsonPath("$.data[0].id").value(WORK_SUBTYPE_ID))
        .andExpect(jsonPath("$.data[0].workTypeId").value(WORK_TYPE_ID))
        .andExpect(jsonPath("$.data[0].name").value("Tractor Work"));

    verify(workCatalogService).getWorkSubtypes(BUSINESS_ID, WORK_TYPE_ID);
  }

  // ---------------------------------------------------------
  // Create work subtype
  // ---------------------------------------------------------

  @Test
  void createWorkSubtype_shouldReturnCreated() throws Exception {
    WorkSubtypeRequest request = new WorkSubtypeRequest("Tractor Work");

    when(workCatalogService.createWorkSubtype(BUSINESS_ID, WORK_TYPE_ID, request))
        .thenReturn(workSubtypeResponse);

    mockMvc
        .perform(
            post(
                    "/api/v1/businesses/{businessId}/work-types/{workTypeId}/subtypes",
                    BUSINESS_ID,
                    WORK_TYPE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work subtype created successfully"))
        .andExpect(jsonPath("$.data.id").value(WORK_SUBTYPE_ID))
        .andExpect(jsonPath("$.data.name").value("Tractor Work"));

    verify(workCatalogService).createWorkSubtype(BUSINESS_ID, WORK_TYPE_ID, request);
  }

  // ---------------------------------------------------------
  // Update work subtype
  // ---------------------------------------------------------

  @Test
  void updateWorkSubtype_shouldReturnUpdatedSubtype() throws Exception {
    WorkSubtypeRequest request = new WorkSubtypeRequest("Manual Work");

    WorkSubtypeResponse updatedResponse =
        new WorkSubtypeResponse(WORK_SUBTYPE_ID, BUSINESS_ID, WORK_TYPE_ID, "Manual Work", true);

    when(workCatalogService.updateWorkSubtype(BUSINESS_ID, WORK_TYPE_ID, WORK_SUBTYPE_ID, request))
        .thenReturn(updatedResponse);

    mockMvc
        .perform(
            put(
                    "/api/v1/businesses/{businessId}/work-types/{workTypeId}/subtypes/{workSubtypeId}",
                    BUSINESS_ID,
                    WORK_TYPE_ID,
                    WORK_SUBTYPE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work subtype updated successfully"))
        .andExpect(jsonPath("$.data.name").value("Manual Work"));

    verify(workCatalogService)
        .updateWorkSubtype(BUSINESS_ID, WORK_TYPE_ID, WORK_SUBTYPE_ID, request);
  }

  // ---------------------------------------------------------
  // Deactivate work subtype
  // ---------------------------------------------------------

  @Test
  void deactivateWorkSubtype_shouldReturnSuccess() throws Exception {
    doNothing()
        .when(workCatalogService)
        .deactivateWorkSubtype(BUSINESS_ID, WORK_TYPE_ID, WORK_SUBTYPE_ID);

    mockMvc
        .perform(
            delete(
                "/api/v1/businesses/{businessId}/work-types/{workTypeId}/subtypes/{workSubtypeId}",
                BUSINESS_ID,
                WORK_TYPE_ID,
                WORK_SUBTYPE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Work subtype deactivated successfully"))
        .andExpect(jsonPath("$.data").doesNotExist());

    verify(workCatalogService).deactivateWorkSubtype(BUSINESS_ID, WORK_TYPE_ID, WORK_SUBTYPE_ID);
  }

  // ---------------------------------------------------------
  // Request validation
  // ---------------------------------------------------------

  @Test
  void createWorkType_shouldRejectBlankName() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/work-types", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": " "
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  void createWorkSubtype_shouldRejectBlankName() throws Exception {
    mockMvc
        .perform(
            post(
                    "/api/v1/businesses/{businessId}/work-types/{workTypeId}/subtypes",
                    BUSINESS_ID,
                    WORK_TYPE_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "name": ""
                    }
                    """))
        .andExpect(status().isBadRequest());
  }

  @Test
  void createWorkType_shouldRejectNameExceeding100Characters() throws Exception {

    String longName = "A".repeat(101);

    mockMvc
        .perform(
            post("/api/v1/businesses/{businessId}/work-types", BUSINESS_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new WorkTypeRequest(longName))))
        .andExpect(status().isBadRequest());
  }
}
