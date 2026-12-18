package com.jkservice.work.service;

import com.jkservice.work.dto.request.WorkSubtypeRequest;
import com.jkservice.work.dto.request.WorkTypeRequest;
import com.jkservice.work.dto.response.WorkSubtypeResponse;
import com.jkservice.work.dto.response.WorkTypeResponse;
import java.util.List;

public interface WorkCatalogService {

  List<WorkTypeResponse> getWorkTypes(Long businessId);

  List<WorkSubtypeResponse> getWorkSubtypes(Long businessId, Long workTypeId);

  WorkTypeResponse createWorkType(Long businessId, WorkTypeRequest request);

  WorkTypeResponse updateWorkType(Long businessId, Long workTypeId, WorkTypeRequest request);

  void deactivateWorkType(Long businessId, Long workTypeId);

  WorkSubtypeResponse createWorkSubtype(
      Long businessId, Long workTypeId, WorkSubtypeRequest request);

  WorkSubtypeResponse updateWorkSubtype(
      Long businessId, Long workTypeId, Long workSubtypeId, WorkSubtypeRequest request);

  void deactivateWorkSubtype(Long businessId, Long workTypeId, Long workSubtypeId);
}
