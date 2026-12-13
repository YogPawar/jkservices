package com.jkservice.business.service;

import com.jkservice.authentication.dto.response.EffectiveOrganizationAccessResponse;
import java.util.List;
import java.util.Set;

public interface BusinessAccessService {

  Long getCurrentUserId();

  List<EffectiveOrganizationAccessResponse> getCurrentUserAccess();

  void requireOrganizationAdmin(Long organizationId);

  Set<Long> getAccessibleBusinessIds(Long organizationId);

  void requireBusinessReadAccess(Long organizationId, Long businessId);

  void requireBusinessWriteAccess(Long organizationId, Long businessId);

  void requireBusinessAdminAccess(Long organizationId, Long businessId);

  void requireBusinessReadAccess(Long businessId);

  void requireBusinessWriteAccess(Long businessId);
}
