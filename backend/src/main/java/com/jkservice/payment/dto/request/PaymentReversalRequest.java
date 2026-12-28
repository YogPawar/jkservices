package com.jkservice.payment.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Request to reverse a received customer payment")
public record PaymentReversalRequest(
    @NotNull
        @Schema(
            description = "Date on which the payment reversal is recorded",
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
        @Schema(description = "Mode through which the amount is returned", example = "UPI")
        String transactionMode,
    @Size(max = 100)
        @Schema(description = "External transaction reference number", example = "REFUND-UPI-101")
        String referenceNumber,
    @NotBlank
        @Size(max = 1000)
        @Schema(
            description = "Reason for reversing the payment",
            example = "Payment received incorrectly",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String reason,
    @NotBlank
        @Size(max = 100)
        @Schema(
            description = "Unique key used to prevent duplicate reversal requests",
            example = "PAYMENT-REVERSAL-KEY-101",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String idempotencyKey) {}
