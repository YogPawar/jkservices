package com.jkservice.payment.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(
    name = "PaymentReversalResponse",
    description = "Details of a full or partial payment reversal")
public record PaymentReversalResponse(
    @Schema(description = "Unique payment reversal ID", example = "501") Long id,
    @Schema(description = "Business ID associated with the reversal", example = "1")
        Long businessId,
    @Schema(description = "Customer ID associated with the reversal", example = "25")
        Long customerId,
    @Schema(description = "Original payment ID being reversed", example = "101") Long paymentId,
    @Schema(
            description = "Reversal ledger transaction type",
            example = "REVERSAL",
            allowableValues = {"REVERSAL", "COMPENSATION"})
        String transactionType,
    @Schema(
            description = "Related reversal transaction ID; null for an original reversal",
            example = "500",
            nullable = true)
        Long relatedTransactionId,
    @Schema(description = "Date on which the reversal occurred", example = "2026-12-28")
        LocalDate transactionDate,
    @Schema(description = "Amount returned to the customer", example = "500.00", type = "number")
        BigDecimal amount,
    @Schema(
            description = "Payment mode used to return the amount",
            example = "UPI",
            nullable = true)
        String transactionMode,
    @Schema(
            description = "External reference number for the reversal",
            example = "REFUND-UPI-101",
            nullable = true)
        String referenceNumber,
    @Schema(
            description = "Reason for reversing the payment",
            example = "Payment refunded to customer")
        String reason,
    @Schema(
            description = "Timestamp when the reversal record was created",
            example = "2026-12-28T14:30:00")
        LocalDateTime createdAt) {}
