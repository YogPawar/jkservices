package com.jkservice.work.repository;

import com.jkservice.invoice.dto.response.AvailableInvoiceWorkItemResponse;
import com.jkservice.work.entity.WorkEntryItemEntity;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkEntryItemRepository extends JpaRepository<WorkEntryItemEntity, Long> {

  List<WorkEntryItemEntity> findAllByWorkEntryIdAndBusinessIdOrderByLineNumberAsc(
      Long workEntryId, Long businessId);

  Optional<WorkEntryItemEntity> findByIdAndWorkEntryIdAndBusinessId(
      Long id, Long workEntryId, Long businessId);

  @Query(
      """
      SELECT SUM(item.amount)
      FROM WorkEntryItemEntity item
      WHERE item.workEntryId = :workEntryId
        AND item.businessId = :businessId
      """)
  BigDecimal calculateTotalAmount(
      @Param("workEntryId") Long workEntryId, @Param("businessId") Long businessId);

  @Query(
      """
      SELECT
          item.workEntryId AS workEntryId,
          COUNT(item.id) AS itemCount,
          SUM(item.amount) AS totalAmount
      FROM WorkEntryItemEntity item
      WHERE item.businessId = :businessId
        AND item.workEntryId IN :workEntryIds
      GROUP BY item.workEntryId
      """)
  List<WorkEntryItemAggregateProjection> findAggregatesByBusinessIdAndWorkEntryIdIn(
      @Param("businessId") Long businessId, @Param("workEntryIds") Collection<Long> workEntryIds);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT item
      FROM WorkEntryItemEntity item
      WHERE item.id IN :itemIds
        AND item.businessId = :businessId
      ORDER BY item.id
      """)
  List<WorkEntryItemEntity> findAllByIdsAndBusinessIdForUpdate(
      @Param("itemIds") Collection<Long> itemIds, @Param("businessId") Long businessId);

  @Query(
      """
      SELECT new com.jkservice.invoice.dto.response.AvailableInvoiceWorkItemResponse(
          item.id,
          entry.id,
          entry.workDate,
          entry.location,
          CASE
              WHEN item.workSubtype IS NULL OR TRIM(item.workSubtype) = ''
              THEN item.workType
              ELSE CONCAT(item.workType, ' - ', item.workSubtype)
          END,
          item.totalWork,
          item.amount
      )
      FROM WorkEntryItemEntity item
      JOIN WorkEntryEntity entry
          ON entry.id = item.workEntryId
          AND entry.businessId = item.businessId
      WHERE item.businessId = :businessId
        AND entry.farmerId = :farmerId
        AND NOT EXISTS (
            SELECT ii.id
            FROM InvoiceItemEntity ii
            JOIN InvoiceEntity invoice
                ON invoice.id = ii.invoiceId
            WHERE ii.workEntryItemId = item.id
              AND ii.businessId = :businessId
              AND invoice.status <> 'CANCELLED'
        )
      ORDER BY entry.workDate DESC, entry.id DESC, item.lineNumber ASC
      """)
  List<AvailableInvoiceWorkItemResponse> findAvailableInvoiceWorkItems(
      @Param("businessId") Long businessId, @Param("farmerId") Long farmerId);
}
