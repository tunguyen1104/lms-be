package com.project.lms.modules.quiz.application;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.quiz.api.dto.response.*;
import com.project.lms.modules.quiz.domain.*;
import com.project.lms.modules.quiz.mapper.QuizAttemptMapper;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRepository;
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
    UserRepository userRepository;
    QuizAttemptMapper quizAttemptMapper;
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

    @Transactional(readOnly = true)
    public List<StudentQuizResultResponse> getAllStudentQuizResults(Long courseId) {
        log.info("Getting all student quiz results for course: {}", courseId);

        // Check permission
        checkTeacherOrAdminPermission(courseId);

        // Verify course exists
        courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Get all quizzes (1 query)
        List<Quiz> quizzes = quizRepository.findAllByCourseIdWithQuestions(courseId);

        // Get all attempts with student details (1 query with JOIN FETCH)
        List<QuizAttempt> allAttempts = quizAttemptRepository.findAllByCourseId(courseId);

        // Get all approved enrollments (1 query with JOIN FETCH)
        List<Enrollment> enrollments = enrollmentRepository
                .findAllByCourseIdAndStatus(courseId, Enrollment.Status.APPROVED);

        // Group attempts by student (no additional queries)
        Map<Long, List<QuizAttempt>> attemptsByStudent = allAttempts.stream()
                .collect(Collectors.groupingBy(a -> a.getEnrollment().getStudent().getId()));

        // Build response for each enrolled student
        List<StudentQuizResultResponse> results = enrollments.stream()
                .map(enrollment -> {
                    User student = enrollment.getStudent();
                    Long studentId = student.getId();
                    List<QuizAttempt> studentAttempts = attemptsByStudent.getOrDefault(studentId, Collections.emptyList());

                    // Calculate student statistics
                    long quizzesAttempted = studentAttempts.stream()
                            .map(a -> a.getQuiz().getId())
                            .distinct()
                            .count();

                    List<QuizAttempt> completedAttempts = studentAttempts.stream()
                            .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                            .toList();

                    long quizzesCompleted = completedAttempts.stream()
                            .map(a -> a.getQuiz().getId())
                            .distinct()
                            .count();

                    long quizzesPassed = completedAttempts.stream()
                            .filter(QuizAttempt::getIsPassed)
                            .map(a -> a.getQuiz().getId())
                            .distinct()
                            .count();

                    long quizzesFailed = quizzesCompleted - quizzesPassed;

                    double avgScore = completedAttempts.isEmpty() ? 0.0 :
                            completedAttempts.stream()
                                    .mapToDouble(QuizAttempt::getScore)
                                    .average()
                                    .orElse(0.0);

                    double avgPercentage = completedAttempts.isEmpty() ? 0.0 :
                            completedAttempts.stream()
                                    .mapToDouble(QuizAttempt::getPercentage)
                                    .average()
                                    .orElse(0.0);

                    double overallPassRate = quizzesCompleted > 0 ?
                            (quizzesPassed * 100.0 / quizzesCompleted) : 0.0;

                    // Build quiz results for this student
                    Map<Long, List<QuizAttempt>> attemptsByQuiz = studentAttempts.stream()
                            .collect(Collectors.groupingBy(a -> a.getQuiz().getId()));

                    List<StudentQuizResultResponse.QuizResultItem> quizResults = quizzes.stream()
                            .map(quiz -> {
                                List<QuizAttempt> quizAttempts = attemptsByQuiz.getOrDefault(quiz.getId(), Collections.emptyList());

                                if (quizAttempts.isEmpty()) {
                                    return StudentQuizResultResponse.QuizResultItem.builder()
                                            .quizId(quiz.getId())
                                            .quizTitle(quiz.getTitle())
                                            .totalAttempts(0)
                                            .bestAttemptNumber(null)
                                            .bestScore(0.0)
                                            .bestPercentage(0.0)
                                            .isPassed(false)
                                            .averageScore(0.0)
                                            .averagePercentage(0.0)
                                            .build();
                                }

                                // Find best attempt
                                QuizAttempt bestAttempt = quizAttempts.stream()
                                        .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                                        .max(Comparator.comparing(QuizAttempt::getScore))
                                        .orElse(null);

                                List<QuizAttempt> completedQuizAttempts = quizAttempts.stream()
                                        .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                                        .toList();

                                double quizAvgScore = completedQuizAttempts.isEmpty() ? 0.0 :
                                        completedQuizAttempts.stream()
                                                .mapToDouble(QuizAttempt::getScore)
                                                .average()
                                                .orElse(0.0);

                                double quizAvgPercentage = completedQuizAttempts.isEmpty() ? 0.0 :
                                        completedQuizAttempts.stream()
                                                .mapToDouble(QuizAttempt::getPercentage)
                                                .average()
                                                .orElse(0.0);

                                return StudentQuizResultResponse.QuizResultItem.builder()
                                        .quizId(quiz.getId())
                                        .quizTitle(quiz.getTitle())
                                        .totalAttempts(quizAttempts.size())
                                        .bestAttemptNumber(bestAttempt != null ? bestAttempt.getAttemptNumber() : null)
                                        .bestScore(bestAttempt != null ? bestAttempt.getScore() : 0.0)
                                        .bestPercentage(bestAttempt != null ? bestAttempt.getPercentage() : 0.0)
                                        .isPassed(bestAttempt != null && bestAttempt.getIsPassed())
                                        .averageScore(Math.round(quizAvgScore * 100.0) / 100.0)
                                        .averagePercentage(Math.round(quizAvgPercentage * 100.0) / 100.0)
                                        .build();
                            })
                            .collect(Collectors.toList());

                    return StudentQuizResultResponse.builder()
                            .studentId(studentId)
                            .studentName(student.getFullName())
                            .studentEmail(student.getEmail())
                            .totalQuizzes(quizzes.size())
                            .quizzesAttempted((int) quizzesAttempted)
                            .quizzesCompleted((int) quizzesCompleted)
                            .quizzesPassed((int) quizzesPassed)
                            .quizzesFailed((int) quizzesFailed)
                            .averageScore(Math.round(avgScore * 100.0) / 100.0)
                            .averagePercentage(Math.round(avgPercentage * 100.0) / 100.0)
                            .overallPassRate(Math.round(overallPassRate * 100.0) / 100.0)
                            .quizResults(quizResults)
                            .build();
                })
                .collect(Collectors.toList());

        log.info("Retrieved quiz results for {} students", results.size());
        return results;
    }

    @Transactional(readOnly = true)
    public StudentQuizHistoryResponse getStudentQuizHistory(Long courseId, Long studentId) {
        log.info("Getting quiz history for student {} in course {}", studentId, courseId);

        // Check permission
        checkTeacherOrAdminPermission(courseId);

        // Verify course exists
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Verify student exists
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // Verify student is enrolled in course
        if (!enrollmentRepository.existsByCourseIdAndStudentIdAndStatus(
                courseId, studentId, Enrollment.Status.APPROVED)) {
            throw new AppException(ErrorCode.STUDENT_NOT_ENROLLED);
        }

        // Get all attempts for this student in this course
        List<QuizAttempt> attempts = quizAttemptRepository.findAllByCourseIdAndStudentId(courseId, studentId);

        // Calculate statistics
        int totalAttempts = attempts.size();
        List<QuizAttempt> completedAttempts = attempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                .toList();

        int completedCount = completedAttempts.size();
        int passedCount = (int) completedAttempts.stream()
                .filter(QuizAttempt::getIsPassed)
                .count();
        int failedCount = completedCount - passedCount;

        double avgScore = completedAttempts.isEmpty() ? 0.0 :
                completedAttempts.stream()
                        .mapToDouble(QuizAttempt::getScore)
                        .average()
                        .orElse(0.0);

        double avgPercentage = completedAttempts.isEmpty() ? 0.0 :
                completedAttempts.stream()
                        .mapToDouble(QuizAttempt::getPercentage)
                        .average()
                        .orElse(0.0);

        double highestScore = completedAttempts.isEmpty() ? 0.0 :
                completedAttempts.stream()
                        .mapToDouble(QuizAttempt::getScore)
                        .max()
                        .orElse(0.0);

        double lowestScore = completedAttempts.isEmpty() ? 0.0 :
                completedAttempts.stream()
                        .mapToDouble(QuizAttempt::getScore)
                        .min()
                        .orElse(0.0);

        // Map to response DTOs (no additional queries - use loaded data)
        List<QuizAttemptResponse> attemptResponses = attempts.stream()
                .map(quizAttemptMapper::toAttemptResponse)
                .collect(Collectors.toList());

        return StudentQuizHistoryResponse.builder()
                .studentId(studentId)
                .studentName(student.getFullName())
                .studentEmail(student.getEmail())
                .courseId(courseId)
                .courseName(course.getTitle())
                .totalAttempts(totalAttempts)
                .completedAttempts(completedCount)
                .passedAttempts(passedCount)
                .failedAttempts(failedCount)
                .averageScore(Math.round(avgScore * 100.0) / 100.0)
                .averagePercentage(Math.round(avgPercentage * 100.0) / 100.0)
                .highestScore(Math.round(highestScore * 100.0) / 100.0)
                .lowestScore(Math.round(lowestScore * 100.0) / 100.0)
                .attempts(attemptResponses)
                .build();
    }
}
