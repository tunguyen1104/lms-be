package com.project.lms.modules.course.mapper;

import com.project.lms.modules.course.api.dto.ChapterRequest;
import com.project.lms.modules.course.api.dto.ChapterResponse;
import com.project.lms.modules.course.domain.Chapter;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ChapterMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "course", ignore = true)
    Chapter toEntity(ChapterRequest chapterRequest);

    ChapterResponse toChapterResponse(Chapter chapter);
}
