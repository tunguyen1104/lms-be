package com.project.lms.modules.enrollment.domain;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.user.domain.User;
import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "tbl_enrollments",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_enrollment_course_student",
        columnNames = {"course_id", "student_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Enrollment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private User student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    public enum Status {
        PENDING,
        APPROVED,
        REJECTED
    }
}