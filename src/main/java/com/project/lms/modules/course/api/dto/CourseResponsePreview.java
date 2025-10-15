package com.project.lms.modules.course.api.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

@Setter
@Getter
@Builder
public class CourseResponsePreview implements Serializable {
    private Long id;
    private String title;
    private String description;
    private String thumbnailUrl;
    private String teacherName;
    private Long teacherId;
    private BigDecimal price;
    private Integer enrolledCount;
    private Float rating;
    private Set<CategoryResponsePreview> categories;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
