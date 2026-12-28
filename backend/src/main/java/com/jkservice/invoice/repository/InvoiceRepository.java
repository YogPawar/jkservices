package com.jkservice.invoice.repository;

import com.jkservice.invoice.entity.InvoiceEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InvoiceRepository extends JpaRepository<InvoiceEntity, Long> {

  Optional<InvoiceEntity> findByIdAndBusinessId(Long id, Long businessId);

  Optional<InvoiceEntity> findByIdAndBusinessIdAndCustomerId(
      Long id, Long businessId, Long customerId);

  Optional<InvoiceEntity> findByBusinessIdAndInvoiceNumber(Long businessId, String invoiceNumber);

  boolean existsByBusinessIdAndInvoiceNumber(Long businessId, String invoiceNumber);

  Page<InvoiceEntity> findAllByBusinessId(Long businessId, Pageable pageable);

  Page<InvoiceEntity> findAllByBusinessIdAndCustomerId(
      Long businessId, Long customerId, Pageable pageable);

  Page<InvoiceEntity> findAllByBusinessIdAndStatus(
      Long businessId, String status, Pageable pageable);

  Page<InvoiceEntity> findAllByBusinessIdAndCustomerIdAndStatus(
      Long businessId, Long customerId, String status, Pageable pageable);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT i
      FROM InvoiceEntity i
      WHERE i.id = :invoiceId
        AND i.businessId = :businessId
        AND i.customerId = :customerId
      """)
  Optional<InvoiceEntity> findByIdAndBusinessIdAndCustomerIdForUpdate(
      @Param("invoiceId") Long invoiceId,
      @Param("businessId") Long businessId,
      @Param("customerId") Long customerId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT i
      FROM InvoiceEntity i
      WHERE i.id = :invoiceId
        AND i.businessId = :businessId
      """)
  Optional<InvoiceEntity> findByIdAndBusinessIdForUpdate(
      @Param("invoiceId") Long invoiceId, @Param("businessId") Long businessId);
}
