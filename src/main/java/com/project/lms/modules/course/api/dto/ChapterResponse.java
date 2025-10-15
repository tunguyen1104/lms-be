package com.project.lms.modules.course.api.dto;

import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterResponse implements Serializable {
    private Long id;
    private String title;
    private Integer orderIndex;
}