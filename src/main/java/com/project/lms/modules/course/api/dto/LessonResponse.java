package com.project.lms.modules.course.api.dto;

import com.project.lms.modules.course.domain.Lesson;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonResponse implements Serializable {

    private Long id;
    private String title;
    private Lesson.Type type;
    private String content;
    private String videoUrl;
    private String description;
    private int duration;
    private int orderIndex;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}