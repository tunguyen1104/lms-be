package com.project.lms.modules.course.api.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class BatchChapterCreationResponse {
    private List<ChapterWithLessonsResponse> chapters;
    private int totalChapters;
    private int totalLessons;
}
