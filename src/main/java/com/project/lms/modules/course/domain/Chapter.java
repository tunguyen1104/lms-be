package com.project.lms.modules.course.domain;

import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tbl_chapters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Chapter extends BaseEntity {
    private String title;
    private Integer orderIndex;

    @ManyToOne
    @JoinColumn(name = "course_id",  nullable = false)
    private Course course;
}