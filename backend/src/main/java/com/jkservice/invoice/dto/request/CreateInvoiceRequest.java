package com.jkservice.invoice.dto.request;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(
    name = "CreateInvoiceRequest",
    description =
        "Request to create an invoice for a farmer using selected uninvoiced work items and optional manual invoice items.")
public record CreateInvoiceRequest(
    @Schema(
            description = "ID of the farmer for whom the invoice is being created.",
            example = "101",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Farmer ID is required")
        Long farmerId,
    @Schema(
            description = "Date on which the invoice is created.",
            example = "2026-12-20",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Invoice date is required")
        LocalDate invoiceDate,
    @Schema(description = "Payment due date.", example = "2027-01-19", nullable = true)
        LocalDate dueDate,
    @Schema(
            description = "Start date of the billing period.",
            example = "2026-12-01",
            nullable = true)
        LocalDate billingPeriodStart,
    @Schema(
            description = "End date of the billing period.",
            example = "2026-12-20",
            nullable = true)
        LocalDate billingPeriodEnd,
    @ArraySchema(
            arraySchema =
                @Schema(
                    description =
                        "IDs of individual work-entry items selected for invoicing. Items can belong to multiple work entries but must belong to the same farmer and business."),
            schema = @Schema(example = "501"))
        @NotNull(message = "Work item selection is required")
        @Size(max = 500, message = "Cannot select more than 500 work items")
        List<Long> workEntryItemIds,
    @ArraySchema(
            arraySchema = @Schema(description = "Optional manually entered invoice line items."),
            schema = @Schema(implementation = ManualInvoiceItemRequest.class))
        @Valid
        @Size(max = 100, message = "Cannot add more than 100 manual items")
        List<ManualInvoiceItemRequest> manualItems,
    @Schema(
            description = "Discount amount applied to the invoice subtotal.",
            example = "100.00",
            defaultValue = "0.00")
        @DecimalMin(value = "0.00", message = "Discount cannot be negative")
        BigDecimal discountAmount,
    @Schema(
            description = "Positive or negative adjustment amount applied to the invoice.",
            example = "50.00",
            defaultValue = "0.00")
        BigDecimal adjustmentAmount,
    @Schema(description = "Label describing the applicable tax, if any.", example = "GST")
        @Size(max = 100, message = "Tax label cannot exceed 100 characters")
        String taxLabel,
    @Schema(
            description =
                "Tax amount applied to the invoice. The backend validates and calculates the final invoice total.",
            example = "261.00",
            defaultValue = "0.00")
        @DecimalMin(value = "0.00", message = "Tax cannot be negative")
        BigDecimal taxAmount,
    @Schema(
            description = "Additional notes displayed on the invoice.",
            example = "Payment to be completed within 30 days.")
        @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
        String notes,
    @Schema(
            description = "Payment terms displayed on the invoice.",
            example = "Payment due within 30 days.")
        @Size(max = 2000, message = "Terms cannot exceed 2000 characters")
        String terms) {}
