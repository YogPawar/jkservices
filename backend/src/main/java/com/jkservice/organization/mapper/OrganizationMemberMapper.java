package com.jkservice.organization.mapper;

import com.jkservice.organization.dto.response.OrganizationMemberResponse;
import com.jkservice.organization.entity.OrganizationMemberEntity;
import com.jkservice.user.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class OrganizationMemberMapper {

  public OrganizationMemberResponse toResponse(OrganizationMemberEntity entity, UserEntity user) {

    return new OrganizationMemberResponse(
        entity.getId(),
        entity.getOrganizationId(),
        entity.getUserId(),
        user.getFullName(),
        user.getEmail(),
        entity.getRole(),
        entity.getMembershipStatus(),
        entity.getJoinedAt(),
        entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}
