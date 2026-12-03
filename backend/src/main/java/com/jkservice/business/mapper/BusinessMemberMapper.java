package com.jkservice.business.mapper;

import com.jkservice.business.dto.response.BusinessMemberResponse;
import com.jkservice.business.entity.BusinessMemberEntity;
import com.jkservice.business.enums.BusinessMemberRole;
import com.jkservice.business.enums.BusinessMembershipStatus;
import com.jkservice.user.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BusinessMemberMapper {

  public BusinessMemberResponse toResponse(BusinessMemberEntity entity, UserEntity user) {

    return new BusinessMemberResponse(
        entity.getId(),
        entity.getOrganizationId(),
        entity.getBusinessId(),
        entity.getOrganizationMemberId(),
        user.getFullName(),
        user.getEmail(),
        BusinessMemberRole.valueOf(entity.getRole()),
        BusinessMembershipStatus.valueOf(entity.getMembershipStatus()),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}
