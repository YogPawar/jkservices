package com.jkservice.work.repository;

import com.jkservice.work.entity.WorkEntryEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WorkEntrySearchRepository {

  Page<WorkEntryEntity> searchBusinessWorkEntries(
      Long businessId,
      String search,
      LocalDate fromDate,
      LocalDate toDate,
      BigDecimal minAmount,
      BigDecimal maxAmount,
      String sortBy,
      Pageable pageable);
}
