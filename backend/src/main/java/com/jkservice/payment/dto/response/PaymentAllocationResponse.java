package com.jkservice.payment.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(
    name = "PaymentAllocationResponse",
    description =
        """
        Represents a payment allocation or compensation transaction
        linking a customer payment to an invoice.
        """)
public record PaymentAllocationResponse(
    @Schema(
            description = "Unique payment allocation transaction identifier.",
            example = "501",
            accessMode = Schema.AccessMode.READ_ONLY)
        Long id,
    @Schema(description = "Business identifier associated with the transaction.", example = "1")
        Long businessId,
    @Schema(description = "Customer identifier associated with the transaction.", example = "25")
        Long customerId,
    @Schema(description = "Identifier of the customer payment.", example = "101") Long paymentId,
    @Schema(description = "Identifier of the invoice receiving the allocation.", example = "201")
        Long invoiceId,
    @Schema(
            description =
                """
                Transaction type.
                ALLOCATION represents an amount allocated to an invoice.
                COMPENSATION represents a reversal of a previous allocation.
                """,
            allowableValues = {"ALLOCATION", "COMPENSATION"},
            example = "ALLOCATION")
        String transactionType,
    @Schema(
            description =
                """
                Identifier of the original transaction being compensated.
                Null for an original ALLOCATION transaction.
                """,
            example = "501",
            nullable = true)
        Long relatedTransactionId,
    @Schema(
            description = "Amount allocated or compensated in the transaction.",
            example = "500.00",
            minimum = "0.01",
            type = "number")
        BigDecimal allocatedAmount,
    @Schema(
            description = "Timestamp when the transaction was created.",
            example = "2026-12-28T15:30:00",
            accessMode = Schema.AccessMode.READ_ONLY)
        LocalDateTime createdAt) {}
