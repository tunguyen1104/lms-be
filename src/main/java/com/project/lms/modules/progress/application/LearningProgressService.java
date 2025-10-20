package com.project.lms.modules.progress.application;

import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.progress.api.dto.ProgressUpdateRequest;
import com.project.lms.modules.progress.domain.LearningProgress;
import com.project.lms.modules.progress.domain.LearningProgressRepository;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class LearningProgressService {

    LearningProgressRepository progressRepository;
    EnrollmentRepository enrollmentRepository;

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
}
