package com.jkservice.work.service;

import com.jkservice.work.dto.request.WorkEntryRequest;
import com.jkservice.work.dto.response.WorkEntryResponse;
import com.jkservice.work.dto.response.WorkEntrySummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WorkEntryService {

  WorkEntryResponse createWorkEntry(Long businessId, WorkEntryRequest request);

  Page<WorkEntrySummaryResponse> getFarmerWorkHistory(
      Long businessId, Long farmerId, Pageable pageable);

  WorkEntryResponse getWorkEntry(Long businessId, Long farmerId, Long workEntryId);
}
