package com.project.lms.modules.course.api.dto;

import com.project.lms.modules.course.domain.CourseStatus;
import com.project.lms.modules.course.domain.Difficulty;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseResponse implements Serializable {
    private Long id;
    private String title;
    private String description;
    private String thumbnailUrl;
    private String teacherName;
    private Long teacherId;
    private Difficulty difficulty;
    private BigDecimal price;
    private Integer enrolledCount;
    private Float rating;
    private CourseStatus status;
    private Set<CategoryResponsePreview> categories;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
