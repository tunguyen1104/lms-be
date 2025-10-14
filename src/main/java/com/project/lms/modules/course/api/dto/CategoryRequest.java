package com.project.lms.modules.course.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategoryRequest {
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 50, message = "Name should be between 2 and 50 characters")
    private String name;

    @Size(max = 200, message = "Description should be less than 200 characters")
    private String description;
    
    @Size(max = 50, message = "Icon should be less than 50 characters")
    private String icon;
    
    @Size(max = 7, message = "Color should be a valid hex color code")
    private String color;

    private boolean isActive = true;
}