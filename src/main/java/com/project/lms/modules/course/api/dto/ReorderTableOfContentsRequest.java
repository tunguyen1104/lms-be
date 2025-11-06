package com.project.lms.modules.course.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ReorderTableOfContentsRequest {
    @NotEmpty(message = "Chapters list cannot be empty")
    @Valid
    private List<ChapterOrder> chapters;
    
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChapterOrder {
        
        @NotNull(message = "Chapter ID is required")
        private Long chapterId;
        
        @NotNull(message = "Chapter order index is required")
        private Integer orderIndex;
        
        @Valid
        private List<LessonOrder> lessons;
    }
    
    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LessonOrder {
        
        @NotNull(message = "Lesson ID is required")
        private Long lessonId;
        
        @NotNull(message = "Lesson order index is required")
        private Integer orderIndex;
    }
}
