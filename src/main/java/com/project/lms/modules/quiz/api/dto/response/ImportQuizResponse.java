package com.project.lms.modules.quiz.api.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ImportQuizResponse {
    
    Long quizId;
    String quizTitle;
    Integer questionsImported;
    Integer totalAnswers;
}
