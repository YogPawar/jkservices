package com.jkservice.authentication.service;

import com.jkservice.authentication.dto.response.EffectiveBusinessAccessResponse;
import com.jkservice.authentication.dto.response.EffectiveOrganizationAccessResponse;
import com.jkservice.business.entity.BusinessEntity;
import com.jkservice.business.entity.BusinessMemberEntity;
import com.jkservice.business.enums.BusinessMemberRole;
import com.jkservice.business.enums.BusinessMembershipStatus;
import com.jkservice.business.repository.BusinessMemberRepository;
import com.jkservice.business.repository.BusinessRepository;
import com.jkservice.organization.entity.OrganizationMemberEntity;
import com.jkservice.organization.repository.OrganizationMemberRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EffectiveAccessService {

  private static final String ORGANIZATION_OWNER = "OWNER";
  private static final String ORGANIZATION_ADMIN = "ADMIN";
  private static final String ORGANIZATION_MEMBER = "MEMBER";

  private static final String ACCESS_SOURCE_ORGANIZATION = "ORGANIZATION";
  private static final String ACCESS_SOURCE_BUSINESS = "BUSINESS";

  private final OrganizationMemberRepository organizationMemberRepository;
  private final BusinessMemberRepository businessMemberRepository;
  private final BusinessRepository businessRepository;

  @Transactional(readOnly = true)
  public List<EffectiveOrganizationAccessResponse> resolveAccess(Long userId) {

    List<OrganizationMemberEntity> activeOrganizationMemberships =
        organizationMemberRepository.findAllByUserIdAndMembershipStatus(
            userId, com.jkservice.organization.enums.OrganizationMembershipStatus.ACTIVE);

    if (activeOrganizationMemberships.isEmpty()) {
      return List.of();
    }

    List<Long> organizationIds =
        activeOrganizationMemberships.stream()
            .map(OrganizationMemberEntity::getOrganizationId)
            .distinct()
            .toList();

    List<Long> organizationMemberIds =
        activeOrganizationMemberships.stream().map(OrganizationMemberEntity::getId).toList();

    List<BusinessEntity> activeBusinesses =
        businessRepository.findAllByOrganizationIdInAndActiveTrue(organizationIds);

    List<BusinessMemberEntity> activeBusinessMemberships =
        businessMemberRepository.findAllByOrganizationMemberIdInAndMembershipStatus(
            organizationMemberIds, BusinessMembershipStatus.ACTIVE.name());

    Map<Long, List<BusinessMemberEntity>> assignmentsByOrganizationMember =
        activeBusinessMemberships.stream()
            .collect(Collectors.groupingBy(BusinessMemberEntity::getOrganizationMemberId));

    Map<Long, List<BusinessEntity>> businessesByOrganization =
        activeBusinesses.stream()
            .collect(
                Collectors.groupingBy(
                    BusinessEntity::getOrganizationId, LinkedHashMap::new, Collectors.toList()));

    Map<Long, OrganizationMemberEntity> membershipsByOrganization =
        activeOrganizationMemberships.stream()
            .collect(
                Collectors.toMap(
                    OrganizationMemberEntity::getOrganizationId, membership -> membership));

    List<EffectiveOrganizationAccessResponse> result = new ArrayList<>();

    for (OrganizationMemberEntity organizationMembership : activeOrganizationMemberships) {

      String organizationRole = organizationMembership.getRole().name();

      boolean accessAllBusinesses =
          ORGANIZATION_OWNER.equals(organizationRole)
              || ORGANIZATION_ADMIN.equals(organizationRole);

      List<BusinessEntity> organizationBusinesses =
          businessesByOrganization.getOrDefault(
              organizationMembership.getOrganizationId(), List.of());

      List<EffectiveBusinessAccessResponse> effectiveBusinesses;

      if (accessAllBusinesses) {
        effectiveBusinesses =
            organizationBusinesses.stream()
                .sorted(Comparator.comparing(BusinessEntity::getId))
                .map(business -> toBusinessResponse(business, null, ACCESS_SOURCE_ORGANIZATION))
                .toList();

      } else if (ORGANIZATION_MEMBER.equals(organizationRole)) {

        List<BusinessMemberEntity> assignments =
            assignmentsByOrganizationMember.getOrDefault(organizationMembership.getId(), List.of());

        Map<Long, BusinessMemberEntity> assignmentsByBusiness =
            assignments.stream()
                .filter(assignment -> isValidBusinessRole(assignment.getRole()))
                .collect(
                    Collectors.toMap(
                        BusinessMemberEntity::getBusinessId,
                        assignment -> assignment,
                        (first, second) -> first));

        effectiveBusinesses =
            organizationBusinesses.stream()
                .filter(business -> assignmentsByBusiness.containsKey(business.getId()))
                .sorted(Comparator.comparing(BusinessEntity::getId))
                .map(business -> {
                  BusinessMemberEntity assignment = assignmentsByBusiness.get(business.getId());

                  return toBusinessResponse(business, assignment.getRole(), ACCESS_SOURCE_BUSINESS);
                })
                .toList();

      } else {
        // Unknown organization roles must never grant access.
        effectiveBusinesses = List.of();
        accessAllBusinesses = false;
      }

      result.add(
          new EffectiveOrganizationAccessResponse(
              organizationMembership.getOrganizationId(),
              organizationRole,
              accessAllBusinesses,
              effectiveBusinesses));
    }

    return List.copyOf(result);
  }

  private boolean isValidBusinessRole(String role) {
    if (role == null || role.isBlank()) {
      return false;
    }

    try {
      BusinessMemberRole.valueOf(role);
      return true;
    } catch (IllegalArgumentException exception) {
      return false;
    }
  }

  private EffectiveBusinessAccessResponse toBusinessResponse(
      BusinessEntity business, String businessRole, String accessSource) {
    return new EffectiveBusinessAccessResponse(
        business.getId(),
        business.getBusinessName(),
        business.getBusinessType(),
        business.getBusinessCode(),
        businessRole,
        accessSource);
  }
}
