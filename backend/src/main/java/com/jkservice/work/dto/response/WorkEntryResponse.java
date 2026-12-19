package com.jkservice.work.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Farmer work entry details with its individual work items")
public record WorkEntryResponse(
    @Schema(description = "Unique work entry ID", example = "501") Long id,
    @Schema(description = "Business ID", example = "10") Long businessId,
    @Schema(description = "Farmer ID", example = "15") Long farmerId,
    @Schema(description = "Farmer name", example = "Ramesh Patil") String farmerName,
    @Schema(description = "Date on which the work was performed", example = "2026-12-19")
        LocalDate workDate,
    @Schema(description = "Location where the work was performed", example = "Village - Wagholi")
        String location,
    @Schema(description = "Additional notes about the work entry") String notes,
    @Schema(description = "Individual work items in this entry") List<WorkEntryItemResponse> items,
    @Schema(
            description = "Total amount calculated by summing all work item amounts",
            example = "4500.00")
        BigDecimal totalAmount,
    @Schema(description = "User ID who created this entry", example = "1") Long createdBy,
    @Schema(description = "Entry creation timestamp") LocalDateTime createdAt,
    @Schema(description = "Last update timestamp") LocalDateTime updatedAt,
    @Schema(description = "Optimistic locking version", example = "0") Long version) {}
