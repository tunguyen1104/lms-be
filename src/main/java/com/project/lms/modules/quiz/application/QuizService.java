package com.project.lms.modules.quiz.application;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.course.domain.LessonRepository;
import com.project.lms.modules.quiz.api.dto.*;
import com.project.lms.modules.quiz.domain.*;
import com.project.lms.modules.quiz.mapper.QuizMapper;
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

import java.util.List;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class QuizService {

    QuizRepository quizRepository;
    QuestionRepository questionRepository;
    AnswerRepository answerRepository;
    QuizMapper quizMapper;
    AuthenticationFacade authenticationFacade;
    LessonRepository lessonRepository;
    CourseRepository courseRepository;

    private void checkQuizPermission(Quiz quiz) {
        Course course = courseRepository.findById(quiz.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        User currentUser = authenticationFacade.getAuthenticatedUser();
        boolean isAdmin = currentUser.getRole().getName().equals(UserRole.ADMIN.name());
        if (!isAdmin && !currentUser.getId().equals(course.getTeacherId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private void createAnswersForQuestion(Question question, List<AnswerRequest> answerRequests) {
        if (answerRequests != null && !answerRequests.isEmpty()) {
            int answerOrder = 1;
            for (AnswerRequest ar : answerRequests) {
                Answer answer = quizMapper.toAnswerEntity(ar);
                answer.setQuestion(question);
                answer.setOrderIndex(answerOrder++);
                answerRepository.save(answer);
            }
        }
    }

    @Transactional
    public QuizDetailResponse createQuiz(QuizCreationRequest request) {
        log.info("Creating quiz: {}", request.getTitle());

        lessonRepository.findById(request.getLessonId())
                    .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        if (quizRepository.existsByTitleIgnoreCase(request.getTitle())) {
            throw new AppException(ErrorCode.QUIZ_TITLE_ALREADY_EXISTS);
        }

        Quiz quiz = quizMapper.toEntity(request);
        this.checkQuizPermission(quiz);

        // Save quiz first
        Quiz savedQuiz = quizRepository.save(quiz);
        log.info("Quiz saved with ID: {}", savedQuiz.getId());

        // Create questions with answers
        if (request.getQuestions() != null && !request.getQuestions().isEmpty()) {
            int questionOrder = 1;
            for (QuestionRequest qr : request.getQuestions()) {
                Question question = quizMapper.toQuestionEntity(qr);
                question.setQuiz(savedQuiz);
                question.setOrderIndex(questionOrder++);
                
                Question savedQuestion = questionRepository.save(question);
                log.debug("Question saved with ID: {}", savedQuestion.getId());

                // Create answers
                createAnswersForQuestion(savedQuestion, qr.getAnswers());
            }
        }

        // Reload with questions
        Quiz reloadedQuiz = quizRepository.findByIdWithQuestionsAndAnswer(savedQuiz.getId())
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        log.info("Quiz created successfully: {}", reloadedQuiz.getId());
        return quizMapper.toDetailResponse(reloadedQuiz);
    }
}
