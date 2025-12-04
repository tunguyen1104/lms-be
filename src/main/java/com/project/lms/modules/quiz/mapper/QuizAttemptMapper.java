package com.project.lms.modules.quiz.mapper;

import com.project.lms.modules.quiz.api.dto.response.AnswerResponse;
import com.project.lms.modules.quiz.api.dto.response.QuestionResponse;
import com.project.lms.modules.quiz.api.dto.response.*;
import com.project.lms.modules.quiz.domain.*;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class QuizAttemptMapper {

    /**
     * Map to StartQuizResponse
     */
    public StartQuizResponse toStartQuizResponse(QuizAttempt attempt, List<Question> questions) {
        if (attempt == null) {
            return null;
        }

        Quiz quiz = attempt.getQuiz();
        List<QuestionResponse> questionResponses = questions.stream()
                .map(this::toQuestionResponse)
                .collect(Collectors.toList());

        return StartQuizResponse.builder()
                .attemptId(attempt.getId())
                .attemptNumber(attempt.getAttemptNumber())
                .status(attempt.getStatus())
                .startedAt(attempt.getStartedAt())
                .quizId(quiz.getId())
                .quizTitle(quiz.getTitle())
                .description(quiz.getDescription())
                .timeLimitMinutes(quiz.getTimeLimitMinutes())
                .endTime(quiz.getEndTime())
                .shuffleQuestions(quiz.getShuffleQuestions())
                .shuffleAnswers(quiz.getShuffleAnswers())
                .totalQuestions(questions.size())
                .totalPoints(calculateTotalPoints(questions))
                .passingPercentage(quiz.getPassingPercentage())
                .questions(questionResponses)
                .showResults(quiz.getShowResults())
                .showCorrectAnswers(quiz.getShowCorrectAnswers())
                .build();
    }

    /**
     * Map to QuizAttemptResponse (summary)
     */
    public QuizAttemptResponse toAttemptResponse(QuizAttempt attempt) {
        if (attempt == null) {
            return null;
        }

        return QuizAttemptResponse.builder()
                .id(attempt.getId())
                .quizId(attempt.getQuiz().getId())
                .quizTitle(attempt.getQuiz().getTitle())
                .studentId(attempt.getEnrollment().getStudent().getId())
                .studentName(attempt.getEnrollment().getStudent().getFullName())
                .attemptNumber(attempt.getAttemptNumber())
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .completedAt(attempt.getCompletedAt())
                .status(attempt.getStatus())
                .score(attempt.getScore())
                .percentage(attempt.getPercentage())
                .isPassed(attempt.getIsPassed())
                .totalQuestions(attempt.getTotalQuestions())
                .correctAnswers(attempt.getCorrectAnswers())
                .incorrectAnswers(attempt.getIncorrectAnswers())
                .unansweredQuestions(attempt.getUnansweredQuestions())
                .timeSpentSeconds(attempt.getTimeSpentSeconds())
                .isReviewed(attempt.getIsReviewed())
                .teacherFeedback(attempt.getTeacherFeedback())
                .reviewedBy(attempt.getReviewedBy())
                .build();
    }

    /**
     * Map to QuizSubmitResultResponse
     */
    public QuizSubmitResultResponse toSubmitResultResponse(QuizAttempt attempt, Double totalScore, 
                                                            Boolean canRetake, Integer remainingAttempts) {
        if (attempt == null) {
            return null;
        }

        Integer durationMinutes = null;
        if (attempt.getStartedAt() != null && attempt.getCompletedAt() != null) {
            durationMinutes = (int) Duration.between(attempt.getStartedAt(), attempt.getCompletedAt()).toMinutes();
        }

        // Generate feedback message based on performance
        String feedbackMessage = generateFeedbackMessage(attempt.getPercentage(), attempt.getIsPassed());

        return QuizSubmitResultResponse.builder()
                .attemptId(attempt.getId())
                .quizId(attempt.getQuiz().getId())
                .quizTitle(attempt.getQuiz().getTitle())
                .attemptNumber(attempt.getAttemptNumber())
                .startedAt(attempt.getStartedAt())
                .completedAt(attempt.getCompletedAt())
                .durationMinutes(durationMinutes)
                .totalScore(totalScore)
                .score(attempt.getScore())
                .percentage(attempt.getPercentage())
                .isPassed(attempt.getIsPassed())
                .totalQuestions(attempt.getTotalQuestions())
                .correctAnswers(attempt.getCorrectAnswers())
                .incorrectAnswers(attempt.getIncorrectAnswers())
                .unansweredQuestions(attempt.getUnansweredQuestions())
                .canRetake(canRetake)
                .remainingAttempts(remainingAttempts)
                .feedbackMessage(feedbackMessage)
                .build();
    }

    /**
     * Generate feedback message based on performance
     */
    private String generateFeedbackMessage(Double percentage, Boolean isPassed) {
        if (percentage == null) {
            return "Quiz completed. Waiting for review.";
        }

        if (isPassed) {
            if (percentage >= 90) {
                return "Excellent! You've mastered this topic.";
            } else if (percentage >= 80) {
                return "Great job! You've passed the quiz.";
            } else {
                return "Good work! You've passed the quiz.";
            }
        } else {
            if (percentage >= 60) {
                return "You're almost there! Review the material and try again.";
            } else if (percentage >= 40) {
                return "Keep practicing! You need to improve your understanding.";
            } else {
                return "Don't give up! Review the material carefully and try again.";
            }
        }
    }

    /**
     * Map to QuizAttemptDetailResponse
     */
    public QuizAttemptDetailResponse toDetailResponse(QuizAttempt attempt) {
        if (attempt == null) {
            return null;
        }

        // Sort attempt answers by question's orderIndex to maintain quiz question order
        List<QuizAttemptAnswerDetailResponse> answerDetails = attempt.getAttemptAnswers().stream()
                .sorted((a1, a2) -> {
                    Integer order1 = a1.getQuestion().getOrderIndex();
                    Integer order2 = a2.getQuestion().getOrderIndex();
                    if (order1 == null) return 1;
                    if (order2 == null) return -1;
                    return order1.compareTo(order2);
                })
                .map(this::toAnswerDetailResponse)
                .collect(Collectors.toList());

        return QuizAttemptDetailResponse.builder()
                .id(attempt.getId())
                .quizId(attempt.getQuiz().getId())
                .quizTitle(attempt.getQuiz().getTitle())
                .studentId(attempt.getEnrollment().getStudent().getId())
                .studentName(attempt.getEnrollment().getStudent().getFullName())
                .attemptNumber(attempt.getAttemptNumber())
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .completedAt(attempt.getCompletedAt())
                .status(attempt.getStatus())
                .score(attempt.getScore())
                .percentage(attempt.getPercentage())
                .isPassed(attempt.getIsPassed())
                .totalQuestions(attempt.getTotalQuestions())
                .correctAnswers(attempt.getCorrectAnswers())
                .incorrectAnswers(attempt.getIncorrectAnswers())
                .unansweredQuestions(attempt.getUnansweredQuestions())
                .timeSpentSeconds(attempt.getTimeSpentSeconds())
                .isReviewed(attempt.getIsReviewed())
                .teacherFeedback(attempt.getTeacherFeedback())
                .reviewedBy(attempt.getReviewedBy())
                .attemptAnswers(answerDetails)
                .build();
    }

    /**
     * Map QuizAttemptAnswer to detail response
     */
    private QuizAttemptAnswerDetailResponse toAnswerDetailResponse(QuizAttemptAnswer attemptAnswer) {
        if (attemptAnswer == null) {
            return null;
        }

        Question question = attemptAnswer.getQuestion();
        List<AnswerResponse> answers = question.getAnswers().stream()
                .map(this::toAnswerResponse)
                .collect(Collectors.toList());

        return QuizAttemptAnswerDetailResponse.builder()
                .questionId(question.getId())
                .type(question.getType())
                .questionText(question.getQuestionText())
                .orderIndex(question.getOrderIndex())
                .points(question.getPoints())
                .explanation(question.getExplanation())
                .answers(answers)
                .selectedAnswerId(attemptAnswer.getSelectedAnswer() != null ? attemptAnswer.getSelectedAnswer().getId() : null)
                .selectedAnswerText(attemptAnswer.getSelectedAnswer() != null ? attemptAnswer.getSelectedAnswer().getAnswerText() : null)
                .isCorrect(attemptAnswer.getIsCorrect())
                .pointsEarned(attemptAnswer.getPointsEarned())
                .build();
    }

    /**
     * Map Question to QuestionResponse
     */
    private QuestionResponse toQuestionResponse(Question question) {
        if (question == null) {
            return null;
        }

        List<AnswerResponse> answers = question.getAnswers().stream()
                .map(this::toAnswerResponse)
                .collect(Collectors.toList());

        return QuestionResponse.builder()
                .id(question.getId())
                .type(question.getType())
                .questionText(question.getQuestionText())
                .orderIndex(question.getOrderIndex())
                .points(question.getPoints())
                .explanation(question.getExplanation())
                .answers(answers)
                .build();
    }

    /**
     * Map Answer to AnswerResponse
     */
    private AnswerResponse toAnswerResponse(Answer answer) {
        if (answer == null) {
            return null;
        }

        return AnswerResponse.builder()
                .id(answer.getId())
                .answerText(answer.getAnswerText())
                .isCorrect(answer.getIsCorrect())
                .orderIndex(answer.getOrderIndex())
                .build();
    }

    /**
     * Calculate total points from questions
     */
    private Double calculateTotalPoints(List<Question> questions) {
        if (questions == null || questions.isEmpty()) {
            return 0.0;
        }
        return questions.stream()
                .mapToDouble(Question::getPoints)
                .sum();
    }
}
