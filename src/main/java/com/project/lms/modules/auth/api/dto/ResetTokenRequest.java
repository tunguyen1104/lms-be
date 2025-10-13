package com.project.lms.modules.auth.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class ResetTokenRequest {
    @NotBlank(message = "secretKey must be not blank")
    private String secretKey;
}
