package com.project.lms.modules.course.domain;

import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "tbl_courses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Course extends BaseEntity {
    private String title;
    private String description;
    private String thumbnailUrl;
    private Difficulty difficulty;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;
    private Float rating;

    private Long instructorId;

    @Transient
    private Integer enrolledCount = 0;

    @Enumerated(EnumType.STRING)
    private CourseStatus status;

}