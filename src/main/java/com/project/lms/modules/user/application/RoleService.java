package com.project.lms.modules.user.application;

import com.project.lms.modules.user.api.dto.RoleRequest;
import com.project.lms.modules.user.api.dto.RoleResponse;
import com.project.lms.modules.user.domain.Role;
import com.project.lms.modules.user.domain.RoleRepository;
import com.project.lms.modules.user.mapper.RoleMapper;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class RoleService {
    
    RoleRepository roleRepository;
    RoleMapper roleMapper;

    @Transactional
    public RoleResponse createRole(RoleRequest request) {
        log.info("Creating role: {}", request.getName());
        
        // Check if role name already exists
        if (roleRepository.findByName(request.getName()).isPresent()) {
            throw new AppException(ErrorCode.ROLE_ALREADY_EXISTS);
        }
        
        Role role = roleMapper.toEntity(request);
        Role savedRole = roleRepository.save(role);
        
        log.info("Role created with ID: {}", savedRole.getId());
        return roleMapper.toResponse(savedRole);
    }

    @Transactional
    public RoleResponse updateRole(Long id, RoleRequest request) {
        log.info("Updating role ID: {}", id);
        
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));
        
        // Check if new name conflicts with existing role (excluding current role)
        roleRepository.findByName(request.getName())
                .ifPresent(existingRole -> {
                    if (!existingRole.getId().equals(id)) {
                        throw new AppException(ErrorCode.ROLE_ALREADY_EXISTS);
                    }
                });
        
        roleMapper.updateEntity(role, request);
        Role updatedRole = roleRepository.save(role);
        
        log.info("Role updated: {}", updatedRole.getName());
        return roleMapper.toResponse(updatedRole);
    }

    @Transactional(readOnly = true)
    public RoleResponse getRoleById(Long id) {
        log.info("Getting role by ID: {}", id);
        
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));
        
        return roleMapper.toResponse(role);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles() {
        log.info("Getting all roles");
        
        List<Role> roles = roleRepository.findAll(Sort.by("name"));
        return roles.stream()
                .map(roleMapper::toResponse)
                .toList();
    }

    @Transactional
    public void deleteRole(Long id) {
        log.info("Deleting role ID: {}", id);
        
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));
        
        // Note: In production, you might want to check if role is assigned to any users
        // before deleting to prevent orphaned users
        
        roleRepository.delete(role);
        log.info("Role deleted: {}", role.getName());
    }
}
