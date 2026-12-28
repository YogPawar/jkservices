package com.jkservice.payment.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(
    name = "PaymentResponse",
    description =
        "Represents a customer payment recorded against a business. "
            + "The payment is a receipt and can be allocated to one or more invoices later.")
public record PaymentResponse(
    @Schema(
            description = "Unique payment identifier.",
            example = "101",
            accessMode = Schema.AccessMode.READ_ONLY)
        Long id,
    @Schema(description = "Business identifier that received the payment.", example = "1")
        Long businessId,
    @Schema(description = "Customer identifier who made the payment.", example = "25")
        Long customerId,
    @Schema(
            description = "Date on which the payment was received.",
            example = "2026-12-27",
            type = "string",
            format = "date")
        LocalDate paymentDate,
    @Schema(
            description =
                "Total amount received. This is the actual money received, "
                    + "not the amount allocated to invoices.",
            example = "5000.00",
            minimum = "0.01")
        BigDecimal amount,
    @Schema(
            description = "Payment mode used by the customer.",
            example = "UPI",
            allowableValues = {"CASH", "UPI", "BANK_TRANSFER", "CHEQUE", "CARD", "OTHER"})
        String paymentMode,
    @Schema(
            description = "Optional transaction reference number, such as a UPI or bank reference.",
            example = "UPI-20261227-123456",
            nullable = true)
        String referenceNumber,
    @Schema(
            description = "Three-letter currency code associated with the business.",
            example = "INR",
            allowableValues = {"INR"})
        String currencyCode,
    @Schema(
            description = "Optional notes about the payment.",
            example = "Advance payment received from customer.",
            nullable = true)
        String notes,
    @Schema(
            description = "Timestamp when the payment record was created.",
            example = "2026-12-27T14:30:00",
            type = "string",
            format = "date-time",
            accessMode = Schema.AccessMode.READ_ONLY)
        LocalDateTime createdAt) {}
