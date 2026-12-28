
package com.jkservice.payment.repository;

import com.jkservice.payment.entity.PaymentAllocationEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentAllocationRepository
        extends JpaRepository<PaymentAllocationEntity, Long> {

    List<PaymentAllocationEntity> findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            Long paymentId, Long businessId, Long customerId);

    List<PaymentAllocationEntity> findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            Long invoiceId, Long businessId, Long customerId);

    Optional<PaymentAllocationEntity> findByBusinessIdAndIdempotencyKey(
            Long businessId, String idempotencyKey);

    @Query("""
      SELECT COALESCE(SUM(
          CASE
              WHEN a.transactionType = 'ALLOCATION' THEN a.allocatedAmount
              ELSE -a.allocatedAmount
          END
      ), 0)
      FROM PaymentAllocationEntity a
      WHERE a.paymentId = :paymentId
        AND a.businessId = :businessId
        AND a.customerId = :customerId
      """)
    java.math.BigDecimal calculateNetAllocatedAmountForPayment(
            @Param("paymentId") Long paymentId,
            @Param("businessId") Long businessId,
            @Param("customerId") Long customerId);

    @Query("""
      SELECT COALESCE(SUM(
          CASE
              WHEN a.transactionType = 'ALLOCATION' THEN a.allocatedAmount
              ELSE -a.allocatedAmount
          END
      ), 0)
      FROM PaymentAllocationEntity a
      WHERE a.invoiceId = :invoiceId
        AND a.businessId = :businessId
        AND a.customerId = :customerId
      """)
    java.math.BigDecimal calculateNetAllocatedAmountForInvoice(
            @Param("invoiceId") Long invoiceId,
            @Param("businessId") Long businessId,
            @Param("customerId") Long customerId);
}
