package com.project.lms.modules.course.domain;

import com.project.lms.modules.file.domain.FileManagement;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tbl_lesson_materials")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LessonMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @OneToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.REMOVE, orphanRemoval = true)
    @JoinColumn(name = "file_id", nullable = false, unique = true)
    private FileManagement file;
}