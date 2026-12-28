package com.jkservice.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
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
    name = "invoice_adjustments",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_invoice_adjustments_id_invoice_business_customer_type",
          columnNames = {"id", "invoice_id", "business_id", "customer_id", "adjustment_type"}),
      @UniqueConstraint(
          name = "uk_invoice_adjustments_business_idempotency",
          columnNames = {"business_id", "idempotency_key"})
    })
public class InvoiceAdjustmentEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "business_id", nullable = false)
  private Long businessId;

  @Column(name = "customer_id", nullable = false)
  private Long customerId;

  @Column(name = "invoice_id", nullable = false)
  private Long invoiceId;

  @Column(name = "transaction_type", length = 20, nullable = false)
  private String transactionType;

  @Column(name = "adjustment_type", length = 30, nullable = false)
  private String adjustmentType;

  @Column(name = "related_transaction_id")
  private Long relatedTransactionId;

  @Column(name = "adjustment_date", nullable = false)
  private LocalDate adjustmentDate;

  @Column(name = "amount", precision = 14, scale = 2, nullable = false)
  private BigDecimal amount;

  @Column(name = "reason", length = 1000, nullable = false)
  private String reason;

  @Column(name = "idempotency_key", length = 100, nullable = false)
  private String idempotencyKey;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "request_hash", length = 64, nullable = false)
  private String requestHash;

  @Column(name = "created_by", nullable = false)
  private Long createdBy;

  @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
  private LocalDateTime createdAt;
}
