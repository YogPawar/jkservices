package com.jkservice.work.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Individual work item recorded in a farmer work entry")
public record WorkEntryItemResponse(
    @Schema(description = "Unique work item ID", example = "101") Long id,
    @Schema(description = "Display order of the item within the entry", example = "1")
        Integer lineNumber,
    @Schema(
            description = "Work type entered by the user",
            example = "Nangarin",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String workType,
    @Schema(description = "Optional work subtype entered by the user", example = "Tractor Work")
        String workSubtype,
    @Schema(description = "Total quantity of work performed", example = "12.500")
        BigDecimal totalWork,
    @Schema(description = "Manually entered amount for this work item", example = "2500.00")
        BigDecimal amount) {}
