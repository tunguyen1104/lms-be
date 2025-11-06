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
    @Mapping(target = "content", source = "content")
    @Mapping(target = "videoUrl", source = "videoUrl")
    Lesson toEntity(LessonRequest request);

    LessonResponse toResponse(Lesson lesson);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    @Mapping(target = "type", source = "type")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "duration", source = "duration")
    @Mapping(target = "content", source = "content")
    @Mapping(target = "videoUrl", source = "videoUrl")
    void updateEntityFromRequest(LessonRequest request, @MappingTarget Lesson lesson);
}