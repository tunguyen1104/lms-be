package com.project.lms.modules.quiz.application;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.quiz.api.dto.response.*;
import com.project.lms.modules.quiz.domain.*;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRole;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class QuizStatisticsService {

    QuizAttemptRepository quizAttemptRepository;
    QuizRepository quizRepository;
    EnrollmentRepository enrollmentRepository;
    CourseRepository courseRepository;
    AuthenticationFacade authenticationFacade;

    private void checkTeacherOrAdminPermission(Long courseId) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        if (UserRole.ADMIN.name().equals(roleName)) {
            return;
        }

        if (UserRole.TEACHER.name().equals(roleName)) {
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

            if (!course.getTeacherId().equals(currentUser.getId())) {
                throw new AppException(ErrorCode.FORBIDDEN);
            }
            return;
        }

        throw new AppException(ErrorCode.FORBIDDEN);
    }

    @Transactional(readOnly = true)
    public CourseQuizStatisticsResponse getCourseQuizStatistics(Long courseId) {
        log.info("Getting quiz statistics for course: {}", courseId);

        // Check permission
        checkTeacherOrAdminPermission(courseId);

        // Verify course exists
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        List<Quiz> quizzes = quizRepository.findAllByCourseIdWithQuestions(courseId);

        List<QuizAttempt> allAttempts = quizAttemptRepository.findAllByCourseId(courseId);

        List<Enrollment> enrollments = enrollmentRepository
                .findAllByCourseIdAndStatus(courseId, Enrollment.Status.APPROVED);

        int totalQuizzes = quizzes.size();
        int activeQuizzes = (int) quizzes.stream().filter(Quiz::getIsActive).count();
        int totalAttempts = allAttempts.size();
        int completedAttempts = (int) allAttempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                .count();

        int totalStudentsEnrolled = enrollments.size();
        long studentsWithAttempts = allAttempts.stream()
                .map(a -> a.getEnrollment().getStudent().getId())
                .distinct()
                .count();

        // Calculate score statistics from completed attempts
        List<QuizAttempt> completedList = allAttempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                .toList();

        double averageScore = completedList.isEmpty() ? 0.0 :
                completedList.stream()
                        .mapToDouble(QuizAttempt::getScore)
                        .average()
                        .orElse(0.0);

        double highestScore = completedList.isEmpty() ? 0.0 :
                completedList.stream()
                        .mapToDouble(QuizAttempt::getScore)
                        .max()
                        .orElse(0.0);

        double lowestScore = completedList.isEmpty() ? 0.0 :
                completedList.stream()
                        .mapToDouble(QuizAttempt::getScore)
                        .min()
                        .orElse(0.0);

        double averagePercentage = completedList.isEmpty() ? 0.0 :
                completedList.stream()
                        .mapToDouble(QuizAttempt::getPercentage)
                        .average()
                        .orElse(0.0);

        int totalPassed = (int) completedList.stream()
                .filter(QuizAttempt::getIsPassed)
                .count();

        int totalFailed = completedAttempts - totalPassed;

        double passRate = completedAttempts > 0 ?
                (totalPassed * 100.0 / completedAttempts) : 0.0;

        // Calculate per-quiz statistics (no additional queries - use loaded data)
        List<CourseQuizStatisticsResponse.QuizStatisticItem> quizStatistics = quizzes.stream()
                .map(quiz -> {
                    List<QuizAttempt> quizAttempts = allAttempts.stream()
                            .filter(a -> a.getQuiz().getId().equals(quiz.getId()))
                            .toList();

                    List<QuizAttempt> quizCompleted = quizAttempts.stream()
                            .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                            .toList();

                    long studentsAttempted = quizAttempts.stream()
                            .map(a -> a.getEnrollment().getStudent().getId())
                            .distinct()
                            .count();

                    int studentsPassed = (int) quizCompleted.stream()
                            .filter(QuizAttempt::getIsPassed)
                            .map(a -> a.getEnrollment().getStudent().getId())
                            .distinct()
                            .count();

                    int studentsFailed = (int) (studentsAttempted - studentsPassed);

                    double quizPassRate = studentsAttempted > 0 ?
                            (studentsPassed * 100.0 / studentsAttempted) : 0.0;

                    double quizAvgScore = quizCompleted.isEmpty() ? 0.0 :
                            quizCompleted.stream()
                                    .mapToDouble(QuizAttempt::getScore)
                                    .average()
                                    .orElse(0.0);

                    double quizAvgPercentage = quizCompleted.isEmpty() ? 0.0 :
                            quizCompleted.stream()
                                    .mapToDouble(QuizAttempt::getPercentage)
                                    .average()
                                    .orElse(0.0);

                    return CourseQuizStatisticsResponse.QuizStatisticItem.builder()
                            .quizId(quiz.getId())
                            .quizTitle(quiz.getTitle())
                            .totalAttempts(quizAttempts.size())
                            .completedAttempts(quizCompleted.size())
                            .averageScore(Math.round(quizAvgScore * 100.0) / 100.0)
                            .averagePercentage(Math.round(quizAvgPercentage * 100.0) / 100.0)
                            .studentsAttempted((int) studentsAttempted)
                            .studentsPassed(studentsPassed)
                            .studentsFailed(studentsFailed)
                            .passRate(Math.round(quizPassRate * 100.0) / 100.0)
                            .build();
                })
                .collect(Collectors.toList());

        return CourseQuizStatisticsResponse.builder()
                .courseId(courseId)
                .courseName(course.getTitle())
                .totalQuizzes(totalQuizzes)
                .activeQuizzes(activeQuizzes)
                .totalAttempts(totalAttempts)
                .completedAttempts(completedAttempts)
                .totalStudentsEnrolled(totalStudentsEnrolled)
                .studentsWithAttempts((int) studentsWithAttempts)
                .averageScore(Math.round(averageScore * 100.0) / 100.0)
                .highestScore(Math.round(highestScore * 100.0) / 100.0)
                .lowestScore(Math.round(lowestScore * 100.0) / 100.0)
                .averagePercentage(Math.round(averagePercentage * 100.0) / 100.0)
                .totalPassed(totalPassed)
                .totalFailed(totalFailed)
                .passRate(Math.round(passRate * 100.0) / 100.0)
                .quizStatistics(quizStatistics)
                .build();
    }
}
