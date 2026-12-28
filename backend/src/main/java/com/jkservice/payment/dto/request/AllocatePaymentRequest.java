package com.jkservice.payment.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AllocatePaymentRequest(
    @NotNull(message = "Invoice ID is required.")
        @Positive(message = "Invoice ID must be positive.")
        Long invoiceId,
    @NotNull(message = "Allocation amount is required.")
        @DecimalMin(value = "0.01", message = "Allocation amount must be greater than zero.")
        @Digits(
            integer = 12,
            fraction = 2,
            message = "Allocation amount must have at most 12 integer digits and 2 decimal places.")
        BigDecimal amount,
    @NotBlank(message = "Idempotency key is required.")
        @Size(max = 100, message = "Idempotency key cannot exceed 100 characters.")
        String idempotencyKey) {}
