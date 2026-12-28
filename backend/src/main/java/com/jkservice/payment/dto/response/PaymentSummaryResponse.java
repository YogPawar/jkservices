package com.jkservice.payment.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(
    name = "PaymentSummaryResponse",
    description =
        "Provides a financial summary of a recorded customer payment, "
            + "including allocated, available, and reversed amounts.")
public record PaymentSummaryResponse(
    @Schema(
            description = "Total amount received from the customer.",
            example = "10000.00",
            minimum = "0.00")
        BigDecimal totalReceived,
    @Schema(
            description = "Net amount allocated to invoices after allocation compensations.",
            example = "6000.00",
            minimum = "0.00")
        BigDecimal totalAllocated,
    @Schema(
            description =
                "Remaining amount available for future invoice allocations. "
                    + "Calculated as total received minus net allocated amount minus net reversed amount.",
            example = "3000.00",
            minimum = "0.00")
        BigDecimal availableAmount,
    @Schema(
            description = "Net amount reversed from the original payment.",
            example = "1000.00",
            minimum = "0.00")
        BigDecimal totalReversed,
    @Schema(
            description = "Three-letter currency code associated with the payment.",
            example = "INR")
        String currencyCode) {}
