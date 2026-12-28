package com.jkservice.payment.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordPaymentRequest(
    @NotNull(message = "Payment date is required") LocalDate paymentDate,
    @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
        @Digits(
            integer = 12,
            fraction = 2,
            message = "Payment amount supports up to 2 decimal places")
        BigDecimal amount,
    @NotBlank(message = "Payment mode is required") @Size(max = 30) String paymentMode,
    @Size(max = 100) String referenceNumber,
    @NotBlank(message = "Idempotency key is required") @Size(max = 100) String idempotencyKey,
    String notes) {}
