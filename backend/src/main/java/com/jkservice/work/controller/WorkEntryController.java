package com.jkservice.work.controller;

import com.jkservice.common.response.ApiResponse;
import com.jkservice.work.dto.request.WorkEntryRequest;
import com.jkservice.work.dto.response.WorkEntryResponse;
import com.jkservice.work.dto.response.WorkEntrySummaryResponse;
import com.jkservice.work.service.WorkEntryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/businesses/{businessId}")
@RequiredArgsConstructor
@Tag(name = "Work Entries", description = "APIs for recording and retrieving farmer work entries")
public class WorkEntryController {

  private final WorkEntryService workEntryService;

  @PostMapping("/work-entries")
  @Operation(
      summary = "Create a work entry",
      description =
          "Creates a work entry for a farmer in the specified business. "
              + "A work entry can contain multiple work items.")
  public ResponseEntity<ApiResponse<WorkEntryResponse>> createWorkEntry(
      @Parameter(description = "Business ID", example = "1") @PathVariable Long businessId,
      @Valid @RequestBody WorkEntryRequest request) {

    WorkEntryResponse response = workEntryService.createWorkEntry(businessId, request);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("Work entry created successfully", response));
  }

  @GetMapping("/farmers/{farmerId}/work-entries")
  @Operation(
      summary = "Get farmer work history",
      description =
          "Retrieves paginated work-entry history for a farmer, "
              + "including the item count and total amount for each entry.")
  public ResponseEntity<ApiResponse<Page<WorkEntrySummaryResponse>>> getFarmerWorkHistory(
      @Parameter(description = "Business ID", example = "1") @PathVariable Long businessId,
      @Parameter(description = "Farmer ID", example = "15") @PathVariable Long farmerId,
      @ParameterObject
          @PageableDefault(size = 20, sort = "workDate", direction = Sort.Direction.DESC)
          Pageable pageable) {

    Page<WorkEntrySummaryResponse> response =
        workEntryService.getFarmerWorkHistory(businessId, farmerId, pageable);

    return ResponseEntity.ok(
        ApiResponse.success("Farmer work history retrieved successfully", response));
  }

  @GetMapping("/farmers/{farmerId}/work-entries/{workEntryId}")
  @Operation(
      summary = "Get work entry details",
      description =
          "Retrieves a specific work entry with all its work items and calculated total amount.")
  public ResponseEntity<ApiResponse<WorkEntryResponse>> getWorkEntry(
      @Parameter(description = "Business ID", example = "1") @PathVariable Long businessId,
      @Parameter(description = "Farmer ID", example = "15") @PathVariable Long farmerId,
      @Parameter(description = "Work entry ID", example = "100") @PathVariable Long workEntryId) {

    WorkEntryResponse response = workEntryService.getWorkEntry(businessId, farmerId, workEntryId);

    return ResponseEntity.ok(ApiResponse.success("Work entry retrieved successfully", response));
  }

  @GetMapping("/work-entries")
  @Operation(
      summary = "Search business work entries",
      description =
          "Retrieves paginated work entries with optional combined filters for farmer name/code, "
              + "work date range and total amount range. Supports sorting by date or amount.")
  public ResponseEntity<ApiResponse<Page<WorkEntrySummaryResponse>>> getBusinessWorkEntries(
      @Parameter(description = "Business ID", example = "1") @PathVariable Long businessId,
      @Parameter(description = "Search by farmer name or farmer code", example = "Ramesh")
          @RequestParam(required = false)
          String search,
      @Parameter(description = "Start date (inclusive)", example = "2026-01-01")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fromDate,
      @Parameter(description = "End date (inclusive)", example = "2026-12-31")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate toDate,
      @Parameter(description = "Minimum work-entry total amount", example = "500")
          @RequestParam(required = false)
          BigDecimal minAmount,
      @Parameter(description = "Maximum work-entry total amount", example = "10000")
          @RequestParam(required = false)
          BigDecimal maxAmount,
      @Parameter(
              description = "Sort option: DATE_DESC, DATE_ASC, AMOUNT_DESC or AMOUNT_ASC",
              example = "DATE_DESC")
          @RequestParam(defaultValue = "DATE_DESC")
          String sortBy,
      @ParameterObject @PageableDefault(size = 20) Pageable pageable) {

    Page<WorkEntrySummaryResponse> response =
        workEntryService.searchBusinessWorkEntries(
            businessId, search, fromDate, toDate, minAmount, maxAmount, sortBy, pageable);

    return ResponseEntity.ok(
        ApiResponse.success("Business work entries retrieved successfully", response));
  }
}
