package com.project.lms.modules.course.mapper;

import com.project.lms.modules.course.api.dto.CategoryRequest;
import com.project.lms.modules.course.api.dto.CategoryResponse;
import com.project.lms.modules.course.domain.Category;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponse toCategoryResponse(Category category);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "name")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "icon", source = "icon")
    @Mapping(target = "color", source = "color")
    @Mapping(target = "isActive", source = "isActive")
    Category toCategory(CategoryRequest request);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "name")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "icon", source = "icon")
    @Mapping(target = "color", source = "color")
    @Mapping(target = "isActive", source = "isActive")
    void updateCategoryFromRequest(CategoryRequest request, @MappingTarget Category category);
}