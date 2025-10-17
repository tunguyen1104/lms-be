package com.project.lms.modules.course.api;

import com.project.lms.modules.course.api.dto.ChapterRequest;
import com.project.lms.modules.course.api.dto.DeleteChapterRequest;
import com.project.lms.modules.course.application.ChapterService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chapters")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Chapter Management", description = "APIs for managing course chapters")
public class ChapterController {
    
    ChapterService chapterService;
    
    @Operation(summary = "Create new chapter", description = "Create a new chapter for a course (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping
    public ResponseEntity<?> createChapter(@Valid @RequestBody ChapterRequest chapterRequest) {
        log.info("Request to create chapter: {}", chapterRequest.getTitle());
        var createdChapter = chapterService.createChapter(chapterRequest);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(createdChapter)
                        .message("Chapter created successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Update chapter", description = "Update an existing chapter (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateChapter(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody ChapterRequest chapterRequest) {
        log.info("Request to update chapter {}: {}", id, chapterRequest.getTitle());
        var updatedChapter = chapterService.updateChapter(id, chapterRequest);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(updatedChapter)
                        .message("Chapter updated successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Delete chapter", description = "Delete a chapter (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @DeleteMapping("/delete")
    public ResponseEntity<?> deleteChapter(@Valid @RequestBody DeleteChapterRequest deleteChapterRequest) {
        log.info("Request to delete chapter: {}", deleteChapterRequest.getChapterId());
        chapterService.deleteChapter(deleteChapterRequest);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Chapter deleted successfully")
                        .build()
        );
    }
}