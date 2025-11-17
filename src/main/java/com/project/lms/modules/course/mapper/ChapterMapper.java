package com.project.lms.modules.course.mapper;

import com.project.lms.modules.course.api.dto.ChapterRequest;
import com.project.lms.modules.course.api.dto.ChapterResponse;
import com.project.lms.modules.course.api.dto.ChapterWithLessonsResponse;
import com.project.lms.modules.course.domain.Chapter;
import org.mapstruct.*;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE, uses = { LessonMapper.class})
public interface ChapterMapper {
    
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "title")
    Chapter toEntity(ChapterRequest chapterRequest);

    ChapterResponse toChapterResponse(Chapter chapter);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "title", source = "title")
    @Mapping(target = "orderIndex", source = "orderIndex")
    @Mapping(target = "lessons", source = "lessons")  // delegate to LessonMapper
    ChapterWithLessonsResponse toChapterWithLessonsResponse(Chapter chapter);
}
