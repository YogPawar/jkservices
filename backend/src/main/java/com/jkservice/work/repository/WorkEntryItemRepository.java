
package com.jkservice.work.repository;

import com.jkservice.work.entity.WorkEntryItemEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkEntryItemRepository
        extends JpaRepository<WorkEntryItemEntity, Long> {

    List<WorkEntryItemEntity> findAllByWorkEntryIdAndBusinessIdOrderByLineNumberAsc(
            Long workEntryId, Long businessId);

    Optional<WorkEntryItemEntity> findByIdAndWorkEntryIdAndBusinessId(
            Long id, Long workEntryId, Long businessId);

    @Query("""
      SELECT SUM(item.amount)
      FROM WorkEntryItemEntity item
      WHERE item.workEntryId = :workEntryId
        AND item.businessId = :businessId
      """)
    BigDecimal calculateTotalAmount(
            @Param("workEntryId") Long workEntryId,
            @Param("businessId") Long businessId);
}
