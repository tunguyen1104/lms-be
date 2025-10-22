package com.project.lms.modules.course.api.dto;

import com.project.lms.modules.course.domain.Lesson;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TableOfContentsResponse {

    private CourseResponse courseResponse;
    private long enrolledCount;
    private List<ChapterTableOfContents> chapters;

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChapterTableOfContents {
        private Long id;
        private String title;
        private Integer orderIndex;
        private Integer lessonCount;
        private Integer totalDuration;
        private List<LessonTableOfContents> lessons;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LessonTableOfContents {
        private Long id;
        private String title;
        private Lesson.Type type;
        private int orderIndex;
        private int duration;
    }
}