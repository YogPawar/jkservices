package com.jkservice.business.mapper;

import static org.junit.jupiter.api.Assertions.*;

import com.jkservice.business.dto.response.BusinessMemberResponse;
import com.jkservice.business.entity.BusinessMemberEntity;
import com.jkservice.business.enums.BusinessMemberRole;
import com.jkservice.business.enums.BusinessMembershipStatus;
import com.jkservice.user.entity.UserEntity;
import org.junit.jupiter.api.Test;

class BusinessMemberMapperTest {

  private final BusinessMemberMapper mapper = new BusinessMemberMapper();

  @Test
  void toResponse_shouldMapAllFields() {
    BusinessMemberEntity entity = createBusinessMember("MANAGER", "ACTIVE");
    UserEntity user = createUser();

    BusinessMemberResponse response = mapper.toResponse(entity, user);

    assertEquals(30L, response.id());
    assertEquals(1L, response.organizationId());
    assertEquals(10L, response.businessId());
    assertEquals(20L, response.organizationMemberId());

    assertEquals("Test User", response.fullName());
    assertEquals("test@example.com", response.email());

    assertEquals(BusinessMemberRole.MANAGER, response.role());
    assertEquals(BusinessMembershipStatus.ACTIVE, response.membershipStatus());
  }

  @Test
  void toResponse_shouldMapSuspendedMembership() {
    BusinessMemberEntity entity = createBusinessMember("VIEWER", "SUSPENDED");
    UserEntity user = createUser();

    BusinessMemberResponse response = mapper.toResponse(entity, user);

    assertEquals(BusinessMemberRole.VIEWER, response.role());
    assertEquals(BusinessMembershipStatus.SUSPENDED, response.membershipStatus());
    assertEquals("Test User", response.fullName());
    assertEquals("test@example.com", response.email());
  }

  private BusinessMemberEntity createBusinessMember(String role, String status) {
    BusinessMemberEntity entity = new BusinessMemberEntity();
    entity.setId(30L);
    entity.setOrganizationId(1L);
    entity.setBusinessId(10L);
    entity.setOrganizationMemberId(20L);
    entity.setRole(role);
    entity.setMembershipStatus(status);
    return entity;
  }

  private UserEntity createUser() {
    UserEntity user = new UserEntity();
    user.setId(5L);
    user.setFullName("Test User");
    user.setEmail("test@example.com");
    return user;
  }
}
