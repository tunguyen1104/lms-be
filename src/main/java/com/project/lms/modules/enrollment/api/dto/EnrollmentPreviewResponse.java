package com.project.lms.modules.enrollment.api.dto;

import com.project.lms.modules.course.api.dto.CourseResponse;
import com.project.lms.modules.enrollment.domain.Enrollment;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentPreviewResponse implements Serializable {
    private Long id;
    private Enrollment.Status status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private CourseResponse course;
}
