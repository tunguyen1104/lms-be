package com.project.lms.modules.user.api;

import com.project.lms.modules.user.api.dto.UserRequest;
import com.project.lms.modules.user.api.dto.UserResponse;
import com.project.lms.modules.user.application.UserService;
import com.project.lms.modules.user.domain.UserRole;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("/api/admin/users")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Admin - User Management", description = "APIs for admin to manage users")
public class AdminController {
    UserService userService;

    @Operation(
        summary = "List all users with pagination and filters",
        description = """
            Retrieve a paginated list of users with optional search, role, and course filters.
            
            **Search capabilities:**
            - Search by user's fullName (case-insensitive, partial match)
            - Search by user's email (case-insensitive, partial match)
            
            **Filter options:**
            - Filter by role (ADMIN, TEACHER, STUDENT)
            - Filter by course name (shows students enrolled in that course)
            
            **Sort Format:**
            - Single field: "createdAt" (default: descending)
            - With direction: "createdAt:desc" or "fullName:asc"
            
            **Available sort fields:**
            - id, fullName, email, createdAt, updatedAt
            
            **Examples:**
            - GET /api/admin/users?search=nguyen&role=STUDENT&page=1&size=20
            - GET /api/admin/users?courseName=Spring Boot&sortBy=createdAt:desc
            - GET /api/admin/users?role=TEACHER&sortBy=fullName:asc
            """
    )
    @GetMapping
    public ResponseEntity<ApiResponse<Page<UserResponse>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) UserRole role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sortBy) {
        
        log.info("Request to list users - search: {}, courseName: {}, role: {}, page: {}, size: {}, sortBy: {}",
                 search, courseName, role, page, size, sortBy);
        
        Page<UserResponse> users = userService.searchUsers(search, courseName, role, page, size, sortBy);
        
        return ResponseEntity.ok(
                ApiResponse.<Page<UserResponse>>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(users)
                        .message(String.format("Found %d users", users.getTotalElements()))
                        .build()
        );
    }

    @PutMapping("/{id}/enable")
    public ResponseEntity<?> enableAccount(@PathVariable @NotNull Long id) {
        userService.enableAccount(id);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .build());
    }

    @PutMapping("/{id}/disable")
    public ResponseEntity<?> disableAccount(@PathVariable @NotNull Long id) {
        userService.disableAccount(id);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable @NotNull Long id) {
        var user = userService.getUserById(id);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(user)
                        .build()
        );
    }

    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody @Valid UserRequest request) {
        UserResponse userResponse = userService.createUser(request);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(userResponse)
                        .build()
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable @NotNull Long id, @RequestBody @Valid UserRequest request) {
        UserResponse userResponse = userService.updateUser(id, request);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(userResponse)
                        .build()
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable @NotNull Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .build()
        );
    }
}
