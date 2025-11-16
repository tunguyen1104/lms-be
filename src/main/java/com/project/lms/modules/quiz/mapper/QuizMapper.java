package com.project.lms.modules.quiz.mapper;

import com.project.lms.modules.quiz.api.dto.request.*;
import com.project.lms.modules.quiz.api.dto.response.AnswerResponse;
import com.project.lms.modules.quiz.api.dto.response.QuestionResponse;
import com.project.lms.modules.quiz.api.dto.response.QuizDetailResponse;
import com.project.lms.modules.quiz.api.dto.response.QuizResponse;
import com.project.lms.modules.quiz.domain.Answer;
import com.project.lms.modules.quiz.domain.Question;
import com.project.lms.modules.quiz.domain.Quiz;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class QuizMapper {

    public QuizResponse toResponse(Quiz quiz) {
        if (quiz == null) {
            return null;
        }

        return QuizResponse.builder()
                .id(quiz.getId())
                .title(quiz.getTitle())
                .description(quiz.getDescription())
                .quizType(quiz.getQuizType())
                .courseId(quiz.getCourseId())
                .lessonId(quiz.getLessonId())
                .startTime(quiz.getStartTime())
                .endTime(quiz.getEndTime())
                .maxAttempts(quiz.getMaxAttempts())
                .scoringMethod(quiz.getScoringMethod())
                .passingPercentage(quiz.getPassingPercentage())
                .timeLimitMinutes(quiz.getTimeLimitMinutes())
                .isActive(quiz.getIsActive())
                .shuffleQuestions(quiz.getShuffleQuestions())
                .shuffleAnswers(quiz.getShuffleAnswers())
                .showResults(quiz.getShowResults())
                .showCorrectAnswers(quiz.getShowCorrectAnswers())
                .questionCount(quiz.getQuestions() != null ? quiz.getQuestions().size() : 0)
                .totalPoints(calculateTotalPoints(quiz))
                .createdAt(quiz.getCreatedAt())
                .updatedAt(quiz.getUpdatedAt())
                .build();
    }

    public QuizDetailResponse toDetailResponse(Quiz quiz) {
        if (quiz == null) {
            return null;
        }

        List<QuestionResponse> questionResponses = null;
        if (quiz.getQuestions() != null) {
            questionResponses = quiz.getQuestions().stream()
                    .map(this::toQuestionResponse)
                    .collect(Collectors.toList());
        }

        return QuizDetailResponse.builder()
                .id(quiz.getId())
                .title(quiz.getTitle())
                .description(quiz.getDescription())
                .quizType(quiz.getQuizType())
                .courseId(quiz.getCourseId())
                .courseName(null)
                .lessonId(quiz.getLessonId())
                .lessonTitle(null)
                .startTime(quiz.getStartTime())
                .endTime(quiz.getEndTime())
                .maxAttempts(quiz.getMaxAttempts())
                .scoringMethod(quiz.getScoringMethod())
                .passingPercentage(quiz.getPassingPercentage())
                .timeLimitMinutes(quiz.getTimeLimitMinutes())
                .isActive(quiz.getIsActive())
                .shuffleQuestions(quiz.getShuffleQuestions())
                .shuffleAnswers(quiz.getShuffleAnswers())
                .showResults(quiz.getShowResults())
                .showCorrectAnswers(quiz.getShowCorrectAnswers())
                .questions(questionResponses)
                .questionCount(quiz.getQuestions() != null ? quiz.getQuestions().size() : 0)
                .totalPoints(calculateTotalPoints(quiz))
                .createdAt(quiz.getCreatedAt())
                .updatedAt(quiz.getUpdatedAt())
                .build();
    }

    public QuestionResponse toQuestionResponse(Question question) {
        if (question == null) {
            return null;
        }

        List<AnswerResponse> answerResponses = null;
        if (question.getAnswers() != null) {
            answerResponses = question.getAnswers().stream()
                    .map(this::toAnswerResponse)
                    .collect(Collectors.toList());
        }

        return QuestionResponse.builder()
                .id(question.getId())
                .type(question.getType())
                .questionText(question.getQuestionText())
                .orderIndex(question.getOrderIndex())
                .points(question.getPoints())
                .explanation(question.getExplanation())
                .answers(answerResponses)
                .build();
    }

    public AnswerResponse toAnswerResponse(Answer answer) {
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

    public Quiz toEntity(QuizCreationRequest request) {
        if (request == null) {
            return null;
        }

        return Quiz.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .quizType(request.getType())
                .courseId(request.getCourseId())
                .lessonId(request.getLessonId())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .maxAttempts(request.getMaxAttempts())
                .scoringMethod(request.getScoringMethod())
                .passingPercentage(request.getPassingPercentage())
                .timeLimitMinutes(request.getTimeLimitMinutes())
                .isActive(true) // Default value
                .shuffleQuestions(request.getShuffleQuestions())
                .shuffleAnswers(request.getShuffleAnswers())
                .showResults(request.getShowResults())
                .showCorrectAnswers(request.getShowCorrectAnswers())
                .build();
    }

    public Question toQuestionEntity(QuestionRequest request) {
        if (request == null) {
            return null;
        }

        return Question.builder()
                .type(request.getType())
                .questionText(request.getQuestionText())
                .points(request.getPoints())
                .explanation(request.getExplanation())
                .build();
    }

    public Answer toAnswerEntity(AnswerRequest request) {
        if (request == null) {
            return null;
        }

        return Answer.builder()
                .answerText(request.getAnswerText())
                .isCorrect(request.getIsCorrect())
                .build();
    }

    public void updateQuizFromRequest(QuizUpdateRequest request, Quiz quiz) {
        if (request == null || quiz == null) {
            return;
        }
        quiz.setTitle(request.getTitle());
        quiz.setDescription(request.getDescription());
        quiz.setStartTime(request.getStartTime());
        quiz.setEndTime(request.getEndTime());
        quiz.setMaxAttempts(request.getMaxAttempts());
        quiz.setScoringMethod(request.getScoringMethod());
        quiz.setPassingPercentage(request.getPassingPercentage());
        quiz.setTimeLimitMinutes(request.getTimeLimitMinutes());
        quiz.setShuffleQuestions(request.getShuffleQuestions());
        quiz.setShuffleAnswers(request.getShuffleAnswers());
        quiz.setShowResults(request.getShowResults());
        quiz.setShowCorrectAnswers(request.getShowCorrectAnswers());
        quiz.setIsActive(request.getIsActive());
    }

    public void updateQuestionFromRequest(QuestionUpdateRequest request, Question question) {
        if (request == null || question == null) {
            return;
        }
        question.setType(request.getType());
        question.setQuestionText(request.getQuestionText());
        question.setPoints(request.getPoints());
        question.setExplanation(request.getExplanation());
    }

    public Double calculateTotalPoints(Quiz quiz) {
        if (quiz == null || quiz.getQuestions() == null || quiz.getQuestions().isEmpty()) {
            return 0.0;
        }
        return quiz.getQuestions().stream()
                .mapToDouble(Question::getPoints)
                .sum();
    }
}
