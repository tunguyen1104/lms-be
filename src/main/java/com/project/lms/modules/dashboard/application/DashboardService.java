package com.project.lms.modules.dashboard.application;

import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.dashboard.dto.StudentDeadline;
import com.project.lms.modules.dashboard.dto.StudentStatsResponse;
import com.project.lms.modules.dashboard.dto.StudentUpcomingResponse;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.progress.domain.LearningProgressRepository;
import com.project.lms.modules.quiz.domain.Quiz;
import com.project.lms.modules.quiz.domain.QuizRepository;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DashboardService {
    EnrollmentRepository enrollmentRepository;
    LearningProgressRepository learningProgressRepository;
    QuizRepository quizRepository;
    CourseRepository courseRepository;

    public StudentStatsResponse getStudentStats(Long studentId) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdAndStatus(studentId, Enrollment.Status.APPROVED);
        if (enrollments.isEmpty()) {
            return StudentStatsResponse.builder()
                    .activeCourses(0L)
                    .completedCourses(0L)
                    .totalCertificates(0L)
                    .averageScore(0.0)
                    .totalLearningHours(0D)
                    .build();
        }
        long activeCourses = enrollments.size();
        long completedCourses = enrollments
                .stream()
                .filter(Enrollment::isCompleted)
                .count();
        long totalCertificates = completedCourses; // Assuming one certificate per completed course

        double averageScore = enrollments
                .stream()
                .filter(Enrollment::isCompleted)
                .mapToDouble(Enrollment::getFinalScore)
                .average()
                .orElse(0.0);

        long totalLearningSeconds = enrollments
                .stream()
                .mapToLong(enrollment -> learningProgressRepository
                        .sumLearningHoursByEnrollmentId(enrollment.getId()))
                .sum();
        double totalLearningHours = Math.round(totalLearningSeconds / 3600.0 * 100.0) / 100.0; // Convert seconds to hours and round to 2 decimal places

        return StudentStatsResponse.builder()
                .activeCourses(activeCourses)
                .completedCourses(completedCourses)
                .totalCertificates(totalCertificates)
                .averageScore(averageScore)
                .totalLearningHours(totalLearningHours)
                .build();
    }

    public StudentUpcomingResponse getUpcomingAssessments(Long studentId) {
        var enrollments = enrollmentRepository.findByStudentIdAndStatus(studentId, Enrollment.Status.APPROVED);
        var defaultResponse = StudentUpcomingResponse.builder()
                .message("No Upcoming Deadlines")
                .build();
        if (enrollments.isEmpty()) {
            return defaultResponse;
        }
        var courses = enrollments.stream()
                .map(Enrollment::getCourse)
                .toList();
        if (courses.isEmpty()) {
            return defaultResponse;
        }
        var quizzes = courses.stream()
                .map(course -> quizRepository.findAllByCourseIdWithQuestions(course.getId()))
                .toList();
        if (quizzes.isEmpty()) {
            return defaultResponse;
        }
        var deadlines = quizzes.stream()
                .flatMap(List::stream)
                .filter(quiz -> quiz.getEndTime() != null && quiz.getEndTime().isAfter(java.time.LocalDateTime.now()))
                .sorted(Comparator.comparing(Quiz::getEndTime))
                .limit(5)
                .map(this::toStudentDeadline)
                .toList();
        return StudentUpcomingResponse
                .builder()
                .deadlines(deadlines)
                .build();
    }

    private StudentDeadline toStudentDeadline(Quiz quiz) {
        var quizCourse = courseRepository.findById(quiz.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        return StudentDeadline.builder()
                .title(quiz.getTitle())
                .courseTitle(quizCourse.getTitle())
                .dueDate(quiz.getEndTime().toLocalDate().toString())
                .build();
    }
}
