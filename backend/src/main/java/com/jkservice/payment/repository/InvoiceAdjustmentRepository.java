
package com.jkservice.payment.repository;

import com.jkservice.payment.entity.InvoiceAdjustmentEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InvoiceAdjustmentRepository
        extends JpaRepository<InvoiceAdjustmentEntity, Long> {

    List<InvoiceAdjustmentEntity>
    findByInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            Long invoiceId, Long businessId, Long customerId);

    Optional<InvoiceAdjustmentEntity> findByBusinessIdAndIdempotencyKey(
            Long businessId, String idempotencyKey);

    List<InvoiceAdjustmentEntity>
    findByRelatedTransactionIdAndInvoiceIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            Long relatedTransactionId,
            Long invoiceId,
            Long businessId,
            Long customerId);
}
