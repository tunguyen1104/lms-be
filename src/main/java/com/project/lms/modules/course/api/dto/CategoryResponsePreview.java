package com.project.lms.modules.course.api.dto;

import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@Builder
@RequiredArgsConstructor
@AllArgsConstructor
public class CategoryResponsePreview implements Serializable {
    private Long id;
    private String name;
    private String icon;
    private String color;
}
