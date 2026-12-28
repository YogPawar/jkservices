package com.jkservice.payment.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(
    name = "ReversePaymentRequest",
    description = "Request to record a full or partial payment reversal")
public record ReversePaymentRequest(
    @NotNull
        @PastOrPresent
        @Schema(
            description = "Date on which the payment reversal occurred",
            example = "2026-12-28",
            requiredMode = Schema.RequiredMode.REQUIRED)
        LocalDate transactionDate,
    @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 12, fraction = 2)
        @Schema(
            description = "Amount to reverse",
            example = "500.00",
            requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal amount,
    @Size(max = 30)
        @Schema(description = "Mode through which the amount was returned", example = "UPI")
        String transactionMode,
    @Size(max = 100)
        @Schema(
            description = "Reference number of the reversal transaction",
            example = "REFUND-UPI-101")
        String referenceNumber,
    @NotBlank
        @Size(max = 1000)
        @Schema(
            description = "Reason for reversing the payment",
            example = "Payment refunded to customer",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String reason,
    @NotBlank
        @Size(max = 100)
        @Schema(
            description = "Unique key to prevent duplicate reversal requests",
            example = "REVERSAL-KEY-101",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String idempotencyKey) {}
