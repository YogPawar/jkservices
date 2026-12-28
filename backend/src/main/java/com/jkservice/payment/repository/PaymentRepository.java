package com.jkservice.payment.repository;

import com.jkservice.payment.entity.PaymentEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {

  Optional<PaymentEntity> findByIdAndBusinessId(Long id, Long businessId);

  Optional<PaymentEntity> findByIdAndBusinessIdAndCustomerId(
      Long id, Long businessId, Long customerId);

  Optional<PaymentEntity> findByBusinessIdAndIdempotencyKey(Long businessId, String idempotencyKey);

  Page<PaymentEntity> findByBusinessIdAndCustomerId(
      Long businessId, Long customerId, Pageable pageable);

  List<PaymentEntity> findByBusinessIdAndCustomerIdOrderByPaymentDateDesc(
      Long businessId, Long customerId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT p
      FROM PaymentEntity p
      WHERE p.id = :paymentId
        AND p.businessId = :businessId
        AND p.customerId = :customerId
      """)
  Optional<PaymentEntity> findByIdAndBusinessIdAndCustomerIdForUpdate(
      @Param("paymentId") Long paymentId,
      @Param("businessId") Long businessId,
      @Param("customerId") Long customerId);
}
