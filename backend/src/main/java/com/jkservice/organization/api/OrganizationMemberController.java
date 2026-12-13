package com.jkservice.organization.api;

import com.jkservice.common.response.ApiResponse;
import com.jkservice.organization.dto.request.CreateOrganizationMemberRequest;
import com.jkservice.organization.dto.request.UpdateOrganizationMemberRequest;
import com.jkservice.organization.dto.response.OrganizationMemberResponse;
import com.jkservice.organization.service.OrganizationMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/organizations/{organizationId}/members")
@Tag(
    name = "Organization Members",
    description =
        """
        Manage organization-level memberships.

        OrganizationMember defines a user's relationship with an organization.
        Each member has an organization role and membership status.

        Organization roles:
        - OWNER: Organization ownership and administration.
        - ADMIN: Organization administration.
        - MEMBER: Standard organization membership.

        Business-specific access is managed separately through BusinessMember.
        """)
public class OrganizationMemberController {

  private final OrganizationMemberService memberService;

  @PostMapping
  @Operation(
      summary = "Add a member to an organization",
      description =
          """
          Adds an existing active application user to an organization.

          A user can belong to multiple organizations, but duplicate
          memberships within the same organization are not allowed.

          The assigned organization role determines organization-level
          responsibilities. Business access is assigned separately.
          """)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "Organization member created successfully",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = ApiResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request or inactive user",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Organization or user not found",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "409",
        description = "User is already a member of this organization",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class)))
  })
  public ResponseEntity<ApiResponse<OrganizationMemberResponse>> addMember(
      @Parameter(description = "Unique organization identifier", example = "1", required = true)
          @PathVariable
          Long organizationId,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              description = "Existing application user and organization role to assign",
              required = true,
              content =
                  @Content(
                      schema = @Schema(implementation = CreateOrganizationMemberRequest.class),
                      examples =
                          @ExampleObject(
                              value =
                                  """
                                  {
                                    "userId": 69,
                                    "role": "ADMIN"
                                  }
                                  """)))
          @Valid
          @RequestBody
          CreateOrganizationMemberRequest request) {

    OrganizationMemberResponse response = memberService.addMember(organizationId, request);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("Organization member added successfully", response));
  }

  @GetMapping
  @Operation(
      summary = "List organization members",
      description =
          """
          Retrieves all memberships belonging to the specified organization.

          Each membership contains the organization member identifier,
          user information, assigned organization role, membership status
          and relevant timestamps.

          Use this endpoint to demonstrate organization team management.
          """)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Organization members retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Organization not found",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class)))
  })
  public ResponseEntity<ApiResponse<List<OrganizationMemberResponse>>> getMembers(
      @Parameter(description = "Unique organization identifier", example = "1", required = true)
          @PathVariable
          Long organizationId) {

    List<OrganizationMemberResponse> members = memberService.getMembers(organizationId);

    return ResponseEntity.ok(
        ApiResponse.success("Organization members retrieved successfully", members));
  }

  @GetMapping("/{memberId}")
  @Operation(
      summary = "Get organization member by ID",
      description =
          """
          Retrieves an individual organization membership.

          The membership ID must belong to the organization specified
          in the request path.
          """)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Organization member retrieved successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Organization or organization member not found",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class)))
  })
  public ResponseEntity<ApiResponse<OrganizationMemberResponse>> getMember(
      @Parameter(description = "Unique organization identifier", example = "1", required = true)
          @PathVariable
          Long organizationId,
      @Parameter(
              description = "Unique organization membership identifier",
              example = "10",
              required = true)
          @PathVariable
          Long memberId) {

    OrganizationMemberResponse response = memberService.getMember(organizationId, memberId);

    return ResponseEntity.ok(
        ApiResponse.success("Organization member retrieved successfully", response));
  }

  @PutMapping("/{memberId}")
  @Operation(
      summary = "Update organization member",
      description =
          """
          Updates an organization member's role and membership status.

          Supported roles:
          - OWNER
          - ADMIN
          - MEMBER

          Supported membership statuses:
          - ACTIVE
          - INVITED
          - SUSPENDED

          Business-specific permissions remain independently managed.

          Business rule: The last active organization OWNER cannot
          be demoted or suspended.
          """)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Organization member updated successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid request or last active owner protection triggered",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Organization or organization member not found",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class)))
  })
  public ResponseEntity<ApiResponse<OrganizationMemberResponse>> updateMember(
      @Parameter(description = "Unique organization identifier", example = "1", required = true)
          @PathVariable
          Long organizationId,
      @Parameter(
              description = "Unique organization membership identifier",
              example = "10",
              required = true)
          @PathVariable
          Long memberId,
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              description = "Updated organization role and membership status",
              required = true,
              content =
                  @Content(
                      schema = @Schema(implementation = UpdateOrganizationMemberRequest.class),
                      examples =
                          @ExampleObject(
                              value =
                                  """
                                  {
                                    "role": "ADMIN",
                                    "membershipStatus": "ACTIVE"
                                  }
                                  """)))
          @Valid
          @RequestBody
          UpdateOrganizationMemberRequest request) {

    OrganizationMemberResponse response =
        memberService.updateMember(organizationId, memberId, request);

    return ResponseEntity.ok(
        ApiResponse.success("Organization member updated successfully", response));
  }

  @DeleteMapping("/{memberId}")
  @Operation(
      summary = "Remove organization member",
      description =
          """
          Permanently removes an organization membership.

          Removing the membership also revokes business assignments
          associated with that organization membership.

          The application user account itself is not deleted.

          Business rule: The last active organization OWNER cannot
          be removed.
          """)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "200",
        description = "Organization member removed successfully"),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Last active organization owner cannot be removed",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "404",
        description = "Organization or organization member not found",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class)))
  })
  public ResponseEntity<ApiResponse<Void>> removeMember(
      @Parameter(description = "Unique organization identifier", example = "1", required = true)
          @PathVariable
          Long organizationId,
      @Parameter(
              description = "Unique organization membership identifier",
              example = "10",
              required = true)
          @PathVariable
          Long memberId) {

    memberService.removeMember(organizationId, memberId);

    return ResponseEntity.ok(ApiResponse.success("Organization member removed successfully"));
  }
}
