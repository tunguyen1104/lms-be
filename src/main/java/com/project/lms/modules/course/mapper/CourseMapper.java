package com.project.lms.modules.course.mapper;

import com.project.lms.modules.course.api.dto.*;
import com.project.lms.modules.course.domain.Category;
import com.project.lms.modules.course.domain.Course;
import org.mapstruct.*;

import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CourseMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "difficulty", source = "difficulty")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "teacherId", source = "teacherId")
    @Mapping(target = "teacherName", source = "teacherName")
    @Mapping(target = "status", source = "status")
    Course toEntity(CourseCreationRequest request);

    @Mapping(target = "categories", source = "categories", qualifiedByName = "categoriesToCategoryResponses")
    CourseResponse toResponse(Course course);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "difficulty", source = "difficulty")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "status", source = "status")
    void updateEntityFromRequest(CourseUpdateRequest request, @MappingTarget Course course);

    // Helper method to map categories to category responses
    @Named("categoriesToCategoryResponses")
    default Set<CategoryResponsePreview> mapCategoriesToResponses(Set<Category> categories) {
        if (categories == null) {
            return null;
        }
        return categories.stream()
                .map(this::categoryToResponsePreview)
                .collect(Collectors.toSet());
    }

    default CategoryResponsePreview categoryToResponsePreview(Category category) {
        if (category == null) {
            return null;
        }
        return CategoryResponsePreview.builder()
                .id(category.getId())
                .name(category.getName())
                .icon(category.getIcon())
                .color(category.getColor())
                .build();
    }

    CourseTitleResponse toCourseByTitleResponse(Course course);
}