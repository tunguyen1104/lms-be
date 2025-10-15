package com.project.lms.modules.course.api.dto;

import com.project.lms.modules.course.domain.CourseStatus;
import com.project.lms.modules.course.domain.Difficulty;
import jakarta.validation.constraints.*;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Set;

@Getter
@Setter
public class CourseCreationRequest implements Serializable {
    
    @NotBlank(message = "Course title is required")
    @Size(min = 3, max = 200, message = "Course title must be between 3 and 200 characters")
    private String title;
    
    @NotBlank(message = "Course description is required")
    @Size(min = 10, max = 1000, message = "Course description must be between 10 and 1000 characters")
    private String description;
    
    @NotNull(message = "Difficulty level is required")
    private Difficulty difficulty;
    
    @NotNull(message = "Course price is required")
    @DecimalMin(value = "0.0", message = "Price cannot be negative")
    @DecimalMax(value = "100000000.0", message = "Price cannot exceed $100000000.00")
    private BigDecimal price;
    
    @NotNull(message = "Teacher ID is required")
    private Long teacherId;

    @NotBlank(message = "Teacher name is required")
    private String teacherName;
    
    @NotNull(message = "Course status is required")
    private CourseStatus status;
    
    private Set<Long> categoryIds;
}