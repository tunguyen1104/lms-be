package com.project.lms.modules.course.mapper;

import com.project.lms.modules.course.api.dto.*;
import com.project.lms.modules.course.domain.Category;
import com.project.lms.modules.course.domain.Course;
import org.mapstruct.*;

import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CourseMapper {
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "thumbnailUrl",  ignore = true)
    @Mapping(target = "rating", ignore = true)
    @Mapping(target = "enrolledCount", ignore = true)
    @Mapping(target = "chapters", ignore = true)
    Course toEntity(CourseCreationRequest request);

    @Mapping(target = "categories", source = "categories", qualifiedByName = "categoriesToCategoryResponses")
    CourseResponse toResponse(Course course);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "thumbnailUrl",  ignore = true)
    @Mapping(target = "rating", ignore = true)
    @Mapping(target = "teacherId", ignore = true)
    @Mapping(target = "teacherName", ignore = true)
    @Mapping(target = "enrolledCount", ignore = true)
    @Mapping(target = "chapters", ignore = true)
    void updateEntityFromRequest(CourseUpdateRequest request, @MappingTarget Course course);

    @Mapping(target = "categories", source = "categories", qualifiedByName = "categoriesToCategoryResponses")
    CourseResponsePreview toCoursePreviewResponse(Course course);
    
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
}