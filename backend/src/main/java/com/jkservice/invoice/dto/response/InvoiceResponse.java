package com.jkservice.invoice.dto.response;

import com.jkservice.invoice.enums.InvoiceDisplayStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Schema(
    name = "InvoiceResponse",
    description =
        "Invoice details including business and customer snapshots, amounts, payment summary and invoice items.")
public record InvoiceResponse(
    @Schema(description = "Unique invoice ID.", example = "1001") Long id,
    @Schema(description = "Business ID.", example = "10") Long businessId,
    @Schema(description = "Customer ID associated with the farmer.", example = "201")
        Long customerId,
    @Schema(description = "System-generated invoice number.", example = "INV/2026-27/000001")
        String invoiceNumber,
    @Schema(description = "Invoice creation date.", example = "2026-12-20") LocalDate invoiceDate,
    @Schema(description = "Payment due date.", example = "2027-01-19", nullable = true)
        LocalDate dueDate,
    @Schema(description = "Billing period start date.", example = "2026-12-01", nullable = true)
        LocalDate billingPeriodStart,
    @Schema(description = "Billing period end date.", example = "2026-12-20", nullable = true)
        LocalDate billingPeriodEnd,
    @Schema(description = "Invoice currency code.", example = "INR") String currencyCode,
    @Schema(
            description = "Total of invoice items before discount, adjustment and tax.",
            example = "5000.00")
        BigDecimal subtotal,
    @Schema(description = "Discount applied to the invoice.", example = "100.00")
        BigDecimal discountAmount,
    @Schema(description = "Additional positive or negative adjustment.", example = "50.00")
        BigDecimal adjustmentAmount,
    @Schema(description = "Tax label, if applicable.", example = "GST", nullable = true)
        String taxLabel,
    @Schema(description = "Tax amount.", example = "891.00") BigDecimal taxAmount,
    @Schema(description = "Final invoice amount.", example = "5841.00") BigDecimal totalAmount,
    @Schema(description = "Total amount paid against this invoice.", example = "2000.00")
        BigDecimal paidAmount,
    @Schema(description = "Remaining outstanding amount.", example = "3841.00")
        BigDecimal outstandingAmount,
    @Schema(
            description =
                "Calculated invoice display status. OVERDUE is derived from due date and outstanding amount.",
            example = "PARTIALLY_PAID",
            implementation = InvoiceDisplayStatus.class)
        InvoiceDisplayStatus status,
    @Schema(description = "Additional invoice notes.", nullable = true) String notes,
    @Schema(description = "Invoice payment terms.", nullable = true) String terms,
    @Schema(
            description = "Business name snapshot.",
            example = "JK Farming Services",
            nullable = true)
        String businessName,
    @Schema(
            description = "Business address snapshot.",
            example = "Pune, Maharashtra",
            nullable = true)
        String businessAddress,
    @Schema(description = "Business phone snapshot.", example = "9876543210", nullable = true)
        String businessPhone,
    @Schema(
            description = "Business email snapshot.",
            example = "contact@example.com",
            nullable = true)
        String businessEmail,
    @Schema(description = "Customer name snapshot.", example = "Ramesh Patil") String customerName,
    @Schema(
            description = "Customer address snapshot.",
            example = "Pune, Maharashtra",
            nullable = true)
        String customerAddress,
    @Schema(description = "Customer phone snapshot.", example = "9876543210", nullable = true)
        String customerPhone,
    @Schema(description = "Date and time when the invoice was issued.", nullable = true)
    LocalDateTime issuedAt,
    @Schema(description = "Date and time when the invoice was created.") LocalDateTime createdAt,
    @ArraySchema(
            arraySchema = @Schema(description = "Invoice line items."),
            schema = @Schema(implementation = InvoiceItemResponse.class))
        List<InvoiceItemResponse> items) {}
