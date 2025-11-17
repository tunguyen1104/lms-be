package com.project.lms.modules.quiz.domain;

import com.project.lms.modules.enrollment.domain.Enrollment;
import jakarta.persistence.criteria.*;
import lombok.experimental.UtilityClass;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@UtilityClass
public class QuizSpecification {

    public static Specification<Quiz> buildSpecification(
            Long courseId,
            String title,
            QuizType quizType,
            Boolean isActive,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Long studentId) {

        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Course filter
            if (courseId != null) {
                predicates.add(criteriaBuilder.equal(root.get("courseId"), courseId));
            }

            // Title filter (case-insensitive partial match)
            if (title != null && !title.trim().isEmpty()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("title")),
                        "%" + title.toLowerCase() + "%"
                ));
            }

            // Quiz type filter
            if (quizType != null) {
                predicates.add(criteriaBuilder.equal(root.get("quizType"), quizType));
            }

            // Active status filter
            if (isActive != null) {
                predicates.add(criteriaBuilder.equal(root.get("isActive"), isActive));
            }

            // Date range filter
            if (startDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("startTime"), startDate));
            }
            if (endDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("endTime"), endDate));
            }

            // Student enrollment filter (for STUDENT role)
            if (studentId != null) {
                Subquery<Long> enrollmentSubquery = Objects.requireNonNull(query).subquery(Long.class);
                Root<Enrollment> enrollmentRoot = enrollmentSubquery.from(Enrollment.class);
                enrollmentSubquery.select(enrollmentRoot.get("course").get("id"))
                        .where(
                                criteriaBuilder.equal(enrollmentRoot.get("student").get("id"), studentId),
                                criteriaBuilder.equal(enrollmentRoot.get("status"), Enrollment.Status.APPROVED)
                        );
                predicates.add(root.get("courseId").in(enrollmentSubquery));
            }

            // Avoid duplicates for collection joins
            Objects.requireNonNull(query).distinct(true);

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
