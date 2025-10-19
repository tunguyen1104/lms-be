package com.project.lms.modules.enrollment.api.dto;

import com.project.lms.modules.enrollment.domain.Enrollment;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateEnrollmentStatusRequest {
    
    @NotNull(message = "Status is required")
    private Enrollment.Status status;
    
    private String reason; // Optional: reason for rejection
}