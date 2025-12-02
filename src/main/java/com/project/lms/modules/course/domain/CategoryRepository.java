package com.project.lms.modules.course.domain;

import com.project.lms.modules.course.api.dto.CategoryResponsePreview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("SELECT COUNT(c) > 0 FROM Category c WHERE LOWER(c.name) = LOWER(:name)")
    boolean existsByNameIgnoreCase(@Param("name") String name);

    @Query("SELECT COUNT(c) > 0 FROM Category c WHERE LOWER(c.name) = LOWER(:name) AND c.id != :id")
    boolean existsByNameIgnoreCaseAndIdNot(@Param("name") String name, @Param("id") Long id);

    @Query("SELECT c FROM Category c WHERE " +
           "LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(c.description) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY c.name ASC")
    Page<Category> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT new com.project.lms.modules.course.api.dto.CategoryResponsePreview(c.id, c.name, c.icon, c.color) " +
           "FROM Category c " +
           "WHERE c.isActive = true " +
           "ORDER BY c.name ASC")
    List<CategoryResponsePreview> findAllActiveCategoriesAsPreview();
}
