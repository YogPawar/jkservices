package com.jkservice.work.controller;

import com.jkservice.common.response.ApiResponse;
import com.jkservice.work.dto.request.WorkSubtypeRequest;
import com.jkservice.work.dto.request.WorkTypeRequest;
import com.jkservice.work.dto.response.WorkSubtypeResponse;
import com.jkservice.work.dto.response.WorkTypeResponse;
import com.jkservice.work.service.WorkCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/businesses/{businessId}/work-types")
@RequiredArgsConstructor
@Tag(name = "Work Catalog", description = "Manage business-specific work types and their subtypes")
public class WorkCatalogController {

  private final WorkCatalogService workCatalogService;

  // ---------------------------------------------------------
  // Work types
  // ---------------------------------------------------------

  @GetMapping
  @Operation(
      summary = "Get work types",
      description = "Retrieves all active work types configured for a business.")
  public ResponseEntity<ApiResponse<List<WorkTypeResponse>>> getWorkTypes(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId) {

    List<WorkTypeResponse> response = workCatalogService.getWorkTypes(businessId);

    return ResponseEntity.ok(ApiResponse.success("Work types retrieved successfully", response));
  }

  @PostMapping
  @Operation(
      summary = "Create work type",
      description = "Creates a new work type for a business. Requires Business Admin access.")
  public ResponseEntity<ApiResponse<WorkTypeResponse>> createWorkType(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId,
      @Valid @RequestBody WorkTypeRequest request) {

    WorkTypeResponse response = workCatalogService.createWorkType(businessId, request);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("Work type created successfully", response));
  }

  @PutMapping("/{workTypeId}")
  @Operation(
      summary = "Update work type",
      description = "Updates an existing work type. Requires Business Admin access.")
  public ResponseEntity<ApiResponse<WorkTypeResponse>> updateWorkType(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId,
      @Parameter(description = "Work type ID", example = "1") @PathVariable Long workTypeId,
      @Valid @RequestBody WorkTypeRequest request) {

    WorkTypeResponse response = workCatalogService.updateWorkType(businessId, workTypeId, request);

    return ResponseEntity.ok(ApiResponse.success("Work type updated successfully", response));
  }

  @DeleteMapping("/{workTypeId}")
  @Operation(
      summary = "Deactivate work type",
      description =
          "Deactivates a work type without deleting its historical records. Requires Business Admin access.")
  public ResponseEntity<ApiResponse<Void>> deactivateWorkType(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId,
      @Parameter(description = "Work type ID", example = "1") @PathVariable Long workTypeId) {

    workCatalogService.deactivateWorkType(businessId, workTypeId);

    return ResponseEntity.ok(ApiResponse.success("Work type deactivated successfully", null));
  }

  // ---------------------------------------------------------
  // Work subtypes
  // ---------------------------------------------------------

  @GetMapping("/{workTypeId}/subtypes")
  @Operation(
      summary = "Get work subtypes",
      description = "Retrieves all active subtypes configured under a work type.")
  public ResponseEntity<ApiResponse<List<WorkSubtypeResponse>>> getWorkSubtypes(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId,
      @Parameter(description = "Parent work type ID", example = "1") @PathVariable
          Long workTypeId) {

    List<WorkSubtypeResponse> response = workCatalogService.getWorkSubtypes(businessId, workTypeId);

    return ResponseEntity.ok(ApiResponse.success("Work subtypes retrieved successfully", response));
  }

  @PostMapping("/{workTypeId}/subtypes")
  @Operation(
      summary = "Create work subtype",
      description = "Creates a subtype under a work type. Requires Business Admin access.")
  public ResponseEntity<ApiResponse<WorkSubtypeResponse>> createWorkSubtype(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId,
      @Parameter(description = "Parent work type ID", example = "1") @PathVariable Long workTypeId,
      @Valid @RequestBody WorkSubtypeRequest request) {

    WorkSubtypeResponse response =
        workCatalogService.createWorkSubtype(businessId, workTypeId, request);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("Work subtype created successfully", response));
  }

  @PutMapping("/{workTypeId}/subtypes/{workSubtypeId}")
  @Operation(
      summary = "Update work subtype",
      description = "Updates an existing subtype. Requires Business Admin access.")
  public ResponseEntity<ApiResponse<WorkSubtypeResponse>> updateWorkSubtype(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId,
      @Parameter(description = "Parent work type ID", example = "1") @PathVariable Long workTypeId,
      @Parameter(description = "Work subtype ID", example = "100") @PathVariable Long workSubtypeId,
      @Valid @RequestBody WorkSubtypeRequest request) {

    WorkSubtypeResponse response =
        workCatalogService.updateWorkSubtype(businessId, workTypeId, workSubtypeId, request);

    return ResponseEntity.ok(ApiResponse.success("Work subtype updated successfully", response));
  }

  @DeleteMapping("/{workTypeId}/subtypes/{workSubtypeId}")
  @Operation(
      summary = "Deactivate work subtype",
      description =
          "Deactivates a subtype without deleting historical records. Requires Business Admin access.")
  public ResponseEntity<ApiResponse<Void>> deactivateWorkSubtype(
      @Parameter(description = "Business ID", example = "10") @PathVariable Long businessId,
      @Parameter(description = "Parent work type ID", example = "1") @PathVariable Long workTypeId,
      @Parameter(description = "Work subtype ID", example = "100") @PathVariable
          Long workSubtypeId) {

    workCatalogService.deactivateWorkSubtype(businessId, workTypeId, workSubtypeId);

    return ResponseEntity.ok(ApiResponse.success("Work subtype deactivated successfully", null));
  }
}
