package com.project.lms.modules.course.mapper;

import com.project.lms.modules.course.api.dto.LessonRequest;
import com.project.lms.modules.course.api.dto.LessonResponse;
import com.project.lms.modules.course.domain.Lesson;
import org.mapstruct.*;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface LessonMapper {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "type", source = "type")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "duration", source = "duration")
    @Mapping(target = "content", source = ".", qualifiedByName = "mapContentFromRequest")
    Lesson toEntity(LessonRequest request);

    LessonResponse toResponse(Lesson lesson);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "type", source = "type")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "duration", source = "duration")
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