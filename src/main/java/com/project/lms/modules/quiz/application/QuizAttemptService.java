package com.project.lms.modules.quiz.application;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.quiz.api.dto.response.QuizResponse;
import com.project.lms.modules.quiz.api.dto.request.QuizAttemptAnswerRequest;
import com.project.lms.modules.quiz.api.dto.request.ReviewQuizAttemptRequest;
import com.project.lms.modules.quiz.api.dto.request.SaveProgressRequest;
import com.project.lms.modules.quiz.api.dto.request.SubmitQuizRequest;
import com.project.lms.modules.quiz.api.dto.response.*;
import com.project.lms.modules.quiz.domain.*;
import com.project.lms.modules.quiz.mapper.QuizAttemptMapper;
import com.project.lms.modules.quiz.mapper.QuizMapper;
import com.project.lms.modules.user.domain.User;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.user.domain.UserRole;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class QuizAttemptService {

    QuizAttemptRepository quizAttemptRepository;
    QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    QuizRepository quizRepository;
    AnswerRepository answerRepository;
    EnrollmentRepository enrollmentRepository;
    QuizAttemptMapper quizAttemptMapper;
    QuizMapper quizMapper;
    CourseRepository courseRepository;
    AuthenticationFacade authenticationFacade;

    /**
     * Start a new quiz attempt
     * If enrollmentId is not provided, it will be automatically resolved from authenticated user and quiz's courseId
     */
    @Transactional
    public StartQuizResponse startQuiz(Long quizId) {
        // Get quiz with questions
        Quiz quiz = quizRepository.findByIdWithQuestionsAndAnswer(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));
        if (!quiz.getIsActive()) {
            throw new AppException(ErrorCode.QUIZ_NOT_ACTIVE);
        }

        // Get current user
        User currentUser = authenticationFacade.getAuthenticatedUser();

        Enrollment enrollment = enrollmentRepository.findByCourseIdAndStudentIdAndStatus(
                    quiz.getCourseId(), 
                    currentUser.getId(), 
                    Enrollment.Status.APPROVED
            ).orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        // Check quiz availability time
        LocalDateTime now = LocalDateTime.now();
        if (quiz.getStartTime() != null && now.isBefore(quiz.getStartTime())) {
            throw new AppException(ErrorCode.QUIZ_NOT_STARTED);
        }
        if (quiz.getEndTime() != null && now.isAfter(quiz.getEndTime())) {
            throw new AppException(ErrorCode.QUIZ_EXPIRED);
        }

        // Check for existing in-progress attempt
        QuizAttempt existingAttempt = quizAttemptRepository
                .findByQuizAndEnrollmentAndStatus(quizId, enrollment.getId(), AttemptStatus.IN_PROGRESS)
                .orElse(null);

        if (existingAttempt != null) {
            // Return existing attempt
            List<Question> questions = new ArrayList<>(quiz.getQuestions());
            if (quiz.getShuffleQuestions()) {
                Collections.shuffle(questions);
            }
            existingAttempt.setUpdatedAt(LocalDateTime.now());
            return quizAttemptMapper.toStartQuizResponse(existingAttempt, questions);
        }

        // Check max attempts
        if (quiz.getMaxAttempts() != null && quiz.getMaxAttempts() != -1) {
            Long attemptCount = quizAttemptRepository.countByQuizAndEnrollment(quizId, enrollment.getId());
            if (attemptCount >= quiz.getMaxAttempts()) {
                throw new AppException(ErrorCode.MAX_ATTEMPTS_REACHED);
            }
        }

        // Get next attempt number
        Integer nextAttemptNumber = quizAttemptRepository.findMaxAttemptNumber(quizId, enrollment.getId()) + 1;

        // Create new attempt
        QuizAttempt newAttempt = QuizAttempt.builder()
                .quiz(quiz)
                .enrollment(enrollment)
                .attemptNumber(nextAttemptNumber)
                .startedAt(LocalDateTime.now())
                .status(AttemptStatus.IN_PROGRESS)
                .score(0.0)
                .percentage(0.0)
                .isPassed(false)
                .totalQuestions(quiz.getQuestions().size())
                .correctAnswers(0)
                .incorrectAnswers(0)
                .unansweredQuestions(quiz.getQuestions().size())
                .timeSpentSeconds(0)
                .isReviewed(false)
                .build();
        newAttempt.setUpdatedAt(LocalDateTime.now());
        newAttempt = quizAttemptRepository.save(newAttempt);

        // Prepare questions (shuffle if needed)
        List<Question> questions = new ArrayList<>(quiz.getQuestions());
        if (quiz.getShuffleQuestions()) {
            Collections.shuffle(questions);
        }

        return quizAttemptMapper.toStartQuizResponse(newAttempt, questions);
    }

    /**
     * Get attempt history for a quiz
     * Automatically resolves enrollment from authenticated user and quiz's courseId
     */
    @Transactional(readOnly = true)
    public List<QuizAttemptResponse> getAttemptHistory(Long quizId) {
        // Get current user
        User currentUser = authenticationFacade.getAuthenticatedUser();

        // Verify quiz exists
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Get enrollment for current user and quiz's course
        Enrollment enrollment = enrollmentRepository.findByCourseIdAndStudentIdAndStatus(
                quiz.getCourseId(),
                currentUser.getId(),
                Enrollment.Status.APPROVED
        ).orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        // Get all attempts
        List<QuizAttempt> attempts = quizAttemptRepository.findAllByQuizAndEnrollment(quizId, enrollment.getId());

        return attempts.stream()
                .map(quizAttemptMapper::toAttemptResponse)
                .collect(Collectors.toList());
    }

    /**
     * Submit quiz attempt
     */
    @Transactional
    public QuizSubmitResultResponse submitQuiz(SubmitQuizRequest request) {
        // Get attempt with full details
        QuizAttempt attempt = quizAttemptRepository.findByIdWithDetails(request.getAttemptId())
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_ATTEMPT_NOT_FOUND));

        // Check if already submitted
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new AppException(ErrorCode.QUIZ_ALREADY_SUBMITTED);
        }

        // Get quiz with questions and answers
        Quiz quiz = quizRepository.findByIdWithQuestionsAndAnswer(attempt.getQuiz().getId())
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Check time limit
        long minutesSpent = Duration.between(attempt.getUpdatedAt(), LocalDateTime.now()).toMinutes() + attempt.getTimeSpentSeconds() / 60;
        if (quiz.getTimeLimitMinutes() != null) {
            if (minutesSpent > quiz.getTimeLimitMinutes()) {
                throw new AppException(ErrorCode.TIME_LIMIT_EXCEEDED);
            }
        }

        // Process answers and calculate score
        List<QuizAttemptAnswer> attemptAnswers = new ArrayList<>();
        int correctCount = 0;
        int incorrectCount = 0;
        double totalScore = 0.0;
        double earnedScore = 0.0;

        // Collect all answer IDs
        List<Long> answerIds = request.getAnswers().stream()
                .map(QuizAttemptAnswerRequest::getSelectedAnswerId)
                .collect(Collectors.toList());

        // Fetch all answers with question
        List<Answer> selectedAnswers = answerRepository.findAllByIdWithQuestion(answerIds);
        
        // Create map for quick lookup
        Map<Long, Answer> answerMap = selectedAnswers.stream()
                .collect(Collectors.toMap(Answer::getId, answer -> answer));

        for (Question question : quiz.getQuestions()) {
            totalScore += question.getPoints();

            // Find student's answer for this question
            QuizAttemptAnswerRequest studentAnswer = request.getAnswers().stream()
                    .filter(ans -> ans.getQuestionId().equals(question.getId()))
                    .findFirst()
                    .orElse(null);

            if (studentAnswer != null) {
                // Get answer from map (already fetched)
                Answer selectedAnswer = answerMap.get(studentAnswer.getSelectedAnswerId());
                
                if (selectedAnswer == null) {
                    throw new AppException(ErrorCode.ANSWER_NOT_FOUND);
                }

                if (!selectedAnswer.getQuestion().getId().equals(question.getId())) {
                    throw new AppException(ErrorCode.INVALID_ANSWER_FOR_QUESTION);
                }

                // Calculate points
                boolean isCorrect = selectedAnswer.getIsCorrect();
                double pointsEarned = isCorrect ? question.getPoints() : 0.0;

                if (isCorrect) {
                    correctCount++;
                    earnedScore += pointsEarned;
                } else {
                    incorrectCount++;
                }

                // Create attempt answer
                QuizAttemptAnswer attemptAnswer = QuizAttemptAnswer.builder()
                        .attempt(attempt)
                        .question(question)
                        .selectedAnswer(selectedAnswer)
                        .isCorrect(isCorrect)
                        .pointsEarned(pointsEarned)
                        .build();

                attemptAnswers.add(attemptAnswer);
            }
        }

        // Save all attempt answers
        quizAttemptAnswerRepository.saveAll(attemptAnswers);

        // Calculate statistics
        int unansweredCount = quiz.getQuestions().size() - attemptAnswers.size();
        double percentage = totalScore > 0 ? (earnedScore / totalScore) * 100 : 0.0;
        boolean isPassed = quiz.getPassingPercentage() != null && percentage >= quiz.getPassingPercentage();

        // Update attempt
        attempt.setSubmittedAt(LocalDateTime.now());
        attempt.setCompletedAt(LocalDateTime.now());
        attempt.setStatus(AttemptStatus.COMPLETED);
        attempt.setScore(earnedScore);
        attempt.setPercentage(percentage);
        attempt.setIsPassed(isPassed);
        attempt.setCorrectAnswers(correctCount);
        attempt.setIncorrectAnswers(incorrectCount);
        attempt.setUnansweredQuestions(unansweredCount);
        attempt.setTimeSpentSeconds((int) minutesSpent * 60);

        quizAttemptRepository.save(attempt);

        // Calculate remaining attempts
        Long totalAttempts = quizAttemptRepository.countByQuizAndEnrollment(quiz.getId(), attempt.getEnrollment().getId());
        Integer remainingAttempts = null;
        boolean canRetake = false;

        if (quiz.getMaxAttempts() != null) {
            if (quiz.getMaxAttempts() == -1) {
                canRetake = true;
                remainingAttempts = -1; // Unlimited
            } else {
                remainingAttempts = quiz.getMaxAttempts() - totalAttempts.intValue();
                canRetake = remainingAttempts > 0;
            }
        }

        return quizAttemptMapper.toSubmitResultResponse(attempt, totalScore, canRetake, remainingAttempts);
    }

    /**
     * Get highest score for a quiz
     * Automatically resolves enrollment from authenticated user and quiz's courseId
     */
    @Transactional(readOnly = true)
    public QuizAttemptResponse getHighestScore(Long quizId) {
        // Get current user
        User currentUser = authenticationFacade.getAuthenticatedUser();

        // Verify quiz exists
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Get enrollment for current user and quiz's course
        Enrollment enrollment = enrollmentRepository.findByCourseIdAndStudentIdAndStatus(
                quiz.getCourseId(),
                currentUser.getId(),
                Enrollment.Status.APPROVED
        ).orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        // Get highest score attempt
        QuizAttempt highestAttempt = quizAttemptRepository
                .findHighestScoreAttempt(quizId, enrollment.getId())
                .orElse(null);

        if (highestAttempt == null) {
            return null;
        }

        return quizAttemptMapper.toAttemptResponse(highestAttempt);
    }

    /**
     * Get attempt detail (for review)
     */
    @Transactional(readOnly = true)
    public QuizAttemptDetailResponse getAttemptDetail(Long attemptId) {
        // Get attempt with full details (all attemptAnswers, questions, answers)
        QuizAttempt attempt = quizAttemptRepository.findByIdWithFullDetailsForReview(attemptId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_ATTEMPT_NOT_FOUND));

        return quizAttemptMapper.toDetailResponse(attempt);
    }

    @Transactional
    public void saveQuizProgress(Long attemptId, SaveProgressRequest request) {
        log.info("Saving progress for quiz attempt: {} with {} answers", attemptId, request.getAnswers().size());

        QuizAttempt attempt = quizAttemptRepository.findByIdWithDetails(attemptId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_ATTEMPT_NOT_FOUND));

        // Verify current user is the owner
        User currentUser = authenticationFacade.getAuthenticatedUser();
        if (!attempt.getEnrollment().getStudent().getId().equals(currentUser.getId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        // Only in-progress attempts can save progress
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new AppException(ErrorCode.INVALID_QUIZ_ATTEMPT_STATUS);
        }

        // Get quiz with questions (use optimized query without answers)
        Quiz quiz = quizRepository.findByIdWithQuestions(attempt.getQuiz().getId())
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Check time limit (calculate total elapsed time from start)
        long totalSecondsSpent = attempt.getTimeSpentSeconds() + Duration.between(attempt.getUpdatedAt(), LocalDateTime.now()).toSeconds();

        if (quiz.getTimeLimitMinutes() != null) {
            long limitInSeconds = quiz.getTimeLimitMinutes() * 60;
            if (totalSecondsSpent > limitInSeconds) {
                throw new AppException(ErrorCode.TIME_LIMIT_EXCEEDED);
            }
        }
        // Update time spent (total elapsed time from start to now)
        attempt.setTimeSpentSeconds((int) totalSecondsSpent);

        List<Long> validQuestionIds = quiz.getQuestions().stream()
                .map(Question::getId)
                .toList();

        for (SaveProgressRequest.AnswerProgress answerProgress : request.getAnswers()) {
            if (!validQuestionIds.contains(answerProgress.getQuestionId())) {
                throw new AppException(ErrorCode.QUESTION_NOT_IN_QUIZ);
            }
        }

        // Fetch all existing attempt answers in one query
        List<QuizAttemptAnswer> existingAnswers = quizAttemptAnswerRepository
                .findAllByAttemptIdWithDetails(attemptId);

        Map<Long, QuizAttemptAnswer> existingAnswerMap = existingAnswers.stream()
                .collect(Collectors.toMap(
                    aa -> aa.getQuestion().getId(),
                    aa -> aa
                ));

        // Collect answer IDs to fetch
        List<Long> answerIdsToFetch = request.getAnswers().stream()
                .map(SaveProgressRequest.AnswerProgress::getSelectedAnswerId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());

        // Fetch all answers in one query
        Map<Long, Answer> answerMap = answerIdsToFetch.isEmpty() 
            ? Collections.emptyMap()
            : answerRepository.findAllById(answerIdsToFetch).stream()
                .collect(Collectors.toMap(Answer::getId, answer -> answer));

        // Create question map for quick lookup
        Map<Long, Question> questionMap = quiz.getQuestions().stream()
                .collect(Collectors.toMap(Question::getId, q -> q));

        // Batch processing: collect all operations
        List<QuizAttemptAnswer> answersToSave = new ArrayList<>();
        List<QuizAttemptAnswer> answersToDelete = new ArrayList<>();

        for (SaveProgressRequest.AnswerProgress answerProgress : request.getAnswers()) {
            Long questionId = answerProgress.getQuestionId();
            Long selectedAnswerId = answerProgress.getSelectedAnswerId();

            Question question = questionMap.get(questionId);
            QuizAttemptAnswer existingAnswer = existingAnswerMap.get(questionId);

            if (selectedAnswerId == null) {
                // Student cleared their selection
                if (existingAnswer != null) {
                    answersToDelete.add(existingAnswer);
                }
            } else {
                // Get answer from fetched map
                Answer selectedAnswer = answerMap.get(selectedAnswerId);
                if (selectedAnswer == null) {
                    throw new AppException(ErrorCode.ANSWER_NOT_FOUND);
                }

                // Verify answer belongs to question (use cached question from map)
                if (!selectedAnswer.getQuestion().getId().equals(questionId)) {
                    throw new AppException(ErrorCode.INVALID_ANSWER_FOR_QUESTION);
                }

                if (existingAnswer == null) {
                    // Create new answer
                    QuizAttemptAnswer newAnswer = QuizAttemptAnswer.builder()
                            .attempt(attempt)
                            .question(question)
                            .selectedAnswer(selectedAnswer)
                            .isCorrect(selectedAnswer.getIsCorrect())
                            .pointsEarned(selectedAnswer.getIsCorrect() ? question.getPoints() : 0.0)
                            .build();
                    answersToSave.add(newAnswer);
                } else {
                    // Update existing answer
                    existingAnswer.setSelectedAnswer(selectedAnswer);
                    existingAnswer.setIsCorrect(selectedAnswer.getIsCorrect());
                    existingAnswer.setPointsEarned(selectedAnswer.getIsCorrect() ? question.getPoints() : 0.0);
                    answersToSave.add(existingAnswer);
                }
            }
        }

        // Batch save/delete operations
        if (!answersToDelete.isEmpty()) {
            quizAttemptAnswerRepository.deleteAll(answersToDelete);
            log.debug("Deleted {} answer selections", answersToDelete.size());
        }

        if (!answersToSave.isEmpty()) {
            quizAttemptAnswerRepository.saveAll(answersToSave);
            log.debug("Saved {} answer selections", answersToSave.size());
        }

        quizAttemptRepository.save(attempt);
        log.info("Progress saved successfully for quiz attempt: {}", attemptId);
    }

    /**
     * Get all attempts for a quiz (Teacher/Admin)
     * Shows detailed attempt information for all students
     */
    @Transactional(readOnly = true)
    public List<QuizAttemptDetailResponse> getAllAttemptsForQuiz(Long quizId) {
        log.info("Getting all attempts for quiz: {}", quizId);
        // Verify quiz exists and check teacher/admin permission for the course
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole() != null ? currentUser.getRole().getName().toUpperCase() : null;

        if (!UserRole.ADMIN.name().equals(roleName)) {
            if (UserRole.TEACHER.name().equals(roleName)) {
                // load course and verify teacher owns it
                Course course = courseRepository.findById(quiz.getCourseId())
                        .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

                boolean isOwner = course.getTeacherId().equals(currentUser.getId());

                if (!isOwner) {
                    throw new AppException(ErrorCode.FORBIDDEN);
                }
            } else {
                throw new AppException(ErrorCode.FORBIDDEN);
            }
        }

        // Get all attempts with full details
        List<QuizAttempt> attempts = quizAttemptRepository.findAllByQuizIdWithDetails(quizId);

        return attempts.stream()
                .map(quizAttemptMapper::toDetailResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get available quizzes for student in a course
     * Returns only quizzes that student has NOT completed yet (no COMPLETED attempts)
     */
    @Transactional(readOnly = true)
    public List<QuizResponse> getAvailableQuizzes(Long courseId) {
        log.info("Getting available quizzes for course: {}", courseId);

        User currentUser = authenticationFacade.getAuthenticatedUser();

        // Verify enrollment
        Enrollment enrollment = enrollmentRepository.findByCourseIdAndStudentIdAndStatus(
                        courseId, currentUser.getId(), Enrollment.Status.APPROVED)
                .orElseThrow(() -> new AppException(ErrorCode.STUDENT_NOT_ENROLLED));

        // Get all active quizzes in course
        List<Quiz> allQuizzes = quizRepository.findAllByCourseIdWithQuestions(courseId).stream()
                .filter(Quiz::getIsActive)
                .toList();

        // Get all attempts for this student
        List<QuizAttempt> allAttempts = quizAttemptRepository.findByEnrollmentId(enrollment.getId());
        
        // Get set of quiz IDs that have COMPLETED attempts
        java.util.Set<Long> completedQuizIds = allAttempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                .map(a -> a.getQuiz().getId())
                .collect(Collectors.toSet());

        // Filter: return only quizzes WITHOUT any COMPLETED attempts
        return allQuizzes.stream()
                .filter(quiz -> !completedQuizIds.contains(quiz.getId()))
                .map(quizMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void reviewQuizAttempt(Long attemptId, ReviewQuizAttemptRequest reviewQuizAttemptRequest) {
        log.info("Reviewing quiz attempt: {}", attemptId);

        // Get attempt with details
        QuizAttempt attempt = quizAttemptRepository.findByIdWithDetails(attemptId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_ATTEMPT_NOT_FOUND));

        // Check if attempt is completed
        if (attempt.getStatus() != AttemptStatus.COMPLETED) {
            throw new AppException(ErrorCode.QUIZ_ATTEMPT_IN_PROGRESS);
        }

        // Get current user (teacher/admin)
        User currentUser = authenticationFacade.getAuthenticatedUser();

        // Check permission - Teacher can only review their own course's quizzes
        Quiz quiz = quizRepository.findByIdWithQuestions(attempt.getQuiz().getId())
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        if (!currentUser.getRole().getName().equals(UserRole.ADMIN.name())) {
            // Verify teacher owns this course
            Course course = courseRepository.findById(quiz.getCourseId())
                    .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

            if (!course.getTeacherId().equals(currentUser.getId())) {
                throw new AppException(ErrorCode.FORBIDDEN);
            }
        }

        // Update review information
        attempt.setTeacherFeedback(reviewQuizAttemptRequest.getTeacherFeedback());
        attempt.setIsReviewed(reviewQuizAttemptRequest.getIsReviewed());
        attempt.setReviewedBy(currentUser.getId());

        // If adjusted score is provided, update score and recalculate percentage
        if (reviewQuizAttemptRequest.getAdjustedScore() != null) {
            double maxScore = quiz.getQuestions().stream()
                    .mapToDouble(Question::getPoints)
                    .sum();

            // Validate adjusted score
            if (reviewQuizAttemptRequest.getAdjustedScore() < 0 || reviewQuizAttemptRequest.getAdjustedScore() > maxScore) {
                throw new AppException(ErrorCode.INVALID_REQUEST);
            }

            attempt.setScore(reviewQuizAttemptRequest.getAdjustedScore());

            // Recalculate percentage and passed status
            double percentage = maxScore > 0 ? (reviewQuizAttemptRequest.getAdjustedScore() / maxScore) * 100 : 0.0;
            attempt.setPercentage(percentage);

            boolean isPassed = quiz.getPassingPercentage() != null && percentage >= quiz.getPassingPercentage();
            attempt.setIsPassed(isPassed);
        }

        quizAttemptRepository.save(attempt);
        log.info("Quiz attempt {} reviewed successfully by {}", attemptId, currentUser.getId());
    }
}
