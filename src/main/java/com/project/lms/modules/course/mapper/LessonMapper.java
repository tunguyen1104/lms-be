package com.project.lms.modules.course.mapper;

import com.project.lms.modules.course.api.dto.LessonRequest;
import com.project.lms.modules.course.api.dto.LessonResponse;
import com.project.lms.modules.course.domain.Lesson;
import org.mapstruct.*;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface LessonMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "chapter", ignore = true) // Will be set in service layer
    @Mapping(target = "orderIndex", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "content", source = ".", qualifiedByName = "mapContentFromRequest")
    Lesson toEntity(LessonRequest request);

    LessonResponse toResponse(Lesson lesson);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "chapter", ignore = true)
    @Mapping(target = "orderIndex", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "content", source = ".", qualifiedByName = "mapContentFromRequest")
    void updateEntityFromRequest(LessonRequest request, @MappingTarget Lesson lesson);

    // Helper method to map content based on lesson type
    @Named("mapContentFromRequest")
    default String mapContentFromRequest(LessonRequest request) {
        if (request == null) return null;

        return switch (request.getType()) {
            case VIDEO -> request.getVideoUrl();
            case PDF -> request.getPdfUrl();
            case MARKDOWN -> request.getContent();
        };
    }
}