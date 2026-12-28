
package com.jkservice.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "payment_allocations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_allocations_id_payment_invoice_business_customer",
                        columnNames = {
                                "id", "payment_id", "invoice_id", "business_id", "customer_id"
                        }),
                @UniqueConstraint(
                        name = "uk_payment_allocations_business_idempotency",
                        columnNames = {"business_id", "idempotency_key"})
        })
public class PaymentAllocationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "payment_id", nullable = false)
    private Long paymentId;

    @Column(name = "invoice_id", nullable = false)
    private Long invoiceId;

    @Column(name = "transaction_type", length = 20, nullable = false)
    private String transactionType;

    @Column(name = "related_transaction_id")
    private Long relatedTransactionId;

    @Column(
            name = "allocated_amount",
            precision = 14,
            scale = 2,
            nullable = false)
    private BigDecimal allocatedAmount;

    @Column(name = "idempotency_key", length = 100, nullable = false)
    private String idempotencyKey;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "request_hash", length = 64, nullable = false)
    private String requestHash;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false)
    private LocalDateTime createdAt;
}
