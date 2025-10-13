package com.project.lms.modules.user.application;

import com.project.lms.modules.user.api.dto.UpdateRequest;
import com.project.lms.modules.user.api.dto.UserResponse;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRepository;
import com.project.lms.modules.user.mapper.UserMapper;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserService implements UserDetailsService {

    UserRepository userRepository;
    AuthenticationFacade authenticationFacade;
    UserMapper userMapper;

    @Override
    public User loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findUserByEmail(email);
    }

    public UserResponse getProfile() {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        return userMapper.toUserResponse(currentUser);
    }

    public User findByIdOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    public UserResponse updateProfile(UpdateRequest request) {
        User user = findByIdOrThrow(request.getId());
        user.setFullName(String.format("%s %s", request.getFirstName(), request.getLastName()));
        user.setAvatar(request.getAvatar());
        user.setBio(request.getBio());
        user.setLearningGoals(request.getLearningGoals());

        return userMapper.toUserResponse(userRepository.save(user));
    }
}