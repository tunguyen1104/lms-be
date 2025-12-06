package com.project.lms.modules.progress.application;

import com.project.lms.modules.course.domain.Lesson;
import com.project.lms.modules.course.domain.LessonRepository;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.progress.api.dto.ProgressSummaryResponse;
import com.project.lms.modules.progress.api.dto.ProgressUpdateRequest;
import com.project.lms.modules.progress.domain.ContentType;
import com.project.lms.modules.progress.domain.LearningProgress;
import com.project.lms.modules.progress.domain.LearningProgressRepository;
import com.project.lms.modules.progress.domain.ProgressStatus;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class LearningProgressService {

    LearningProgressRepository progressRepository;
    EnrollmentRepository enrollmentRepository;
    LessonRepository lessonRepository;

    @Transactional
    public LearningProgress updateProgress(ProgressUpdateRequest request) {
        log.info("Updating progress for enrollment: {}, contentType: {}, contentId: {}",
                request.getEnrollmentId(), request.getContentType(), request.getContentId());

        // Verify enrollment exists and is approved
        Enrollment enrollment = enrollmentRepository.findByIdWithStudent(request.getEnrollmentId())
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        if (enrollment.getStatus() != Enrollment.Status.APPROVED) {
            throw new AppException(ErrorCode.ENROLLMENT_NOT_APPROVED);
        }

        // Find or create progress record
        LearningProgress progress = progressRepository
                .findByEnrollment_IdAndContentTypeAndContentId(
                        request.getEnrollmentId(),
                        request.getContentType(),
                        request.getContentId())
                .orElseThrow(() -> new AppException(ErrorCode.PROGRESS_NOT_FOUND));

        // Update progress
        progress.updateProgress(request.getCompletionPercentage());

        if (request.getTimeSpentSeconds() != null) {
            progress.setTimeSpentSeconds(
                    (progress.getTimeSpentSeconds() != null ? progress.getTimeSpentSeconds() : 0)
                            + request.getTimeSpentSeconds());
        }

        if (request.getMetadata() != null) {
            progress.setMetadata(request.getMetadata());
        }

        LearningProgress savedProgress = progressRepository.save(progress);

        log.info("Progress updated successfully for enrollment: {}", enrollment.getId());
        return savedProgress;
    }

    /**
     * Initialize progress records for all lessons in a course when enrollment is approved
     */
    @Transactional
    public void initializeProgressForEnrollment(Long enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findByIdWithCourse(enrollmentId).orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));
        log.info("Initializing progress records for enrollment: {}", enrollment.getId());

        List<Lesson> lessons = lessonRepository.findAllByCourseId(enrollment.getCourse().getId());
        lessons.forEach(lesson -> {
            boolean exists = progressRepository
                    .findByEnrollment_IdAndContentTypeAndContentId(
                            enrollment.getId(),
                            ContentType.LESSON,
                            lesson.getId())
                    .isPresent();

            if (!exists) {
                LearningProgress progress = LearningProgress.builder()
                        .enrollment(enrollment)
                        .contentType(ContentType.LESSON)
                        .contentId(lesson.getId())
                        .lesson(lesson)
                        .status(ProgressStatus.NOT_STARTED)
                        .completionPercentage(0)
                        .build();

                progressRepository.save(progress);
            }
        });

        log.info("Progress initialization completed for enrollment: {}", enrollment.getId());
    }

    @Transactional
    public void markAsCompleted(Long enrollmentId, ContentType contentType, Long contentId) {
        log.info("Marking as completed - enrollment: {}, contentType: {}, contentId: {}",
                enrollmentId, contentType, contentId);

        LearningProgress progress = progressRepository
                .findByEnrollment_IdAndContentTypeAndContentId(enrollmentId, contentType, contentId)
                .orElseThrow(() -> new AppException(ErrorCode.PROGRESS_NOT_FOUND));

        progress.markAsCompleted();
        progressRepository.save(progress);
    }

    @Transactional(readOnly = true)
    public ProgressSummaryResponse getProgressSummary(Long enrollmentId) {
        log.info("Getting progress summary for enrollment: {}", enrollmentId);

        enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        List<LearningProgress> allProgress = progressRepository.findLessonProgressByEnrollmentId(enrollmentId, ContentType.LESSON);
        List<LearningProgress> completedProgress = progressRepository.findProgressStatusByEnrollmentId(enrollmentId, ProgressStatus.COMPLETED);

        long totalLessons = progressRepository.countByEnrollmentIdAndContentType(
                enrollmentId, ContentType.LESSON);
        long completedLessons = progressRepository.countProgressStatusByEnrollmentIdAndContentType(
                enrollmentId, ContentType.LESSON, ProgressStatus.COMPLETED);

        Double avgProgress = progressRepository.calculateAverageProgress(enrollmentId);

        return ProgressSummaryResponse.builder()
                .enrollmentId(enrollmentId)
                .overallProgress(avgProgress != null ? avgProgress.floatValue() : 0)
                .totalItems(allProgress.size())
                .completedItems(completedProgress.size())
                .totalLessons(totalLessons)
                .completedLessons(completedLessons)
                .inProgressItems(progressRepository.findProgressStatusByEnrollmentId(enrollmentId, ProgressStatus.IN_PROGRESS).size())
                .build();
    }

    @Transactional
    public void deleteProgressForEnrollment(Long enrollmentId) {
        log.info("Deleting all progress for enrollment: {}", enrollmentId);
        progressRepository.deleteByEnrollment_Id(enrollmentId);
    }

    @Transactional
    public void recalculateCourseProgress(Long enrollmentId) {
        // 1. Fetch the Enrollment
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        Long courseId = enrollment.getCourse().getId();

        // 2. Count TOTAL lessons in this course
        long totalLessons = lessonRepository.countByChapterCourseId(courseId);

        // 3. Count COMPLETED lessons for this specific enrollment
        long completedLessons = progressRepository.countByEnrollmentIdAndStatus(
                enrollmentId,
                ProgressStatus.COMPLETED
        );

        // 4. Update the aggregate fields on Enrollment
        enrollment.updateProgress(completedLessons, totalLessons);

        // 5. Save (Triggers the update in DB)
        enrollmentRepository.save(enrollment);

        // 6. If course is now completed, trigger any completion actions
        if (enrollment.isCompleted()) {
            // eventPublisher.publish(new CourseCompletedEvent(enrollment));
        }
    }
}
