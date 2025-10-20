package com.project.lms.modules.progress.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LearningProgressRepository extends JpaRepository<LearningProgress, Long> {

    Optional<LearningProgress> findByEnrollment_IdAndContentTypeAndContentId(
            Long enrollmentId, 
            ContentType contentType,
            Long contentId);
}
