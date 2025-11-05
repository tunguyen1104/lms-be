package com.project.lms.modules.quiz.application;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.quiz.api.dto.request.ImportQuizRequest;
import com.project.lms.modules.quiz.api.dto.response.ImportQuizResponse;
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
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class QuizExcelService {

    QuizRepository quizRepository;
    QuestionRepository questionRepository;
    AnswerRepository answerRepository;
    QuizAttemptRepository quizAttemptRepository;
    CourseRepository courseRepository;
    AuthenticationFacade authenticationFacade;

    /**
     * Import quiz from Excel file
     * Expected format:
     * Sheet 1: Quiz metadata (title, description, type, etc.)
     * Sheet 2: Questions with answers
     */
    @Transactional
    public ImportQuizResponse importQuizFromExcel(ImportQuizRequest importQuizRequest) {
        log.info("Importing quiz from Excel file: {}", importQuizRequest.getFile().getOriginalFilename());

        validateFileType(importQuizRequest.getFile());

        try (Workbook workbook = WorkbookFactory.create(importQuizRequest.getFile().getInputStream())) {
            
            // Verify course exists and user has permission
            Course course = courseRepository.findById(importQuizRequest.getCourseId())
                    .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
            checkPermission(course);

            // Read quiz metadata from Sheet 1
            Sheet metadataSheet = workbook.getSheetAt(0);
            Quiz quiz = parseQuizMetadata(metadataSheet, importQuizRequest.getCourseId(), importQuizRequest.getLessonId());
            
            // Save quiz first
            Quiz savedQuiz = quizRepository.save(quiz);
            log.info("Quiz saved with ID: {}", savedQuiz.getId());

            // Read questions from Sheet 2
            Sheet questionsSheet = workbook.getSheetAt(1);
            int[] counts = parseQuestionsAndAnswers(questionsSheet, savedQuiz);

            log.info("Successfully imported quiz with {} questions and {} answers", 
                    counts[0], counts[1]);

            return ImportQuizResponse.builder()
                    .quizId(savedQuiz.getId())
                    .quizTitle(savedQuiz.getTitle())
                    .questionsImported(counts[0])
                    .totalAnswers(counts[1])
                    .build();

        } catch (IOException e) {
            log.error("Error reading Excel file", e);
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    /**
     * Export quiz results to Excel
     * Includes all attempts for a course with detailed statistics
     */
    @Transactional(readOnly = true)
    public byte[] exportQuizResultsToExcel(Long courseId) {
        log.info("Exporting quiz results for course: {}", courseId);

        // Verify course exists and user has permission
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        checkPermission(course);

        // Get all attempts for course
        List<QuizAttempt> attempts = quizAttemptRepository.findAllByCourseId(courseId);

        try (Workbook workbook = new XSSFWorkbook(); 
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // Create Summary Sheet
            createSummarySheet(workbook, course, attempts);

            // Create Detailed Results Sheet
            createDetailedResultsSheet(workbook, attempts);

            // Create Statistics Sheet
            createStatisticsSheet(workbook, attempts);

            workbook.write(out);
            log.info("Successfully exported {} quiz attempts", attempts.size());
            
            return out.toByteArray();

        } catch (IOException e) {
            log.error("Error creating Excel file", e);
            throw new AppException(ErrorCode.FILE_DOWNLOAD_FAILED);
        }
    }

    /**
     * Parse quiz metadata from Excel sheet
     */
    private Quiz parseQuizMetadata(Sheet sheet, Long courseId, Long lessonId) {
        Map<String, String> metadata = new HashMap<>();
        
        // Read key-value pairs from sheet
        for (Row row : sheet) {
            if (row.getRowNum() == 0) continue; // Skip header
            
            Cell keyCell = row.getCell(0);
            Cell valueCell = row.getCell(1);
            
            if (keyCell != null && valueCell != null) {
                String key = keyCell.getStringCellValue();
                String value = getCellValueAsString(valueCell);
                metadata.put(key, value);
            }
        }

        // Build quiz entity
        return Quiz.builder()
                .title(metadata.getOrDefault("Title", "Imported Quiz"))
                .description(metadata.get("Description"))
                .quizType(QuizType.valueOf(metadata.getOrDefault("Type", "LESSON_QUIZ")))
                .courseId(courseId)
                .lessonId(lessonId)
                .timeLimitMinutes(parseInteger(metadata.get("Time Limit (minutes)")))
                .passingPercentage(parseDouble(metadata.get("Passing Percentage")))
                .maxAttempts(parseInteger(metadata.getOrDefault("Max Attempts", "-1")))
                .scoringMethod(parseScoringMethod(metadata.get("Scoring Method")))
                .shuffleQuestions(parseBoolean(metadata.getOrDefault("Shuffle Questions", "false")))
                .shuffleAnswers(parseBoolean(metadata.getOrDefault("Shuffle Answers", "false")))
                .showResults(parseBoolean(metadata.getOrDefault("Show Results", "true")))
                .showCorrectAnswers(parseBoolean(metadata.getOrDefault("Show Correct Answers", "true")))
                .isActive(parseBoolean(metadata.getOrDefault("Is Active", "false")))
                .build();
    }

    /**
     * Parse questions and answers from Excel sheet
     * Returns [questionsCount, answersCount]
     */
    private int[] parseQuestionsAndAnswers(Sheet sheet, Quiz quiz) {
        List<Question> questions = new ArrayList<>();
        Map<Question, List<Answer>> questionAnswersMap = new LinkedHashMap<>();
        int orderIndex = 1;

        Question currentQuestion = null;
        int answerOrderIndex = 1;

        for (Row row : sheet) {
            if (row.getRowNum() == 0) continue; // Skip header

            Cell typeCell = row.getCell(0);
            if (typeCell == null) continue;

            String type = typeCell.getStringCellValue();

            if ("QUESTION".equalsIgnoreCase(type)) {
                // Create new question
                currentQuestion = Question.builder()
                        .questionText(row.getCell(1).getStringCellValue())
                        .explanation(getCellValueAsString(row.getCell(2)))
                        .points(parseDouble(getCellValueAsString(row.getCell(3))))
                        .orderIndex(orderIndex++)
                        .quiz(quiz)
                        .build();

                questions.add(currentQuestion);
                questionAnswersMap.put(currentQuestion, new ArrayList<>());
                answerOrderIndex = 1;

            } else if ("ANSWER".equalsIgnoreCase(type) && currentQuestion != null) {
                Cell answerTextCell = row.getCell(1);
                if (answerTextCell == null) continue;

                // Create answer for current question
                Answer answer = Answer.builder()
                        .answerText(answerTextCell.getStringCellValue())
                        .isCorrect(parseBoolean(getCellValueAsString(row.getCell(2))))
                        .orderIndex(answerOrderIndex++)
                        .question(currentQuestion)
                        .build();

                questionAnswersMap.get(currentQuestion).add(answer);
            }
        }

        // Batch save all questions first
        List<Question> savedQuestions = questionRepository.saveAll(questions);
        
        // Collect all answers and link to saved questions
        List<Answer> allAnswers = new ArrayList<>();
        for (int i = 0; i < savedQuestions.size(); i++) {
            Question savedQuestion = savedQuestions.get(i);
            Question originalQuestion = questions.get(i);
            
            List<Answer> answersForQuestion = questionAnswersMap.get(originalQuestion);
            answersForQuestion.forEach(answer -> answer.setQuestion(savedQuestion));
            allAnswers.addAll(answersForQuestion);
        }
        
        // Batch save all answers
        answerRepository.saveAll(allAnswers);

        return new int[]{savedQuestions.size(), allAnswers.size()};
    }

    /**
     * Create summary sheet with overview statistics
     */
    private void createSummarySheet(Workbook workbook, Course course, List<QuizAttempt> attempts) {
        Sheet sheet = workbook.createSheet("Summary");
        
        // Create header style
        CellStyle headerStyle = createHeaderStyle(workbook);
        
        int rowNum = 0;
        
        // Course info
        createRow(sheet, rowNum++, headerStyle, "Course Information");
        createRow(sheet, rowNum++, null, "Course Name:", course.getTitle());
        createRow(sheet, rowNum++, null, "Export Date:", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        createRow(sheet, rowNum++, null, "Total Attempts:", String.valueOf(attempts.size()));
        
        rowNum++; // Empty row
        
        // Statistics
        createRow(sheet, rowNum++, headerStyle, "Statistics");
        
        long completedAttempts = attempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                .count();
        
        OptionalDouble avgScore = attempts.stream()
                .filter(a -> a.getScore() != null)
                .mapToDouble(QuizAttempt::getScore)
                .average();
        
        createRow(sheet, rowNum++, null, "Completed Attempts:", String.valueOf(completedAttempts));
        createRow(sheet, rowNum++, null, "Average Score:", 
                avgScore.isPresent() ? String.format("%.2f", avgScore.getAsDouble()) : "N/A");
        
        // Auto-size columns
        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    /**
     * Create detailed results sheet with all attempts
     */
    private void createDetailedResultsSheet(Workbook workbook, List<QuizAttempt> attempts) {
        Sheet sheet = workbook.createSheet("Detailed Results");
        
        CellStyle headerStyle = createHeaderStyle(workbook);
        
        // Create header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Student Name", "Student Email", "Quiz Title", "Attempt #", 
                "Status", "Score", "Started At", "Submitted At", "Time Spent (min)"};
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Fill data rows
        int rowNum = 1;
        for (QuizAttempt attempt : attempts) {
            Row row = sheet.createRow(rowNum++);
            
            row.createCell(0).setCellValue(attempt.getEnrollment().getStudent().getFullName());
            row.createCell(1).setCellValue(attempt.getEnrollment().getStudent().getEmail());
            row.createCell(2).setCellValue(attempt.getQuiz().getTitle());
            row.createCell(3).setCellValue(attempt.getAttemptNumber());
            row.createCell(4).setCellValue(attempt.getStatus().name());
            row.createCell(5).setCellValue(attempt.getScore() != null ? attempt.getScore() : 0.0);
            row.createCell(6).setCellValue(attempt.getStartedAt() != null ? 
                    attempt.getStartedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "");
            row.createCell(7).setCellValue(attempt.getSubmittedAt() != null ? 
                    attempt.getSubmittedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "");
            
            // Calculate time spent
            if (attempt.getStartedAt() != null && attempt.getSubmittedAt() != null) {
                long minutes = java.time.Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).toMinutes();
                row.createCell(8).setCellValue(minutes);
            }
        }
        
        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    /**
     * Create statistics sheet with quiz-level aggregations
     */
    private void createStatisticsSheet(Workbook workbook, List<QuizAttempt> attempts) {
        Sheet sheet = workbook.createSheet("Statistics by Quiz");
        
        CellStyle headerStyle = createHeaderStyle(workbook);
        
        // Group by quiz
        Map<String, List<QuizAttempt>> attemptsByQuiz = attempts.stream()
                .collect(Collectors.groupingBy(a -> a.getQuiz().getTitle()));
        
        // Create header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Quiz Title", "Total Attempts", "Completed", "Average Score", 
                "Highest Score", "Lowest Score"};
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Fill data rows
        int rowNum = 1;
        for (Map.Entry<String, List<QuizAttempt>> entry : attemptsByQuiz.entrySet()) {
            Row row = sheet.createRow(rowNum++);
            List<QuizAttempt> quizAttempts = entry.getValue();
            
            long completed = quizAttempts.stream()
                    .filter(a -> a.getStatus() == AttemptStatus.COMPLETED)
                    .count();
            
            DoubleSummaryStatistics stats = quizAttempts.stream()
                    .filter(a -> a.getScore() != null)
                    .mapToDouble(QuizAttempt::getScore)
                    .summaryStatistics();
            
            row.createCell(0).setCellValue(entry.getKey());
            row.createCell(1).setCellValue(quizAttempts.size());
            row.createCell(2).setCellValue(completed);
            
            // Handle empty statistics (no scored attempts)
            if (stats.getCount() > 0) {
                row.createCell(3).setCellValue(stats.getAverage());
                row.createCell(4).setCellValue(stats.getMax());
                row.createCell(5).setCellValue(stats.getMin());
            } else {
                row.createCell(3).setCellValue("N/A");
                row.createCell(4).setCellValue("N/A");
                row.createCell(5).setCellValue("N/A");
            }
        }
        
        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    // Helper methods

    private void checkPermission(Course course) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        boolean isAdmin = currentUser.getRole().getName().equals(UserRole.ADMIN.name());
        if (!isAdmin && !currentUser.getId().equals(course.getTeacherId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private void validateFileType(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.endsWith(".xlsx") && !filename.endsWith(".xls"))) {
            throw new AppException(ErrorCode.FILE_IMPORT_NOT_VALID);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private void createRow(Sheet sheet, int rowNum, CellStyle style, String... values) {
        Row row = sheet.createRow(rowNum);
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(values[i]);
            if (style != null && i == 0) {
                cell.setCellStyle(style);
            }
        }
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return null;
        
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf(cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    private Integer parseInteger(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double parseDouble(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Boolean parseBoolean(String value) {
        if (value == null || value.isEmpty()) return false;
        return Boolean.parseBoolean(value);
    }

    private ScoringMethod parseScoringMethod(String value) {
        if (value == null || value.isEmpty()) return ScoringMethod.LATEST;
        try {
            return ScoringMethod.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ScoringMethod.LATEST;
        }
    }
}
