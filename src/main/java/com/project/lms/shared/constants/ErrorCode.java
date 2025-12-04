package com.project.lms.shared.constants;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
public enum ErrorCode {
    // Unauthorized error:
    // Use case: Whenever Http Status code equals 401 (Unauthorized) -> force logout current user
    TOKEN_EXPIRED(1000, "Token Expired", HttpStatus.UNAUTHORIZED),
    TOKEN_INVALID(1001, "Token Invalid", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(1002, "Unauthorized", HttpStatus.UNAUTHORIZED),
    INVALID_REFRESH_TOKEN(1003, "Invalid Refresh Token", HttpStatus.UNAUTHORIZED),
    ACCOUNT_DISABLED(1004, "Account Disabled", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(1005, "Access Denied", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(1006, "Forbidden - You don't have permission to access this resource", HttpStatus.FORBIDDEN),
    TOKEN_REVOKED(1013, "Token Revoked", HttpStatus.BAD_REQUEST),
    // Usual error:
    USERNAME_OR_PASSWORD_INCORRECT(1016, "Username or Password Incorrect", HttpStatus.BAD_REQUEST),
    USER_NOT_FOUND(1007, "User Not Found", HttpStatus.NOT_FOUND),
    USED_EMAIL_USED(1008, "Email already used", HttpStatus.BAD_REQUEST),
    ROLE_NOT_FOUND(1009, "Role Not Found", HttpStatus.NOT_FOUND),
    ROLE_ALREADY_EXISTS(1014, "Role already exists", HttpStatus.BAD_REQUEST),
    INVALID_REQUEST(1010, "Invalid Request", HttpStatus.BAD_REQUEST),

    INVALID_TOKEN_TYPE(1011, "Invalid Token Type", HttpStatus.BAD_REQUEST),

    EMAIL_SEND_FAILED(1012, "Email Sent Failed", HttpStatus.BAD_REQUEST),

    CANNOT_CHANGE_SELF(1015, "You cannot modify or disable your own account.", HttpStatus.BAD_REQUEST),

    FILE_UPLOAD_FAILED(2000, "Failed to upload file", HttpStatus.INTERNAL_SERVER_ERROR),
    FILE_DELETE_FAILED(2001, "Failed to delete file", HttpStatus.INTERNAL_SERVER_ERROR),
    FILE_DOWNLOAD_FAILED(2002, "Failed to download file", HttpStatus.INTERNAL_SERVER_ERROR),
    FILE_NOT_FOUND(2003, "File Not Found", HttpStatus.NOT_FOUND),
    INVALID_FILE_TYPE(2004, "Invalid file type", HttpStatus.BAD_REQUEST),
    FILE_NAME_INVALID(2005, "File Name Invalid", HttpStatus.BAD_REQUEST),

    // Category errors:
    CATEGORY_NOT_FOUND(3001, "Category Not Found", HttpStatus.NOT_FOUND),
    CATEGORY_NAME_EXISTED(3002, "Category name already exists", HttpStatus.BAD_REQUEST),

    // Course errors:
    COURSE_NOT_FOUND(4001, "Course Not Found", HttpStatus.NOT_FOUND),
    COURSE_TITLE_EXISTED(4002, "Course title already exists", HttpStatus.BAD_REQUEST),
    COURSE_ACCESS_DENIED(4003, "Access denied to this course", HttpStatus.FORBIDDEN),
    INVALID_COURSE_STATUS(4004, "Invalid course status", HttpStatus.BAD_REQUEST),
    COURSE_ALREADY_PUBLISHED(4005, "Course is already published", HttpStatus.BAD_REQUEST),
    COURSE_CANNOT_DELETE_PUBLISHED(4006, "Cannot delete published course with enrollments", HttpStatus.BAD_REQUEST),
    TEACHER_NOT_FOUND(4007, "Teacher not found", HttpStatus.NOT_FOUND),
    USER_NOT_ENROLLED(4008, "User is not enrolled in this course", HttpStatus.FORBIDDEN),
    COURSE_MUST_HAVE_CHAPTERS(4009, "Course must have at least one chapter", HttpStatus.BAD_REQUEST),
    COURSE_MUST_HAVE_LESSONS(4010, "Course must have at least one lesson", HttpStatus.BAD_REQUEST),

    // Chapter errors:
    CHAPTER_NOT_FOUND(5001, "Chapter Not Found", HttpStatus.NOT_FOUND),
    CHAPTER_TITLE_EXISTED(5002, "Chapter title already exists in this course", HttpStatus.BAD_REQUEST),
    CHAPTER_ACCESS_DENIED(5003, "Access denied to this chapter", HttpStatus.FORBIDDEN),
    CHAPTER_MUST_HAVE_LESSONS(5004, "Chapter must have at least one lesson", HttpStatus.BAD_REQUEST),

    // Lesson errors:
    LESSON_NOT_FOUND(6001, "Lesson Not Found", HttpStatus.NOT_FOUND),
    LESSON_TITLE_EXISTED(6002, "Lesson title already exists in this chapter", HttpStatus.BAD_REQUEST),
    LESSON_ACCESS_DENIED(6003, "Access denied to this lesson", HttpStatus.FORBIDDEN),
    INVALID_LESSON_CONTENT(6004, "Invalid lesson content for the specified type", HttpStatus.BAD_REQUEST),
    LESSON_NOT_IN_COURSE(6005, "Lesson does not belong to the specified course", HttpStatus.BAD_REQUEST),
    CONFLICT(6006, "Lesson has been modified by another operation. Please retry your request.", HttpStatus.CONFLICT),
    LESSON_CONTENT_REQUIRED(6007, "Content is required for MARKDOWN type lessons", HttpStatus.BAD_REQUEST),
    INVALID_YOUTUBE_URL(6008, "Invalid YouTube URL format", HttpStatus.BAD_REQUEST),
    VIDEO_FILE_REQUIRED(6009, "Missing Video file", HttpStatus.BAD_REQUEST),
    YOUTUBE_URL_REQUIRED(6010, "Missing YouTube URL", HttpStatus.BAD_REQUEST),
    CONTENT_REQUIRED(6011, "Missing Content", HttpStatus.BAD_REQUEST),
    LESSON_TYPE_REQUIRED(6012, "Lesson type is required", HttpStatus.BAD_REQUEST),
    VIDEO_FILE_TOO_LARGE(6013, "Video file size exceeds the maximum allowed limit", HttpStatus.BAD_REQUEST),
    INVALID_VIDEO_FORMAT(6014, "Invalid video file format", HttpStatus.BAD_REQUEST),

    // Enrollment errors:
    ENROLLMENT_NOT_FOUND(8001, "Enrollment Not Found", HttpStatus.NOT_FOUND),
    ALREADY_ENROLLED(8002, "User is already enrolled in this course", HttpStatus.BAD_REQUEST),
    COURSE_NOT_PUBLISHED(8003, "Course is not published", HttpStatus.BAD_REQUEST),
    ENROLLMENT_NOT_APPROVED(8004, "Enrollment is not approved", HttpStatus.FORBIDDEN),
    STUDENT_NOT_ENROLLED(8005, "Student is not enrolled in this course", HttpStatus.BAD_REQUEST),
    ENROLLMENT_ALREADY_PENDING(8006, "User is already enrolled in this course", HttpStatus.BAD_REQUEST),

    // Progress errors:
    PROGRESS_NOT_FOUND(9001, "Learning progress not found", HttpStatus.NOT_FOUND),
    INVALID_PROGRESS_VALUE(9002, "Invalid progress value", HttpStatus.BAD_REQUEST),

    // Quiz errors:
    QUIZ_NOT_FOUND(10001, "Quiz Not Found", HttpStatus.NOT_FOUND),
    QUESTION_NOT_FOUND(10002, "Question Not Found", HttpStatus.NOT_FOUND),
    ANSWER_NOT_FOUND(10003, "Answer Not Found", HttpStatus.NOT_FOUND),
    QUIZ_ATTEMPT_NOT_FOUND(10004, "Quiz Attempt Not Found", HttpStatus.NOT_FOUND),
    QUIZ_NOT_ACTIVE(10005, "Quiz is not active", HttpStatus.BAD_REQUEST),
    QUIZ_NOT_STARTED(10006, "Quiz has not started yet", HttpStatus.BAD_REQUEST),
    QUIZ_EXPIRED(10007, "Quiz has expired", HttpStatus.BAD_REQUEST),
    MAX_ATTEMPTS_REACHED(10008, "Maximum attempts reached for this quiz", HttpStatus.BAD_REQUEST),
    QUIZ_ALREADY_SUBMITTED(10009, "Quiz attempt already submitted", HttpStatus.BAD_REQUEST),
    INVALID_QUIZ_TYPE(10010, "Invalid quiz type", HttpStatus.BAD_REQUEST),
    QUIZ_TITLE_ALREADY_EXISTS(10011, "Quiz title already exists", HttpStatus.BAD_REQUEST),
    QUESTION_MUST_HAVE_EXACTLY_ONE_CORRECT_ANSWER(10012, "Question must have exactly one correct answer", HttpStatus.BAD_REQUEST),
    QUIZ_ATTEMPT_IN_PROGRESS(10013, "Quiz attempt is already in progress", HttpStatus.BAD_REQUEST),
    INVALID_ANSWER_FOR_QUESTION(10014, "Invalid answer for question", HttpStatus.BAD_REQUEST),
    MISSING_ANSWERS(10015, "Some questions are not answered", HttpStatus.BAD_REQUEST),
    TIME_LIMIT_EXCEEDED(10016, "Time limit exceeded for this quiz", HttpStatus.BAD_REQUEST),
    QUIZ_NOT_AVAILABLE(10017, "Quiz is not available at this time", HttpStatus.BAD_REQUEST),
    INVALID_QUIZ_ATTEMPT_STATUS(10018, "Invalid quiz attempt status for this operation", HttpStatus.BAD_REQUEST),
    QUESTION_NOT_IN_QUIZ(10019, "Question does not belong to this quiz", HttpStatus.BAD_REQUEST),
    FILE_IMPORT_NOT_VALID(10020, "Only Excel files (.xlsx, .xls) are allowed", HttpStatus.BAD_REQUEST),

    // Communication errors:
    CONVERSATION_NOT_FOUND(11001, "Conversation Not Found", HttpStatus.NOT_FOUND),
    MESSAGE_NOT_FOUND(11002, "Message Not Found", HttpStatus.NOT_FOUND),

    // Unexpected error:
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized Exception", HttpStatus.BAD_REQUEST),
    ;
    private final int code;
    private final String message;
    private final HttpStatusCode statusCode;

    ErrorCode(int code, String message, HttpStatusCode statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }
}
