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

                    long studentsCompleted = quizCompleted.stream()
                            .map(a -> a.getEnrollment().getStudent().getId())
                            .distinct()
                            .count();

                    int studentsPassed = (int) quizCompleted.stream()
                            .filter(QuizAttempt::getIsPassed)
                            .map(a -> a.getEnrollment().getStudent().getId())
                            .distinct()
                            .count();

                    int studentsFailed = (int) (studentsCompleted - studentsPassed);

                    double quizPassRate = studentsCompleted > 0 ?
                            (studentsPassed * 100.0 / studentsCompleted) : 0.0;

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

    @Transactional(readOnly = true)
    public QuizAnalyticsResponse getQuizAnalytics(Long quizId) {
        log.info("Getting analytics for quiz: {}", quizId);

        Quiz quiz = quizRepository.findByIdWithQuestionsAndAnswer(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Check permission - Teacher can only view their own course's quizzes
        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        if (!UserRole.ADMIN.name().equals(roleName)) {
            Course course = courseRepository.findById(quiz.getCourseId())
                    .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

            if (!course.getTeacherId().equals(currentUser.getId())) {
                throw new AppException(ErrorCode.FORBIDDEN);
            }
        }

        // Get all attempts with full details
        List<QuizAttempt> allAttempts = quizAttemptRepository.findAllByQuizIdWithDetails(quizId);

        // Filter completed attempts for analysis
        List<QuizAttempt> completedAttempts = allAttempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                .toList();

        // Calculate overall statistics
        int totalAttempts = allAttempts.size();
        int completedCount = completedAttempts.size();
        
        long studentsCompleted = completedAttempts.stream()
                .map(a -> a.getEnrollment().getStudent().getId())
                .distinct()
                .count();

        int studentsPassedCount = (int) completedAttempts.stream()
                .filter(QuizAttempt::getIsPassed)
                .map(a -> a.getEnrollment().getStudent().getId())
                .distinct()
                .count();

        int studentsFailedCount = (int) (studentsCompleted - studentsPassedCount);

        // Score statistics
        List<Double> scores = completedAttempts.stream()
                .map(QuizAttempt::getScore)
                .sorted()
                .toList();

        double averageScore = scores.isEmpty() ? 0.0 :
                scores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        double highestScore = scores.isEmpty() ? 0.0 :
                scores.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);

        double lowestScore = scores.isEmpty() ? 0.0 :
                scores.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);

        double medianScore = calculateMedian(scores);
        double standardDeviation = calculateStandardDeviation(scores, averageScore);

        // Percentage statistics
        double averagePercentage = completedAttempts.isEmpty() ? 0.0 :
                completedAttempts.stream()
                        .mapToDouble(QuizAttempt::getPercentage)
                        .average()
                        .orElse(0.0);

        double passRate = studentsCompleted > 0 ?
                (studentsPassedCount * 100.0 / studentsCompleted) : 0.0;

        // Time analytics (in seconds, convert to minutes)
        List<Integer> completionTimes = completedAttempts.stream()
                .map(QuizAttempt::getTimeSpentSeconds)
                .filter(Objects::nonNull)
                .toList();

        double avgCompletionMinutes = completionTimes.isEmpty() ? 0.0 :
                completionTimes.stream().mapToInt(Integer::intValue).average().orElse(0.0) / 60.0;

        double fastestCompletionMinutes = completionTimes.isEmpty() ? 0.0 :
                completionTimes.stream().mapToInt(Integer::intValue).min().orElse(0) / 60.0;

        double slowestCompletionMinutes = completionTimes.isEmpty() ? 0.0 :
                completionTimes.stream().mapToInt(Integer::intValue).max().orElse(0) / 60.0;

        // Difficulty analysis based on pass rate
        QuizAnalyticsResponse.DifficultyLevel difficulty = estimateDifficulty(passRate);
        String difficultyReason = getDifficultyReason(passRate, averagePercentage);

        // Question analytics
        Map<Long, QuizAnalyticsResponse.QuestionAnalyticsItem> questionAnalyticsMap = 
                analyzeQuestions(quiz, completedAttempts);

        List<QuizAnalyticsResponse.QuestionAnalyticsItem> questionAnalytics = 
                new ArrayList<>(questionAnalyticsMap.values());

        // Most missed questions (sorted by incorrect rate, top 5)
        List<QuizAnalyticsResponse.QuestionAnalyticsItem> mostMissedQuestions = 
                questionAnalytics.stream()
                        .sorted(Comparator.comparing(QuizAnalyticsResponse.QuestionAnalyticsItem::getCorrectRate))
                        .limit(5)
                        .toList();

        // Performance distribution
        QuizAnalyticsResponse.PerformanceDistribution performanceDistribution = 
                calculatePerformanceDistribution(completedAttempts);

        return QuizAnalyticsResponse.builder()
                .quizId(quizId)
                .quizTitle(quiz.getTitle())
                .totalAttempts(totalAttempts)
                .completedAttempts(completedCount)
                .totalStudentsAttempted((int) studentsCompleted)
                .studentsPassedCount(studentsPassedCount)
                .studentsFailedCount(studentsFailedCount)
                .averageScore(Math.round(averageScore * 100.0) / 100.0)
                .highestScore(Math.round(highestScore * 100.0) / 100.0)
                .lowestScore(Math.round(lowestScore * 100.0) / 100.0)
                .medianScore(Math.round(medianScore * 100.0) / 100.0)
                .standardDeviation(Math.round(standardDeviation * 100.0) / 100.0)
                .averagePercentage(Math.round(averagePercentage * 100.0) / 100.0)
                .passRate(Math.round(passRate * 100.0) / 100.0)
                .averageCompletionTimeMinutes(Math.round(avgCompletionMinutes * 100.0) / 100.0)
                .fastestCompletionTimeMinutes(Math.round(fastestCompletionMinutes * 100.0) / 100.0)
                .slowestCompletionTimeMinutes(Math.round(slowestCompletionMinutes * 100.0) / 100.0)
                .estimatedDifficulty(difficulty)
                .difficultyReason(difficultyReason)
                .questionAnalytics(questionAnalytics)
                .mostMissedQuestions(mostMissedQuestions)
                .performanceDistribution(performanceDistribution)
                .build();
    }

    // Helper methods

    private double calculateMedian(List<Double> sortedScores) {
        if (sortedScores.isEmpty()) return 0.0;
        
        int size = sortedScores.size();
        if (size % 2 == 0) {
            return (sortedScores.get(size / 2 - 1) + sortedScores.get(size / 2)) / 2.0;
        } else {
            return sortedScores.get(size / 2);
        }
    }

    private double calculateStandardDeviation(List<Double> scores, double mean) {
        if (scores.size() <= 1) return 0.0;
        
        double variance = scores.stream()
                .mapToDouble(score -> Math.pow(score - mean, 2))
                .average()
                .orElse(0.0);
        
        return Math.sqrt(variance);
    }

    private QuizAnalyticsResponse.DifficultyLevel estimateDifficulty(double passRate) {
        if (passRate >= 90.0) return QuizAnalyticsResponse.DifficultyLevel.VERY_EASY;
        if (passRate >= 75.0) return QuizAnalyticsResponse.DifficultyLevel.EASY;
        if (passRate >= 50.0) return QuizAnalyticsResponse.DifficultyLevel.MODERATE;
        if (passRate >= 25.0) return QuizAnalyticsResponse.DifficultyLevel.HARD;
        return QuizAnalyticsResponse.DifficultyLevel.VERY_HARD;
    }

    private String getDifficultyReason(double passRate, double avgPercentage) {
        if (passRate >= 90.0) {
            return String.format("Very easy quiz - %.1f%% pass rate, %.1f%% average score", passRate, avgPercentage);
        } else if (passRate >= 75.0) {
            return String.format("Easy quiz - %.1f%% pass rate, %.1f%% average score", passRate, avgPercentage);
        } else if (passRate >= 50.0) {
            return String.format("Moderate difficulty - %.1f%% pass rate, %.1f%% average score", passRate, avgPercentage);
        } else if (passRate >= 25.0) {
            return String.format("Hard quiz - %.1f%% pass rate, %.1f%% average score", passRate, avgPercentage);
        } else {
            return String.format("Very hard quiz - %.1f%% pass rate, %.1f%% average score", passRate, avgPercentage);
        }
    }

    private Map<Long, QuizAnalyticsResponse.QuestionAnalyticsItem> analyzeQuestions(
            Quiz quiz, List<QuizAttempt> completedAttempts) {
        
        Map<Long, QuizAnalyticsResponse.QuestionAnalyticsItem> analyticsMap = new HashMap<>();

        // Initialize analytics for all questions
        for (Question question : quiz.getQuestions()) {
            analyticsMap.put(question.getId(), QuizAnalyticsResponse.QuestionAnalyticsItem.builder()
                    .questionId(question.getId())
                    .questionText(question.getQuestionText())
                    .totalAnswered(0)
                    .correctCount(0)
                    .incorrectCount(0)
                    .correctRate(0.0)
                    .averageTimeSpentSeconds(0.0)
                    .difficultyScore(0.0)
                    .build());
        }

        // Analyze each attempt's answers
        for (QuizAttempt attempt : completedAttempts) {
            if (attempt.getAttemptAnswers() == null) continue;

            for (QuizAttemptAnswer attemptAnswer : attempt.getAttemptAnswers()) {
                Long questionId = attemptAnswer.getQuestion().getId();
                QuizAnalyticsResponse.QuestionAnalyticsItem item = analyticsMap.get(questionId);
                
                if (item != null) {
                    item.setTotalAnswered(item.getTotalAnswered() + 1);
                    
                    if (Boolean.TRUE.equals(attemptAnswer.getIsCorrect())) {
                        item.setCorrectCount(item.getCorrectCount() + 1);
                    } else {
                        item.setIncorrectCount(item.getIncorrectCount() + 1);
                    }
                }
            }
        }

        // Calculate rates and difficulty scores
        for (QuizAnalyticsResponse.QuestionAnalyticsItem item : analyticsMap.values()) {
            if (item.getTotalAnswered() > 0) {
                double correctRate = (item.getCorrectCount() * 100.0) / item.getTotalAnswered();
                item.setCorrectRate(Math.round(correctRate * 100.0) / 100.0);
                
                // Difficulty score: inverse of correct rate (higher = harder)
                double difficultyScore = 100.0 - correctRate;
                item.setDifficultyScore(Math.round(difficultyScore * 100.0) / 100.0);
            }
        }

        return analyticsMap;
    }

    private QuizAnalyticsResponse.PerformanceDistribution calculatePerformanceDistribution(
            List<QuizAttempt> completedAttempts) {
        
        int excellent = 0;      // 90-100%
        int good = 0;           // 80-89%
        int satisfactory = 0;   // 70-79%
        int needsImprovement = 0; // 60-69%
        int poor = 0;           // < 60%

        for (QuizAttempt attempt : completedAttempts) {
            double percentage = attempt.getPercentage();
            
            if (percentage >= 90.0) {
                excellent++;
            } else if (percentage >= 80.0) {
                good++;
            } else if (percentage >= 70.0) {
                satisfactory++;
            } else if (percentage >= 60.0) {
                needsImprovement++;
            } else {
                poor++;
            }
        }

        return QuizAnalyticsResponse.PerformanceDistribution.builder()
                .excellent(excellent)
                .good(good)
                .satisfactory(satisfactory)
                .needsImprovement(needsImprovement)
                .poor(poor)
                .build();
    }
}
