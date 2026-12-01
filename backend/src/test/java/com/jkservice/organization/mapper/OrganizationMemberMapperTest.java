package com.jkservice.organization.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.jkservice.organization.dto.response.OrganizationMemberResponse;
import com.jkservice.organization.entity.OrganizationMemberEntity;
import com.jkservice.organization.enums.OrganizationMembershipStatus;
import com.jkservice.organization.enums.OrganizationRole;
import com.jkservice.user.entity.UserEntity;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OrganizationMemberMapperTest {

  private OrganizationMemberMapper mapper;

  @BeforeEach
  void setUp() {
    mapper = new OrganizationMemberMapper();
  }

  @Test
  void toResponse_shouldMapAllFields() {
    Instant now = Instant.parse("2026-11-27T10:30:00Z");

    OrganizationMemberEntity entity = new OrganizationMemberEntity();
    entity.setId(101L);
    entity.setOrganizationId(1L);
    entity.setUserId(12L);
    entity.setRole(OrganizationRole.MEMBER);
    entity.setMembershipStatus(OrganizationMembershipStatus.ACTIVE);
    entity.setJoinedAt(now);
    entity.setCreatedAt(now);
    entity.setUpdatedAt(now);

    UserEntity user = new UserEntity("Test User", "test@example.com", "password-hash");
    user.setId(12L);

    OrganizationMemberResponse response = mapper.toResponse(entity, user);

    assertThat(response).isNotNull();

    // Membership fields
    assertThat(response.id()).isEqualTo(101L);
    assertThat(response.organizationId()).isEqualTo(1L);
    assertThat(response.userId()).isEqualTo(12L);
    assertThat(response.role()).isEqualTo(OrganizationRole.MEMBER);
    assertThat(response.membershipStatus()).isEqualTo(OrganizationMembershipStatus.ACTIVE);

    // User identity fields
    assertThat(response.fullName()).isEqualTo("Test User");
    assertThat(response.email()).isEqualTo("test@example.com");

    // Timestamps
    assertThat(response.joinedAt()).isEqualTo(now);
    assertThat(response.createdAt()).isEqualTo(now);
    assertThat(response.updatedAt()).isEqualTo(now);
  }

  @Test
  void toResponse_shouldMapIdentityFieldsIndependentlyOfMembershipFields() {
    OrganizationMemberEntity entity = new OrganizationMemberEntity();
    entity.setId(102L);
    entity.setOrganizationId(5L);
    entity.setUserId(25L);
    entity.setRole(OrganizationRole.ADMIN);
    entity.setMembershipStatus(OrganizationMembershipStatus.INVITED);

    UserEntity user = new UserEntity("Jane Doe", "jane@example.com", "password-hash");
    user.setId(25L);

    OrganizationMemberResponse response = mapper.toResponse(entity, user);

    assertThat(response.userId()).isEqualTo(25L);
    assertThat(response.fullName()).isEqualTo("Jane Doe");
    assertThat(response.email()).isEqualTo("jane@example.com");
    assertThat(response.role()).isEqualTo(OrganizationRole.ADMIN);
    assertThat(response.membershipStatus()).isEqualTo(OrganizationMembershipStatus.INVITED);
  }
}
