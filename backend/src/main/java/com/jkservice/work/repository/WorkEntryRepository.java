package com.jkservice.work.repository;

import com.jkservice.work.entity.WorkEntryEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkEntryRepository
    extends JpaRepository<WorkEntryEntity, Long>, WorkEntrySearchRepository {

  Page<WorkEntryEntity> findAllByBusinessIdAndFarmerIdOrderByWorkDateDescIdDesc(
      Long businessId, Long farmerId, Pageable pageable);

  Page<WorkEntryEntity> findAllByBusinessIdOrderByWorkDateDescIdDesc(
      Long businessId, Pageable pageable);

  @Query(
      value =
          """
          SELECT we.*
          FROM work_entries we

          LEFT JOIN (
              SELECT
                  business_id,
                  work_entry_id,
                  SUM(amount) AS total_amount
              FROM work_entry_items
              GROUP BY business_id, work_entry_id
          ) totals
              ON totals.business_id = we.business_id
              AND totals.work_entry_id = we.id

          WHERE we.business_id = :businessId

            AND (
                :search IS NULL
                OR EXISTS (
                    SELECT 1
                    FROM farmers f
                    JOIN customers c
                      ON c.id = f.customer_id
                     AND c.business_id = f.business_id
                    WHERE f.id = we.farmer_id
                      AND f.business_id = we.business_id
                      AND (
                          LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(f.farmer_code) LIKE LOWER(CONCAT('%', :search, '%'))
                      )
                )
            )

            AND (
                :fromDate IS NULL
                OR we.work_date >= :fromDate
            )

            AND (
                :toDate IS NULL
                OR we.work_date <= :toDate
            )

            AND (
                :minAmount IS NULL
                OR COALESCE(totals.total_amount, 0) >= :minAmount
            )

            AND (
                :maxAmount IS NULL
                OR COALESCE(totals.total_amount, 0) <= :maxAmount
            )

          ORDER BY
              CASE WHEN :sortBy = 'DATE_ASC'
                  THEN we.work_date END ASC,

              CASE WHEN :sortBy = 'DATE_DESC'
                  THEN we.work_date END DESC,

              CASE WHEN :sortBy = 'AMOUNT_ASC'
                  THEN COALESCE(totals.total_amount, 0) END ASC,

              CASE WHEN :sortBy = 'AMOUNT_DESC'
                  THEN COALESCE(totals.total_amount, 0) END DESC,

              we.id DESC
          """,
      countQuery =
          """
          SELECT COUNT(*)
          FROM work_entries we

          LEFT JOIN (
              SELECT
                  business_id,
                  work_entry_id,
                  SUM(amount) AS total_amount
              FROM work_entry_items
              GROUP BY business_id, work_entry_id
          ) totals
              ON totals.business_id = we.business_id
              AND totals.work_entry_id = we.id

          WHERE we.business_id = :businessId

            AND (
                :search IS NULL
                OR EXISTS (
                    SELECT 1
                    FROM farmers f
                    JOIN customers c
                      ON c.id = f.customer_id
                     AND c.business_id = f.business_id
                    WHERE f.id = we.farmer_id
                      AND f.business_id = we.business_id
                      AND (
                          LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                          OR LOWER(f.farmer_code) LIKE LOWER(CONCAT('%', :search, '%'))
                      )
                )
            )

            AND (:fromDate IS NULL OR we.work_date >= :fromDate)
            AND (:toDate IS NULL OR we.work_date <= :toDate)

            AND (
                :minAmount IS NULL
                OR COALESCE(totals.total_amount, 0) >= :minAmount
            )

            AND (
                :maxAmount IS NULL
                OR COALESCE(totals.total_amount, 0) <= :maxAmount
            )
          """,
      nativeQuery = true)
  Page<WorkEntryEntity> searchBusinessWorkEntries(
      @Param("businessId") Long businessId,
      @Param("search") String search,
      @Param("fromDate") LocalDate fromDate,
      @Param("toDate") LocalDate toDate,
      @Param("minAmount") BigDecimal minAmount,
      @Param("maxAmount") BigDecimal maxAmount,
      @Param("sortBy") String sortBy,
      Pageable pageable);

  Optional<WorkEntryEntity> findByIdAndBusinessIdAndFarmerId(
      Long id, Long businessId, Long farmerId);

  Optional<WorkEntryEntity> findByIdAndBusinessId(Long id, Long businessId);
}
