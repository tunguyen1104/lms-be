package com.project.lms.modules.user.api;

import com.project.lms.modules.user.api.dto.RoleRequest;
import com.project.lms.modules.user.application.RoleService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/roles")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Role Management", description = "APIs for managing user roles")
public class RoleController {
    
    RoleService roleService;
    
    @Operation(summary = "Create new role", description = "Create a new role - Admin only")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<?> createRole(@Valid @RequestBody RoleRequest request) {
        log.info("Request to create role: {}", request.getName());
        
        var roleResponse = roleService.createRole(request);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(roleResponse)
                        .message("Role created successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Update role", description = "Update an existing role - Admin only")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateRole(
            @PathVariable Long id,
            @Valid @RequestBody RoleRequest request) {
        log.info("Request to update role ID: {}", id);
        
        var roleResponse = roleService.updateRole(id, request);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(roleResponse)
                        .message("Role updated successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Get role by ID", description = "Get role details by ID - Admin only")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<?> getRoleById(@PathVariable Long id) {
        log.info("Request to get role ID: {}", id);
        
        var roleResponse = roleService.getRoleById(id);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(roleResponse)
                        .build()
        );
    }
    
    @Operation(summary = "Get all roles", description = "Get all roles - Admin only")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<?> getAllRoles() {
        log.info("Request to get all roles");
        
        var roles = roleService.getAllRoles();
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(roles)
                        .message("Roles retrieved successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Delete role", description = "Delete a role by ID - Admin only")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteRole(@PathVariable Long id) {
        log.info("Request to delete role ID: {}", id);
        
        roleService.deleteRole(id);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Role deleted successfully")
                        .build()
        );
    }
}
