package com.project.lms.modules.course.domain;

import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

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
    @Basic(fetch = FetchType.LAZY)
    private String content;

    @Column(length = 500)
    private String videoUrl;

    @Column(nullable = false)
    private int duration;

    private int orderIndex;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_id")
    private Chapter chapter;

    @OneToMany(mappedBy = "lesson")
    @Builder.Default
    private Set<LessonMaterial> lessonMaterials = new HashSet<>();

    public enum Type {
        VIDEO,
        YOUTUBE,
        MARKDOWN,
    }

    public void addLessonMaterial(LessonMaterial material) {
        lessonMaterials.add(material);
        material.setLesson(this);
    }
}