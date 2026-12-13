package com.jkservice.registration.api;

import com.jkservice.organization.dto.request.CreateOrganizationRequest;
import com.jkservice.organization.dto.request.JoinOrganizationRequest;
import com.jkservice.registration.application.RegistrationService;
import com.jkservice.registration.dto.response.RegistrationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/registration")
@Tag(
    name = "Registration",
    description =
        """
        APIs for organization registration and organization membership onboarding.

        These endpoints support:
        - Registering a new organization with its initial owner.
        - Joining an existing organization through the registration workflow.

        Registration creates organization membership records.
        Business-specific access is managed separately.
        """)
public class RegistrationController {

  private final RegistrationService service;

  public RegistrationController(RegistrationService service) {
    this.service = service;
  }

  @PostMapping("/register-organization")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      summary = "Register a new organization",
      description =
          """
          Creates a new organization and registers its initial owner.

          This workflow is intended for organization onboarding.
          The registration service handles organization creation
          and the associated initial membership setup.

          Returns registration details after successful creation.
          """)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "Organization registered successfully",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = RegistrationResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid registration request",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "409",
        description = "Organization or user already exists",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class)))
  })
  public RegistrationResponse registerOrganization(
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              description = "Organization and initial owner registration details",
              required = true,
              content =
                  @Content(
                      schema = @Schema(implementation = CreateOrganizationRequest.class),
                      examples =
                          @ExampleObject(
                              value =
                                  """
                                  {
                                    "organizationName": "Green Valley Group",
                                    "fullName": "Amit Patil",
                                    "email": "amit@example.com",
                                    "password": "SecurePassword123!"
                                  }
                                  """)))
          @Valid
          @RequestBody
          CreateOrganizationRequest request) {
    return service.registerOrganization(request);
  }

  @PostMapping("/join-organization")
  @ResponseStatus(HttpStatus.CREATED)
  @Operation(
      summary = "Join an existing organization",
      description =
          """
          Registers an existing application user as a member of an
          existing organization through the registration workflow.

          The registration service validates the supplied organization
          and user details and creates the appropriate membership.

          Returns registration details after successful completion.
          """)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "201",
        description = "Organization membership created successfully",
        content =
            @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = RegistrationResponse.class))),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "400",
        description = "Invalid join request",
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
        description = "User is already a member or registration conflicts with existing data",
        content =
            @Content(
                schema = @Schema(implementation = org.springframework.http.ProblemDetail.class)))
  })
  public RegistrationResponse joinOrganization(
      @io.swagger.v3.oas.annotations.parameters.RequestBody(
              description = "Details required to join an existing organization",
              required = true,
              content =
                  @Content(
                      schema = @Schema(implementation = JoinOrganizationRequest.class),
                      examples =
                          @ExampleObject(
                              value =
                                  """
                                  {
                                    "organizationId": 1,
                                    "userId": 69
                                  }
                                  """)))
          @Valid
          @RequestBody
          JoinOrganizationRequest request) {
    return service.joinOrganization(request);
  }
}
