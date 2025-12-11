package com.project.lms.modules.dashboard.application;

import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.dashboard.dto.*;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.progress.domain.LearningProgress;
import com.project.lms.modules.progress.domain.LearningProgressRepository;
import com.project.lms.modules.quiz.domain.Quiz;
import com.project.lms.modules.quiz.domain.QuizRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StudentDashboardService {
    EnrollmentRepository enrollmentRepository;
    LearningProgressRepository learningProgressRepository;
    QuizRepository quizRepository;
    CourseRepository courseRepository;

    @Transactional(readOnly = true)
    public StudentDashboardResponse getDashboard(Long studentId) {
        List<Enrollment> enrollments = enrollmentRepository.findStudentEnrollments(studentId);

        List<EnrolledCourseDTO> courseDTOs = enrollments.stream()
                .map(this::mapToCourseDTO)
                .collect(Collectors.toList());

        long completed = enrollments.stream().filter(Enrollment::isCompleted).count();
        DashboardStatsDTO stats = DashboardStatsDTO.builder()
                .totalCourses(enrollments.size())
                .completedCourses(completed)
                .inProgressCourses(enrollments.size() - completed)
                .build();

        // Find "Resume Learning" Item
        ResumeLearningDTO resumeDTO = getMostRecentActivity(studentId);

        return StudentDashboardResponse.builder()
                .courses(courseDTOs)
                .stats(stats)
                .resumeLearning(resumeDTO)
                .build();
    }

    private EnrolledCourseDTO mapToCourseDTO(Enrollment e) {
        return EnrolledCourseDTO.builder()
                .enrollmentId(e.getId())
                .courseId(e.getCourse().getId())
                .title(e.getCourse().getTitle())
                .thumbnailUrl(e.getCourse().getThumbnailUrl())
                .teacherName(e.getCourse().getTeacherName())
                .progressPercentage(e.getProgressPercentage())
                .isCompleted(e.isCompleted())
                .enrolledAt(e.getCreatedAt())
                .completedAt(e.getCompletedAt())
                .status(e.getStatus())
                .build();
    }

    public ResumeLearningDTO getMostRecentActivity(Long studentId) {
        List<LearningProgress> recentActivities = learningProgressRepository.findMostRecentActivity(studentId);

        if (recentActivities.isEmpty()) {
            return null;
        }

        LearningProgress lp = recentActivities.get(0);

        return ResumeLearningDTO.builder()
                .courseId(lp.getEnrollment().getCourse().getId())
                .courseTitle(lp.getEnrollment().getCourse().getTitle())
                .courseThumbnail(lp.getEnrollment().getCourse().getThumbnailUrl())
                .lessonId(lp.getLesson() != null ? lp.getLesson().getId() : null)
                .lessonTitle(lp.getLesson() != null ? lp.getLesson().getTitle() : "Unknown Content")
                .chapterId(lp.getLesson() != null && lp.getLesson().getChapter() != null ?
                        lp.getLesson().getChapter().getId() : null)
                .chapterTitle(lp.getLesson() != null && lp.getLesson().getChapter() != null ?
                        lp.getLesson().getChapter().getTitle() : null)
                .progressPercentage(lp.getCompletionPercentage())
                .lastAccessedAt(lp.getLastAccessedAt())
                .build();
    }

    public StudentStatsResponse getStudentStats(Long studentId) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdAndStatus(studentId, Enrollment.Status.APPROVED);

        if (enrollments.isEmpty()) {
            return StudentStatsResponse.builder()
                    .activeCourses(0L)
                    .completedCourses(0L)
                    .totalCertificates(0L)
                    .averageScore(0.0)
                    .totalLearningHours(0.0)
                    .build();
        }

        long activeCourses = enrollments.size();
        long completedCourses = enrollments.stream().filter(Enrollment::isCompleted).count();

        double averageScore = enrollments.stream()
                .filter(Enrollment::isCompleted)
                .mapToDouble(e -> e.getFinalScore() == null ? 0.0 : e.getFinalScore()) // Handle null scores safety
                .average()
                .orElse(0.0);

        long totalLearningSeconds = learningProgressRepository.countTotalLearningSecondsByStudent(studentId);

        double totalLearningHours = Math.round(totalLearningSeconds / 3600.0 * 100.0) / 100.0;

        return StudentStatsResponse.builder()
                .activeCourses(activeCourses)
                .completedCourses(completedCourses)
                .totalCertificates(completedCourses)
                .averageScore(Math.round(averageScore * 10.0) / 10.0)
                .totalLearningHours(totalLearningHours)
                .build();
    }

    public List<UpcomingDeadlineDTO> getUpcomingDeadlines(Long studentId) {
        Pageable limit = PageRequest.of(0, 5);
        List<Object[]> results = quizRepository.findUpcomingQuizzesForStudent(studentId, LocalDateTime.now(), limit);

        return results.stream()
                .map(row -> {
                    Quiz quiz = (Quiz) row[0];
                    String courseTitle = (String) row[1];

                    return UpcomingDeadlineDTO.builder()
                            .id(quiz.getId())
                            .title(quiz.getTitle())
                            .courseTitle(courseTitle)
                            .deadline(quiz.getEndTime())
                            .type("QUIZ")
                            .timeLimitMinutes(quiz.getTimeLimitMinutes())
                            .daysRemaining(ChronoUnit.DAYS.between(LocalDateTime.now(), quiz.getEndTime()))
                            .isOverdue(false) // Query filters out past deadlines, so always false here
                            .build();
                })
                .collect(Collectors.toList());
    }
}
