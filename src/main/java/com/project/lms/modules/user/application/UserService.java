package com.project.lms.modules.user.application;

import com.project.lms.modules.user.api.dto.UserRequest;
import com.project.lms.modules.user.api.dto.UpdateProfileRequest;
import com.project.lms.modules.user.api.dto.UserResponse;
import com.project.lms.modules.user.domain.*;
import com.project.lms.modules.user.mapper.UserMapper;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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
}