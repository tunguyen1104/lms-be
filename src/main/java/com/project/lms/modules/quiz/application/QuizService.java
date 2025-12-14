package com.project.lms.modules.quiz.application;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.course.domain.Lesson;
import com.project.lms.modules.course.domain.LessonRepository;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.quiz.api.dto.request.*;
import com.project.lms.modules.quiz.api.dto.response.QuestionResponse;
import com.project.lms.modules.quiz.api.dto.response.QuizDetailResponse;
import com.project.lms.modules.quiz.api.dto.response.QuizResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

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
    EnrollmentRepository enrollmentRepository;
    QuizAttemptAnswerRepository quizAttemptAnswerRepository;
    QuizAttemptRepository quizAttemptRepository;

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

        if (quizRepository.existsByTitleIgnoreCase(request.getTitle())) {
            throw new AppException(ErrorCode.QUIZ_TITLE_ALREADY_EXISTS);
        }

        Quiz quiz = quizMapper.toEntity(request);
        this.checkQuizPermission(quiz);

        if(request.getLessonId() != null) {
            lessonRepository.findById(request.getLessonId())
                    .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));
        }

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

    @Transactional(readOnly = true)
    public List<QuizResponse> getQuizByLessonId(Long lessonId) {
        log.info("Getting quizzes by lesson ID: {}", lessonId);

        lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        List<Quiz> quizzes;
        if (UserRole.ADMIN.name().equals(roleName) || UserRole.TEACHER.name().equals(roleName)) {
            quizzes = quizRepository.findByLessonId(lessonId);
            log.debug("ADMIN/TEACHER: Found {} quizzes for lesson {}", quizzes.size(), lessonId);
        } else {
            quizzes = quizRepository.findByLessonIdAndIsActiveTrue(lessonId);
            log.debug("STUDENT: Found {} active quizzes for lesson {}", quizzes.size(), lessonId);
        }

        return quizzes.stream()
                .map(quizMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public QuizDetailResponse getQuizById(Long quizId) {
        log.info("Getting quiz by ID: {}", quizId);

        Quiz quiz = quizRepository.findByIdWithQuestionsAndAnswer(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        Course course = courseRepository.findById(quiz.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        QuizDetailResponse response = quizMapper.toDetailResponse(quiz);
        response.setCourseName(course.getTitle());

        if (quiz.getQuizType() == QuizType.LESSON_QUIZ && quiz.getLessonId() != null) {
            String lessonTitle = lessonRepository.findById(quiz.getLessonId())
                    .map(Lesson::getTitle)
                    .orElse(null);
            response.setLessonTitle(lessonTitle);
        }

        // ADMIN and TEACHER get full details with correct answers
        if (UserRole.ADMIN.name().equals(roleName) || UserRole.TEACHER.name().equals(roleName)) {
            log.debug("Returning full quiz details for ADMIN/TEACHER");
            return response;
        }

        boolean isEnrollment = enrollmentRepository.existsByCourse_IdAndStudent_Id(quiz.getCourseId(), currentUser.getId());
        // STUDENT gets quiz without correct answers (only if enrolled)
        if (UserRole.STUDENT.name().equals(roleName) && isEnrollment) {
            log.debug("Returning quiz without answers for STUDENT");

            // Remove correct answer information
            if (response.getQuestions() != null) {
                response.getQuestions().forEach(question -> {
                    if (question.getAnswers() != null) {
                        question.getAnswers().forEach(answer -> answer.setIsCorrect(null));
                    }
                    // Remove explanation before taking quiz
                    question.setExplanation(null);
                    question.setPoints(null);
                });
            }
            return response;
        }

        throw new AppException(ErrorCode.FORBIDDEN);
    }

    @Transactional(readOnly = true)
    public Page<QuizResponse> searchQuizzes(Long courseId, String title, QuizType quizType, Boolean isActive, LocalDateTime startDate,
                                            LocalDateTime endDate, int pageNumber, int pageSize) {
        log.info("Getting quizzes for course: {} with filters - quizType: {}, title: {}, isActive: {}, startDate: {}, endDate: {}," +
                "pageNumber: {}," + "pageSize: {}", courseId, quizType, title, isActive, startDate, endDate, pageNumber, pageSize);

        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        // Apply role-based filtering
        Long studentId = null;

        if (UserRole.STUDENT.name().equals(roleName)) {
            studentId = currentUser.getId();
            isActive = true;
            log.debug("STUDENT filter applied: studentId={}, forced isActive=true", studentId);
        }

        // Build specification with role-based constraints
        Specification<Quiz> specification = QuizSpecification.buildSpecification(
                courseId,
                title,
                quizType,
                isActive,
                startDate,
                endDate,
                studentId
        );

        // Pagination
        Pageable pageable = PageRequest.of(
                Math.max(0, pageNumber - 1),
                pageSize,
                Sort.by("createdAt").descending()
        );

        Page<Quiz> quizzes = quizRepository.findAll(specification, pageable);

        log.info("Found {} quizzes for role: {}", quizzes.getTotalElements(), roleName);
        return quizzes.map(quizMapper::toResponse);
    }

    @Transactional
    public QuizResponse updateQuiz(Long quizId, QuizUpdateRequest request) {
        log.info("Updating quiz: {}", quizId);

        Quiz quiz = quizRepository.findByIdWithQuestions(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Check permission
        checkQuizPermission(quiz);

        if (!quiz.getTitle().equals(request.getTitle()) &&
                quizRepository.existsByTitleIgnoreCase(request.getTitle())) {
            throw new AppException(ErrorCode.QUIZ_TITLE_ALREADY_EXISTS);
        }

        // Update only metadata fields
        quizMapper.updateQuizFromRequest(request, quiz);

        Quiz updatedQuiz = quizRepository.save(quiz);
        log.info("Quiz updated successfully: {}", quizId);

        return quizMapper.toResponse(updatedQuiz);
    }

    @Transactional
    public void deleteQuiz(Long quizId) {
        log.info("Deleting quiz: {}", quizId);

        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Check permission
        checkQuizPermission(quiz);

        quizAttemptRepository.deleteByQuizId(quizId);

        quizRepository.delete(quiz);
        log.info("Quiz deleted successfully: {}", quizId);
    }

    @Transactional
    public void toggleQuizStatus(Long quizId) {
        log.info("Toggling quiz status: {}", quizId);

        Quiz quiz = quizRepository.findByIdWithQuestions(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Check permission
        checkQuizPermission(quiz);

        quiz.setIsActive(!quiz.getIsActive());
        quizRepository.save(quiz);

        log.info("Quiz status toggled to: {}", quiz.getIsActive());
    }

    @Transactional
    public QuestionResponse addQuestion(Long quizId, QuestionRequest request) {
        log.info("Adding question to quiz: {}", quizId);

        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));

        // Check permission
        checkQuizPermission(quiz);

        // Get next order index
        Integer maxOrderIndex = questionRepository.findMaxOrderIndexByQuizId(quizId);
        int nextOrderIndex = (maxOrderIndex != null ? maxOrderIndex : 0) + 1;

        // Create question
        Question question = quizMapper.toQuestionEntity(request);
        question.setQuiz(quiz);
        question.setOrderIndex(nextOrderIndex);

        Question savedQuestion = questionRepository.save(question);
        log.info("Question saved with order index: {}", nextOrderIndex);

        // Create answers
        createAnswersForQuestion(savedQuestion, request.getAnswers());

        // Reload with answers
        Question reloadedQuestion = questionRepository.findByIdWithAnswers(savedQuestion.getId())
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));

        return quizMapper.toQuestionResponse(reloadedQuestion);
    }

    @Transactional
    public QuestionResponse updateQuestion(Long quizId, Long questionId, QuestionUpdateRequest request) {
        log.info("Updating question: {} in quiz: {}", questionId, quizId);

        // Verify question belongs to quiz
        if (!questionRepository.existsByIdAndQuiz_Id(questionId, quizId)) {
            throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
        }

        // Check permission
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));
        checkQuizPermission(quiz);

        Question question = questionRepository.findByIdWithAnswers(questionId)
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));

        // Update question metadata
        quizMapper.updateQuestionFromRequest(request, question);
        
        // Update answers: match existing answers or create new ones
        Set<Answer> existingAnswers = question.getAnswers();
        List<AnswerRequest> requestAnswers = request.getAnswers();

        if (requestAnswers != null && !requestAnswers.isEmpty()) {
            List<Answer> sortedExistingAnswers = existingAnswers != null
                    ? existingAnswers.stream()
                    .toList()
                    : List.of();

            int requestSize = requestAnswers.size();
            int existingSize = sortedExistingAnswers.size();

            // Update existing answers or create new ones as needed
            for (int i = 0; i < requestSize; i++) {
                AnswerRequest answerRequest = requestAnswers.get(i);

                if (i < existingSize) {
                    // Update existing answer
                    Answer existingAnswer = sortedExistingAnswers.get(i);
                    existingAnswer.setAnswerText(answerRequest.getAnswerText());
                    existingAnswer.setIsCorrect(answerRequest.getIsCorrect());
                    answerRepository.save(existingAnswer);
                } else {
                    // Create new answer
                    Answer newAnswer = quizMapper.toAnswerEntity(answerRequest);
                    newAnswer.setQuestion(question);
                    newAnswer.setOrderIndex(i + 1);
                    answerRepository.save(newAnswer);
                }
            }

            // Delete excess answers if request has fewer answers than existing
            if (requestSize < existingSize) {
                List<Answer> answersToDelete = sortedExistingAnswers.subList(requestSize, existingSize);
                answerRepository.deleteAll(answersToDelete);
                log.debug("Deleted {} excess answers", answersToDelete.size());
            }
        } else if (existingAnswers != null && !existingAnswers.isEmpty()) {
            // No answers in request, delete all existing answers
            answerRepository.deleteAll(existingAnswers);
            existingAnswers.clear();
            log.debug("Deleted all answers as request contained none");
        }

        Question savedQuestion = questionRepository.save(question);

        // Reload with updated answers
        Question reloadedQuestion = questionRepository.findByIdWithAnswers(savedQuestion.getId())
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));

        log.info("Question updated successfully: {}", questionId);
        return quizMapper.toQuestionResponse(reloadedQuestion);
    }

    @Transactional
    public void deleteQuestion(Long quizId, Long questionId) {
        log.info("Deleting question: {} from quiz: {}", questionId, quizId);

        // Verify question belongs to quiz
        if (!questionRepository.existsByIdAndQuiz_Id(questionId, quizId)) {
            throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
        }

        // Check permission
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));
        checkQuizPermission(quiz);

        Question questionToDelete = questionRepository.findById(questionId)
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));

        int deletedOrderIndex = questionToDelete.getOrderIndex();

        // Delete attempt answers first (cascading delete)
        quizAttemptAnswerRepository.deleteByQuestionId(questionId);

        // Delete the question
        questionRepository.delete(questionToDelete);
        log.info("Question deleted successfully: {}", questionId);

        // Reorder only questions with orderIndex greater than deleted question
        List<Question> questionsToReorder = questionRepository.findByQuizIdAndOrderIndexGreaterThan(quizId, deletedOrderIndex);
        if (!questionsToReorder.isEmpty()) {
            for (Question question : questionsToReorder) {
                question.setOrderIndex(question.getOrderIndex() - 1);
            }
            questionRepository.saveAll(questionsToReorder);
            log.info("Reordered {} questions after deletion in quiz: {}", questionsToReorder.size(), quizId);
        }
    }

    /**
     * Update Question Order (drag & drop)
     */
    @Transactional
    public void updateQuestionOrder(Long quizId, UpdateQuestionOrderRequest request) {
        log.info("Updating question order for quiz: {}", quizId);

        if (request.getQuestionIds() == null || request.getQuestionIds().isEmpty()) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        // Check permission
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.QUIZ_NOT_FOUND));
        checkQuizPermission(quiz);

        List<Question> allQuestions = questionRepository.findAllByIdWithQuiz(request.getQuestionIds());

        // Verify all questions exist and belong to this quiz
        if (allQuestions.size() != request.getQuestionIds().size()) {
            throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
        }

        for (Question question : allQuestions) {
            if (!question.getQuiz().getId().equals(quizId)) {
                throw new AppException(ErrorCode.INVALID_REQUEST);
            }
        }

        // Update order indexes based on the order in request
        int newOrderIndex = 1;
        for (Long questionId : request.getQuestionIds()) {
            Question question = allQuestions.stream()
                    .filter(q -> q.getId().equals(questionId))
                    .findFirst()
                    .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));
            question.setOrderIndex(newOrderIndex++);
        }

        questionRepository.saveAll(allQuestions);
        log.info("Question order updated successfully for {} questions", allQuestions.size());
    }
}
