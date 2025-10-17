package com.project.lms.modules.course.domain;

import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tbl_lessons")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Lesson extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Lob
    private String content;

    @Column(nullable = false)
    private int duration;

    private int orderIndex;

    @ManyToOne
    @JoinColumn(name = "chapter_id")
    private Chapter chapter;

    public enum Type {
        VIDEO,
        PDF,
        MARKDOWN
    }
}