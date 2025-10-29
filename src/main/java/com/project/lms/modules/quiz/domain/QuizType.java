package com.project.lms.modules.quiz.domain;

/**
 * Quiz type to distinguish between lesson-specific quizzes and course-level assessments
 */
public enum QuizType {
    /**
     * Quiz attached to a specific lesson
     * Used for checking understanding after completing a lesson
     */
    LESSON_QUIZ,

    /**
     * Course-level quiz (midterm, final exam, general assessment)
     * Not tied to any specific lesson
     */
    COURSE_QUIZ
}
