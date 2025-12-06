package com.project.lms.modules.dashboard.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StudentDeadline {
    private Long id;
    private String type;
    private String title;
    private String courseTitle;
    private String dueDate;
    private Boolean isOverdue;
}
