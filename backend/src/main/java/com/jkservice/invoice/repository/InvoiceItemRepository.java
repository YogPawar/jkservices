package com.jkservice.invoice.repository;

import com.jkservice.invoice.entity.InvoiceItemEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InvoiceItemRepository extends JpaRepository<InvoiceItemEntity, Long> {

  List<InvoiceItemEntity> findAllByInvoiceIdOrderByLineNumberAsc(Long invoiceId);

  List<InvoiceItemEntity> findAllByInvoiceIdAndBusinessIdAndCustomerIdOrderByLineNumberAsc(
      Long invoiceId, Long businessId, Long customerId);

  boolean existsByInvoiceIdAndBusinessIdAndCustomerId(
      Long invoiceId, Long businessId, Long customerId);

  @Query(
      """
      SELECT CASE WHEN COUNT(ii) > 0 THEN TRUE ELSE FALSE END
      FROM InvoiceItemEntity ii
      JOIN InvoiceEntity i ON i.id = ii.invoiceId
      WHERE ii.workEntryItemId = :workEntryItemId
        AND ii.businessId = :businessId
        AND i.status <> 'CANCELLED'
      """)
  boolean existsActiveInvoiceForWorkEntryItem(
      @Param("workEntryItemId") Long workEntryItemId, @Param("businessId") Long businessId);

  @Query(
      """
      SELECT ii
      FROM InvoiceItemEntity ii
      WHERE ii.invoiceId = :invoiceId
        AND ii.businessId = :businessId
        AND ii.customerId = :customerId
      ORDER BY ii.lineNumber ASC
      """)
  List<InvoiceItemEntity> findInvoiceItems(
      @Param("invoiceId") Long invoiceId,
      @Param("businessId") Long businessId,
      @Param("customerId") Long customerId);

  @Query(
      """
      SELECT CASE WHEN COUNT(ii) > 0 THEN TRUE ELSE FALSE END
          FROM InvoiceItemEntity ii
          JOIN InvoiceEntity i ON i.id = ii.invoiceId
          WHERE ii.workEntryItemId = :workEntryItemId
            AND ii.businessId = :businessId
            AND ii.invoiceId <> :invoiceId
            AND i.status <> 'CANCELLED'
      """)
  boolean existsActiveInvoiceForWorkEntryItemExcludingInvoice(
      @Param("workEntryItemId") Long workEntryItemId,
      @Param("businessId") Long businessId,
      @Param("invoiceId") Long invoiceId);
}
