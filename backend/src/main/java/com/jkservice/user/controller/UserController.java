package com.jkservice.user.controller;

import com.jkservice.user.dto.request.CreateUserRequest;
import com.jkservice.user.dto.request.UpdateUserRequest;
import com.jkservice.user.dto.request.UpdateUserStatusRequest;
import com.jkservice.user.dto.response.UserResponse;
import com.jkservice.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/users")
@Tag(
    name = "User Management",
    description = "Create, view, update and manage JKServices platform users.")
public class UserController {

  private static final int MAX_PAGE_SIZE = 100;

  private static final Set<String> ALLOWED_SORT_FIELDS =
      Set.of("id", "fullName", "email", "active", "createdAt", "updatedAt");

  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  @PostMapping
  @Operation(
      summary = "Create a user",
      description =
          """
          Creates a new JKServices platform user.
          The password is securely encoded before persistence.
          Email addresses must be unique.
          """)
  @ApiResponses({
    @ApiResponse(responseCode = "201", description = "User created successfully"),
    @ApiResponse(responseCode = "400", description = "Invalid request or validation failure"),
    @ApiResponse(responseCode = "409", description = "Email already exists")
  })
  public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
    UserResponse response = userService.createUser(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping
  @Operation(
      summary = "Get all users",
      description =
          """
          Returns a paginated list of users.

          Demo examples:
          - First page: page=0, size=20
          - Second page: page=1, size=20
          - Newest users first: sortBy=createdAt, direction=DESC
          - Alphabetical order: sortBy=fullName, direction=ASC

          Maximum page size is 100.
          """)
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Users retrieved successfully"),
    @ApiResponse(responseCode = "400", description = "Invalid pagination or sorting parameters")
  })
  public ResponseEntity<Page<UserResponse>> getUsers(
      @Parameter(description = "Zero-based page number", example = "0")
          @RequestParam(defaultValue = "0")
          int page,
      @Parameter(description = "Number of records per page (maximum 100)", example = "20")
          @RequestParam(defaultValue = "20")
          int size,
      @Parameter(
              description = "Field used for sorting",
              example = "createdAt",
              schema =
                  @io.swagger.v3.oas.annotations.media.Schema(
                      allowableValues = {
                        "id",
                        "fullName",
                        "email",
                        "active",
                        "createdAt",
                        "updatedAt"
                      },
                      defaultValue = "id"))
          @RequestParam(defaultValue = "id")
          String sortBy,
      @Parameter(
              description = "Sorting direction",
              example = "DESC",
              schema =
                  @io.swagger.v3.oas.annotations.media.Schema(
                      allowableValues = {"ASC", "DESC"},
                      defaultValue = "DESC"))
          @RequestParam(defaultValue = "DESC")
          Sort.Direction direction) {
    if (page < 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be zero or greater");
    }

    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Page size must be between 1 and 100");
    }

    if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Unsupported sort field: " + sortBy);
    }

    Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

    return ResponseEntity.ok(userService.getUsers(pageable));
  }

  @GetMapping("/{id}")
  @Operation(
      summary = "Get user by ID",
      description = "Retrieves an individual user using their unique user ID.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "User retrieved successfully"),
    @ApiResponse(responseCode = "404", description = "User not found")
  })
  public ResponseEntity<UserResponse> getUserById(
      @Parameter(description = "Unique user ID", example = "69") @PathVariable Long id) {
    return ResponseEntity.ok(userService.getUserById(id));
  }

  @PutMapping("/{id}")
  @Operation(
      summary = "Update user details",
      description = "Updates the user's profile information.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "User updated successfully"),
    @ApiResponse(responseCode = "400", description = "Invalid request"),
    @ApiResponse(responseCode = "404", description = "User not found")
  })
  public ResponseEntity<UserResponse> updateUser(
      @Parameter(description = "Unique user ID", example = "69") @PathVariable Long id,
      @Valid @RequestBody UpdateUserRequest request) {
    return ResponseEntity.ok(userService.updateUser(id, request));
  }

  @PatchMapping("/{id}/status")
  @Operation(
      summary = "Activate or deactivate a user",
      description =
          """
          Changes the active status of a user without modifying
          their other profile information.
          """)
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "User status updated successfully"),
    @ApiResponse(responseCode = "400", description = "Invalid status request"),
    @ApiResponse(responseCode = "404", description = "User not found")
  })
  public ResponseEntity<UserResponse> updateUserStatus(
      @Parameter(description = "Unique user ID", example = "69") @PathVariable Long id,
      @Valid @RequestBody UpdateUserStatusRequest request) {
    return ResponseEntity.ok(userService.updateUserStatus(id, request));
  }
}
