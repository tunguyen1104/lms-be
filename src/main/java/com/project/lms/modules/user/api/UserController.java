package com.project.lms.modules.user.api;

import com.project.lms.modules.user.api.dto.UpdateProfileRequest;
import com.project.lms.modules.user.application.UserService;
import com.project.lms.shared.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class UserController {
    
    private final UserService userService;

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile() {
        var userResponse = userService.getProfile();
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(userResponse)
                        .build()
        );
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateUser(@RequestBody @Valid UpdateProfileRequest request) {
        var userResponse = userService.updateProfile(request);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(userResponse)
                        .build()
        );
    }
}