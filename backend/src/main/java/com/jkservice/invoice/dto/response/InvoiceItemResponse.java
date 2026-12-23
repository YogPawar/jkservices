package com.jkservice.invoice.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(
    name = "InvoiceItemResponse",
    description = "Invoice line item containing its description, quantity and actual amount.")
public record InvoiceItemResponse(
    @Schema(description = "Unique invoice item ID.", example = "1001") Long id,
    @Schema(
            description = "Source work-entry item ID. Null for manually entered invoice items.",
            example = "501",
            nullable = true)
        Long workEntryItemId,
    @Schema(description = "Display order of the invoice item.", example = "1") Integer lineNumber,
    @Schema(
            description = "Snapshot description of the invoice item.",
            example = "Nangarin - Tractor work")
        String description,
    @Schema(description = "Date associated with the work.", example = "2026-12-15", nullable = true)
        LocalDate workDate,
    @Schema(
            description = "Location where the work was performed.",
            example = "Pune",
            nullable = true)
        String location,
    @Schema(description = "Snapshot quantity of the work item.", example = "2.500")
        BigDecimal quantity,
    @Schema(
            description =
                "Actual manually entered total amount for the item. No unit rate is derived.",
            example = "1500.00")
        BigDecimal amount) {}
