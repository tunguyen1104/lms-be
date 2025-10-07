package com.project.lms.modules.auth.api.dto;

import com.project.lms.shared.validation.PasswordMatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@PasswordMatch
public class ChangePasswordRequest {

    @NotBlank(message = "secretKey must be not blank")
    private String secretKey;
    
    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "The password must have 8 characters length")
    @Pattern(
            regexp = "^(?=.*[a-zA-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
            message = "Password must have at least one letter, one number, and one special character"
    )
    String newPassword;
    
    @NotBlank(message = "Confirm password is required")
    String confirmPassword;
}