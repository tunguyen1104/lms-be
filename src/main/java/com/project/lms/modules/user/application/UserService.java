package com.project.lms.modules.user.application;

import com.project.lms.modules.user.api.dto.UserRequest;
import com.project.lms.modules.user.api.dto.UpdateProfileRequest;
import com.project.lms.modules.user.api.dto.UserResponse;
import com.project.lms.modules.user.domain.*;
import com.project.lms.modules.user.mapper.UserMapper;
import com.project.lms.shared.constants.AppConstants;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
public class UserService implements UserDetailsService {

    UserRepository userRepository;
    AuthenticationFacade authenticationFacade;
    UserMapper userMapper;
    RoleRepository roleRepository;
    PasswordEncoder passwordEncoder;

    @Override
    public User loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findUserByEmail(email).orElseThrow(() -> new UsernameNotFoundException(ErrorCode.USER_NOT_FOUND.getMessage()));
    }

    public UserResponse getProfile() {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        return userMapper.toUserResponse(currentUser);
    }

    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = authenticationFacade.getAuthenticatedUser();
        if (!user.getId().equals(request.getId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        user.setFullName(String.format("%s %s", request.getFirstName(), request.getLastName()));
        user.setBio(request.getBio());
        user.setLearningGoals(request.getLearningGoals());

        return userMapper.toUserResponse(userRepository.save(user));
    }

    public User findByIdOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    public void updateUserAvatar(Long id, String avatarUrl) {
        User user = findByIdOrThrow(id);
        user.setAvatarUrl(avatarUrl);
        userRepository.save(user);
        log.info("✅ User avatar updated: userId={}, newAvatarUrl={}", id, avatarUrl);
    }

    public void clearUserAvatar(Long userId) {
        User user = findByIdOrThrow(userId);
        user.setAvatarUrl(null);
        userRepository.save(user);
        log.info("✅ User avatar cleared: userId={}", userId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void enableAccount(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        user.setEnabled(true);
        userRepository.save(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void disableAccount(Long id) {
        checkCannotChangeSelf(id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        user.setEnabled(false);
        userRepository.save(user);

        log.info("Admin disabled user {}", user.getUsername());
    }

    public UserResponse getUserById(Long id) {
        User user = findByIdOrThrow(id);
        return userMapper.toUserResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse createUser(UserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.USED_EMAIL_USED);
        }

        Role role = roleRepository.findByName(request.getRole()).orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));
        User user = User.builder()
                .email(request.getEmail())
                .fullName(String.format("%s %s", request.getFirstName(), request.getLastName()))
                .password(passwordEncoder.encode(request.getPassword()))
                .enabled(request.getEnabled())
                .bio(request.getBio())
                .learningGoals(request.getLearningGoals())
                .role(role)
                .build();
        return userMapper.toUserResponse(userRepository.save(user));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse updateUser(Long id, UserRequest request) {
        checkCannotChangeSelf(id);
        User user = findByIdOrThrow(id);
        Role role = roleRepository.findByName(request.getRole()).orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));
        userRepository.findUserByEmailAndIdNot(request.getEmail(), id).ifPresent(u -> { throw new AppException(ErrorCode.USED_EMAIL_USED); });

        user.setEmail(request.getEmail());
        user.setFullName(String.format("%s %s", request.getFirstName(), request.getLastName()));
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEnabled(request.getEnabled());
        user.setBio(request.getBio());
        user.setLearningGoals(request.getLearningGoals());
        user.setRole(role);

        userRepository.save(user);
        return userMapper.toUserResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(Long id) {
        checkCannotChangeSelf(id);
        User user = findByIdOrThrow(id);
        user.setEnabled(false);
        userRepository.save(user);
    }

    public void checkCannotChangeSelf(Long id) {
        User loggedInUser = authenticationFacade.getAuthenticatedUser();
        if (loggedInUser.getId().equals(id)) {
            throw new AppException(ErrorCode.CANNOT_CHANGE_SELF);
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Page<UserResponse> searchUsers(String search, String courseName, UserRole role, int page, int size, String sort) {
        log.info("Searching users - search: {}, courseName: {}, page: {}, size: {}, sort: {}", 
                 search, courseName, page, size, sort);

        // Create sort order
        Sort.Order order = parseSortParameter(sort);
        
        // Convert to 0-indexed page
        int pageNumber = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(pageNumber, size, Sort.by(order));
        
        Page<User> userPage = userRepository.searchUsers(search, courseName, role, pageable);
        
        return userPage.map(userMapper::toUserResponse);
    }

    private Sort.Order parseSortParameter(String sort) {

        if (!StringUtils.hasLength(sort)) {
            return new Sort.Order(Sort.Direction.DESC, "createdAt");
        }

        Pattern pattern = Pattern.compile(AppConstants.SORT_BY);
        Matcher matcher = pattern.matcher(sort);
        
        if (!matcher.find()) {
            log.warn("Invalid sort format: {}, using default", sort);
            return new Sort.Order(Sort.Direction.DESC, "createdAt");
        }

        String columnName = matcher.group(1);
        String direction = matcher.group(3);

        // Validate field name to prevent SQL injection
        // Default sort
        if (!isValidSortField(columnName)) {
            log.warn("Invalid sort field: {}, using default", columnName);
            return new Sort.Order(Sort.Direction.DESC, "createdAt");
        }

        Sort.Direction sortDirection = "desc".equalsIgnoreCase(direction) 
            ? Sort.Direction.DESC 
            : Sort.Direction.ASC;

        return new Sort.Order(sortDirection, columnName);
    }

    private boolean isValidSortField(String fieldName) {
        if (fieldName == null) {
            return false;
        }
        
        return switch (fieldName.toLowerCase()) {
            case "id", "fullname", "email", "createdat", "updatedat" -> true;
            default -> false;
        };
    }
}