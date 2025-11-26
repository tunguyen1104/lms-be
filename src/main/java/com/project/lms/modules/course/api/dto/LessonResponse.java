package com.project.lms.modules.course.api.dto;

import com.project.lms.modules.course.domain.Lesson;
import com.project.lms.modules.file.api.dto.FileResponse;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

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

    List<FileResponse> materials;
}