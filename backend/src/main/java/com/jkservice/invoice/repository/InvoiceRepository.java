package com.jkservice.invoice.repository;

import com.jkservice.invoice.entity.InvoiceEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
