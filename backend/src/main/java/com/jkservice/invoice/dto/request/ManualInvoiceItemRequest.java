package com.jkservice.invoice.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(
    name = "ManualInvoiceItemRequest",
    description = "Request containing a manually entered invoice line item.")
public record ManualInvoiceItemRequest(
    @Schema(
            description = "Description of the invoice item.",
            example = "Transportation charges",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Description is required")
        @Size(max = 500, message = "Description cannot exceed 500 characters")
        String description,
    @Schema(
            description = "Quantity associated with this invoice item.",
            example = "2.500",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.001", message = "Quantity must be greater than zero")
        BigDecimal quantity,
    @Schema(
            description =
                "Manually entered total amount for this invoice item. This is not a unit rate.",
            example = "1500.00",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.00", message = "Amount cannot be negative")
        BigDecimal amount,
    @Schema(
            description = "Date associated with the invoice item.",
            example = "2026-12-15",
            nullable = true)
        LocalDate workDate,
    @Schema(
            description = "Location associated with the invoice item.",
            example = "Pune",
            nullable = true)
        @Size(max = 255, message = "Location cannot exceed 255 characters")
        String location) {}
