package com.project.lms.modules.course.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "tbl_courses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Course extends BaseEntity {
    private String title;
    private String description;
    private String thumbnailUrl;
    private Difficulty difficulty;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;
    private Float rating;

    private String teacherName;
    private Long teacherId;

    @Enumerated(EnumType.STRING)
    private CourseStatus status;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "tbl_course_categories",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    @JsonIgnore
    @Builder.Default
    private Set<Category> categories = new HashSet<>();

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Chapter> chapters = new ArrayList<>();

    public void addChapter(Chapter chapter) {
        chapters.add(chapter);
        chapter.setCourse(this);
    }

    public void removeChapter(Chapter chapter) {
        chapters.remove(chapter);
        chapter.setCourse(null);
    }
}