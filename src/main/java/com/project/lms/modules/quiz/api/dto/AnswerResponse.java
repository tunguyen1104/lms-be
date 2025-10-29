package com.project.lms.modules.quiz.api.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnswerResponse {
    private Long id;
    private String answerText;
    private Boolean isCorrect;  // Only for ADMIN/TEACHER
    private Integer orderIndex;
}
