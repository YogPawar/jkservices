
package com.jkservice.work.service.impl;

import com.jkservice.work.entity.WorkEntryEntity;
import com.jkservice.work.repository.WorkEntrySearchRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class WorkEntrySearchRepositoryImpl implements WorkEntrySearchRepository {

  private final EntityManager entityManager;

  public WorkEntrySearchRepositoryImpl(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Page<WorkEntryEntity> searchBusinessWorkEntries(
          Long businessId,
          String search,
          LocalDate fromDate,
          LocalDate toDate,
          BigDecimal minAmount,
          BigDecimal maxAmount,
          String sortBy,
          Pageable pageable) {

    StringBuilder fromWhere =
            new StringBuilder(
                    """
                    FROM work_entries we
                    LEFT JOIN (
                        SELECT business_id, work_entry_id, SUM(amount) AS total_amount
                        FROM work_entry_items
                        WHERE business_id = :businessId
                        GROUP BY business_id, work_entry_id
                    ) totals
                      ON totals.business_id = we.business_id
                     AND totals.work_entry_id = we.id
                    WHERE we.business_id = :businessId
                    """);

    Map<String, Object> parameters = new HashMap<>();
    parameters.put("businessId", businessId);

    // Farmer name or farmer code search.
    if (StringUtils.hasText(search)) {
      fromWhere.append(
              """
              AND EXISTS (
                  SELECT 1
                  FROM farmers f
                  JOIN customers c
                    ON c.id = f.customer_id
                   AND c.business_id = f.business_id
                  WHERE f.id = we.farmer_id
                    AND f.business_id = we.business_id
                    AND (
                        LOWER(c.name) LIKE :search
                        OR LOWER(f.farmer_code) LIKE :search
                    )
              )
              """);

      parameters.put(
              "search",
              "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
    }

    // Work date range.
    if (fromDate != null) {
      fromWhere.append(" AND we.work_date >= :fromDate");
      parameters.put("fromDate", fromDate);
    }

    if (toDate != null) {
      fromWhere.append(" AND we.work_date <= :toDate");
      parameters.put("toDate", toDate);
    }

    // Work entry total amount range.
    if (minAmount != null) {
      fromWhere.append(" AND COALESCE(totals.total_amount, 0) >= :minAmount");
      parameters.put("minAmount", minAmount);
    }

    if (maxAmount != null) {
      fromWhere.append(" AND COALESCE(totals.total_amount, 0) <= :maxAmount");
      parameters.put("maxAmount", maxAmount);
    }

    // Whitelisted sorting prevents SQL injection through sortBy.
    String normalizedSort =
            sortBy == null || sortBy.isBlank()
                    ? "DATE_DESC"
                    : sortBy.trim().toUpperCase(Locale.ROOT);

    String orderBy =
            switch (normalizedSort) {
              case "DATE_ASC" -> "we.work_date ASC, we.id DESC";
              case "DATE_DESC" -> "we.work_date DESC, we.id DESC";
              case "AMOUNT_ASC" -> "COALESCE(totals.total_amount, 0) ASC, we.id DESC";
              case "AMOUNT_DESC" -> "COALESCE(totals.total_amount, 0) DESC, we.id DESC";
              default ->
                      throw new IllegalArgumentException(
                              "Unsupported work entry sort option: " + normalizedSort);
            };

    // Fetch the current page.
    Query dataQuery =
            entityManager.createNativeQuery(
                    "SELECT we.* " + fromWhere + " ORDER BY " + orderBy,
                    WorkEntryEntity.class);

    // Fetch the total number of matching records.
    Query countQuery =
            entityManager.createNativeQuery("SELECT COUNT(*) " + fromWhere);

    // Apply the same parameters to both queries.
    parameters.forEach(
            (name, value) -> {
              dataQuery.setParameter(name, value);
              countQuery.setParameter(name, value);
            });

    dataQuery.setFirstResult(Math.toIntExact(pageable.getOffset()));
    dataQuery.setMaxResults(pageable.getPageSize());

    @SuppressWarnings("unchecked")
    var entries = (java.util.List<WorkEntryEntity>) dataQuery.getResultList();

    long total = ((Number) countQuery.getSingleResult()).longValue();

    return new PageImpl<>(entries, pageable, total);
  }
}
