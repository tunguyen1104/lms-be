package com.project.lms.modules.user.application;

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
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
public class UserService implements UserDetailsService {

    UserRepository userRepository;
    AuthenticationFacade authenticationFacade;
    UserMapper userMapper;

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
        user.setDateOfBirth(request.getDateOfBirth());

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
}