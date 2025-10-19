package com.project.lms.modules.enrollment.api.dto;

import com.project.lms.modules.course.api.dto.CourseResponse;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.user.api.dto.UserResponse;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class EnrollmentResponse implements Serializable {

    private CourseResponse course;
    private UserResponse student;

    private Long id;
    private Enrollment.Status status;
    private LocalDateTime enrolledAt;
    private LocalDateTime lastAccessedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}