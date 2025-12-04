package com.project.lms.modules.course.api;

import com.project.lms.modules.course.api.dto.CategoryRequest;
import com.project.lms.modules.course.application.CategoryService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Category Management", description = "APIs for managing course categories")
public class CategoryController {

    CategoryService categoryService;

    @Operation(summary = "Create new category", description = "Create a new course category (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<?> createCategory(@Valid @RequestBody CategoryRequest request) {
        log.info("Request to create category: {}", request.getName());

        var categoryResponse = categoryService.createCategory(request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(categoryResponse)
                        .message("Category created successfully")
                        .build()
        );
    }

    @Operation(summary = "Get category by ID", description = "Retrieve a category by its ID")
    @GetMapping("/{id}")
    public ResponseEntity<?> getCategoryById(@PathVariable @NotNull Long id) {
        log.info("Request to get category by ID: {}", id);

        var categoryResponse = categoryService.getCategoryById(id);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(categoryResponse)
                        .build()
        );
    }

    @Operation(summary = "Get all categories", description = "Retrieve all active categories as preview")
    @GetMapping
    public ResponseEntity<?> getAllCategories() {
        log.info("Request to get all categories");

        var categories = categoryService.getAllCategories();

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(categories)
                        .build()
        );
    }

    @Operation(summary = "Update category", description = "Update an existing category (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateCategory(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody CategoryRequest request) {

        log.info("Request to update category {}: {}", id, request.getName());

        var categoryResponse = categoryService.updateCategory(id, request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(categoryResponse)
                        .message("Category updated successfully")
                        .build()
        );
    }

    @Operation(summary = "Delete category", description = "Delete a category (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCategory(@PathVariable @NotNull Long id) {

        log.info("Request to delete category: {}", id);

        categoryService.deleteCategory(id);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Category deleted successfully")
                        .build()
        );
    }

    @Operation(summary = "Search categories", description = "Search categories by keyword with pagination")
    @GetMapping("/search")
    public ResponseEntity<?> searchCategories(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1", required = false) int pageNumber,
            @RequestParam(defaultValue = "20", required = false) int pageSize) {

        log.info("Request to search categories with keyword: {}", keyword);
        var categories = categoryService.searchCategories(keyword, pageNumber, pageSize);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(categories)
                        .build()
        );
    }
}