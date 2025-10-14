package com.project.lms.modules.course.application;

import com.project.lms.modules.course.api.dto.CategoryRequest;
import com.project.lms.modules.course.api.dto.CategoryResponse;
import com.project.lms.modules.course.domain.Category;
import com.project.lms.modules.course.domain.CategoryRepository;
import com.project.lms.modules.course.mapper.CategoryMapper;
import com.project.lms.shared.api.PageResponse;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
@Transactional
public class CategoryService {

    CategoryRepository categoryRepository;
    CategoryMapper categoryMapper;

    private Category findCategoryByIdOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
    }

    public CategoryResponse createCategory(CategoryRequest request) {
        log.info("Creating new category with name: {}", request.getName());

        if (categoryRepository.existsByNameIgnoreCase(request.getName())) {
            throw new AppException(ErrorCode.CATEGORY_NAME_EXISTED);
        }

        Category category = categoryMapper.toCategory(request);
        Category savedCategory = categoryRepository.save(category);

        log.info("Successfully created category with ID: {}", savedCategory.getId());
        return categoryMapper.toCategoryResponse(savedCategory);
    }

    public CategoryResponse getCategoryById(Long id) {
        log.info("Retrieving category with ID: {}", id);

        Category category = findCategoryByIdOrThrow(id);
        return categoryMapper.toCategoryResponse(category);
    }


    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        log.info("Updating category with ID: {}", id);

        Category category = findCategoryByIdOrThrow(id);

        // Check if new name conflicts with existing categories (excluding current)
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(request.getName(), id)) {
            throw new AppException(ErrorCode.CATEGORY_NAME_EXISTED);
        }

        categoryMapper.updateCategoryFromRequest(request, category);
        Category updatedCategory = categoryRepository.save(category);

        log.info("Successfully updated category with ID: {}", id);
        return categoryMapper.toCategoryResponse(updatedCategory);
    }


    public void deleteCategory(Long id) {
        log.info("Deleting category with ID: {}", id);

        Category category = findCategoryByIdOrThrow(id);
        category.setActive(false);
        categoryRepository.save(category);

        log.info("Successfully deleted category with ID: {}", id);
    }

    public PageResponse<List<CategoryResponse>> searchCategories(String keyword, int pageNumber, int pageSize) {
        log.info("Searching categories with keyword: {} - page: {}, size: {}", keyword, pageNumber, pageSize);

        int page = pageNumber > 0 ? pageNumber - 1 : 0;
        Pageable pageable = PageRequest.of(page, pageSize);

        Page<Category> categoryPage = categoryRepository.searchByKeyword(keyword, pageable);

        List<CategoryResponse> categoryResponses = categoryPage.getContent()
                .stream()
                .map((Category category) -> CategoryResponse.builder()
                        .id(category.getId())
                        .name(category.getName())
                        .color(category.getColor())
                        .icon(category.getIcon())
                        .description(category.getDescription())
                        .isActive(category.isActive())
                        .createdAt(category.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return PageResponse.<List<CategoryResponse>>builder()
                .pageNumber(categoryPage.getNumber())
                .pageSize(categoryPage.getSize())
                .totalPage(categoryPage.getTotalPages())
                .items(categoryResponses)
                .build();
    }
}