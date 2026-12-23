package com.jkservice.work.service;

import com.jkservice.work.dto.request.WorkEntryRequest;
import com.jkservice.work.dto.response.WorkEntryResponse;
import com.jkservice.work.dto.response.WorkEntrySummaryResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WorkEntryService {

  WorkEntryResponse createWorkEntry(Long businessId, WorkEntryRequest request);

  Page<WorkEntrySummaryResponse> getBusinessWorkEntries(Long businessId, Pageable pageable);

  Page<WorkEntrySummaryResponse> getFarmerWorkHistory(
      Long businessId, Long farmerId, Pageable pageable);

  WorkEntryResponse getWorkEntry(Long businessId, Long farmerId, Long workEntryId);

  Page<WorkEntrySummaryResponse> searchBusinessWorkEntries(
      Long businessId,
      String search,
      LocalDate fromDate,
      LocalDate toDate,
      BigDecimal minAmount,
      BigDecimal maxAmount,
      String sortBy,
      Pageable pageable);
}
