package com.project.lms.modules.course.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "tbl_category")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Category extends BaseEntity {
    private String name;
    private String description;
    private String icon;
    private String color;
    private Boolean isActive;
    
    @ManyToMany(mappedBy = "categories", fetch = FetchType.LAZY)
    @JsonIgnore
    @Builder.Default
    private Set<Course> courses = new HashSet<>();
}
