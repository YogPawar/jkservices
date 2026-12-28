
package com.jkservice.invoice.entity;

import jakarta.persistence.*;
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
        name = "invoices",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_invoice_number",
                        columnNames = {"business_id", "invoice_number"}),
                @UniqueConstraint(
                        name = "uk_invoice_id_business_customer",
                        columnNames = {"id", "business_id", "customer_id"})
        },
        indexes = {
                @Index(name = "idx_invoices_business_date", columnList = "business_id, invoice_date"),
                @Index(
                        name = "idx_invoices_customer_business_date",
                        columnList = "customer_id, business_id, invoice_date"),
                @Index(name = "idx_invoices_business_status", columnList = "business_id, status"),
                @Index(name = "idx_invoices_due_date", columnList = "business_id, due_date, status"),
                @Index(name = "idx_invoices_creator", columnList = "created_by")
        })
public class InvoiceEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "business_id", nullable = false)
  private Long businessId;

  @Column(name = "customer_id", nullable = false)
  private Long customerId;

  @Column(name = "invoice_number", nullable = false, length = 50)
  private String invoiceNumber;

  @Column(name = "invoice_date", nullable = false)
  private LocalDate invoiceDate;

  @Column(name = "due_date")
  private LocalDate dueDate;

  @Column(name = "billing_period_start")
  private LocalDate billingPeriodStart;

  @Column(name = "billing_period_end")
  private LocalDate billingPeriodEnd;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "currency_code", nullable = false, length = 3)
  private String currencyCode = "INR";

  @Column(name = "subtotal_amount", precision = 14, scale = 2, nullable = false)
  private BigDecimal subtotalAmount;

  @Column(name = "discount_amount", precision = 14, scale = 2, nullable = false)
  private BigDecimal discountAmount;

  @Column(name = "adjustment_amount", precision = 14, scale = 2, nullable = false)
  private BigDecimal adjustmentAmount;

  @Column(name = "tax_label", length = 100)
  private String taxLabel;

  @Column(name = "tax_amount", precision = 14, scale = 2, nullable = false)
  private BigDecimal taxAmount;

  @Column(name = "total_amount", precision = 14, scale = 2, nullable = false)
  private BigDecimal totalAmount;

  @Column(name = "status", nullable = false, length = 30)
  private String status = "DRAFT";

  @Column(name = "notes", columnDefinition = "TEXT")
  private String notes;

  @Column(name = "terms", columnDefinition = "TEXT")
  private String terms;

  @Column(name = "business_name_snapshot", length = 150)
  private String businessNameSnapshot;

  @Column(name = "business_address_snapshot", columnDefinition = "TEXT")
  private String businessAddressSnapshot;

  @Column(name = "business_phone_snapshot", length = 20)
  private String businessPhoneSnapshot;

  @Column(name = "business_email_snapshot", length = 255)
  private String businessEmailSnapshot;

  @Column(name = "customer_name_snapshot", length = 150)
  private String customerNameSnapshot;

  @Column(name = "customer_address_snapshot", columnDefinition = "TEXT")
  private String customerAddressSnapshot;

  @Column(name = "customer_phone_snapshot", length = 20)
  private String customerPhoneSnapshot;

  @Column(name = "issued_at")
  private LocalDateTime issuedAt;

  @Column(name = "created_by", nullable = false)
  private Long createdBy;

  @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
  private LocalDateTime updatedAt;

  @Column(name = "cancelled_at")
  private LocalDateTime cancelledAt;

  @Column(name = "cancelled_by")
  private Long cancelledBy;

  @Column(name = "cancellation_reason", length = 1000)
  private String cancellationReason;
}
