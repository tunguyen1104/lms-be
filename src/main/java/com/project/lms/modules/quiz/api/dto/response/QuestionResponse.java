package com.project.lms.modules.quiz.api.dto.response;

import com.project.lms.modules.quiz.domain.QuestionType;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionResponse {
    private Long id;
    private QuestionType type;
    private String questionText;
    private Integer orderIndex;
    private Double points;
    private String explanation;  // Only for ADMIN/TEACHER or after submission
    private List<AnswerResponse> answers;
}
