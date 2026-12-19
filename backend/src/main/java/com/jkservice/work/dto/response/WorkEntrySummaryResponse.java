package com.jkservice.work.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Summary of a farmer's work entry for paginated work history")
public record WorkEntrySummaryResponse(
    @Schema(description = "Unique work entry ID", example = "501") Long id,
    @Schema(description = "Farmer ID", example = "15") Long farmerId,
    @Schema(description = "Farmer name", example = "Ramesh Patil") String farmerName,
    @Schema(description = "Date on which the work was performed", example = "2026-12-19")
        LocalDate workDate,
    @Schema(description = "Location where the work was performed", example = "Village - Wagholi")
        String location,
    @Schema(description = "Number of work items in this entry", example = "3") Integer itemCount,
    @Schema(description = "Total amount calculated from all work items", example = "4500.00")
        BigDecimal totalAmount) {}
