package com.project.lms.modules.course.validator;

import com.project.lms.modules.course.domain.ChapterRepository;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChapterValidator {
    private final ChapterRepository chapterRepository;

    public void validateTitleUniqueness(Long courseId, String title, Long excludeChapterId) {
        boolean exists = excludeChapterId != null
                ? chapterRepository.existsByTitleInCourse(courseId, title, excludeChapterId)
                : chapterRepository.existsByTitleAndCourse_Id(title, courseId);

        if (exists) {
            throw new AppException(ErrorCode.CHAPTER_TITLE_EXISTED);
        }
    }
}
