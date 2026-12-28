
package com.jkservice.payment.repository;

import com.jkservice.payment.entity.PaymentReversalEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentReversalRepository
        extends JpaRepository<PaymentReversalEntity, Long> {

    List<PaymentReversalEntity>
    findByPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            Long paymentId, Long businessId, Long customerId);

    Optional<PaymentReversalEntity> findByBusinessIdAndIdempotencyKey(
            Long businessId, String idempotencyKey);

    List<PaymentReversalEntity> findByRelatedTransactionIdAndPaymentIdAndBusinessIdAndCustomerIdOrderByIdAsc(
            Long relatedTransactionId,
            Long paymentId,
            Long businessId,
            Long customerId);
}
