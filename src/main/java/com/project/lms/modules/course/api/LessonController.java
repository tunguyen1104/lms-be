package com.project.lms.modules.course.api;

import com.project.lms.modules.course.api.dto.DeleteLessonRequest;
import com.project.lms.modules.course.api.dto.LessonRequest;
import com.project.lms.modules.course.application.LessonService;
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
@RequestMapping("/api/lessons")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Lesson Management", description = "APIs for managing lessons")
public class LessonController {
    
    LessonService lessonService;
    
    @Operation(summary = "Create new lesson", description = "Create a new lesson for a chapter (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping("/{chapterId}")
    public ResponseEntity<?> createLesson(@PathVariable @NotNull Long chapterId, @Valid @RequestBody LessonRequest lessonRequest) {
        log.info("Request to create lesson: {} in chapterId: {}", lessonRequest.getTitle(), chapterId);
        
        var createdLesson = lessonService.createLesson(chapterId, lessonRequest);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(createdLesson)
                        .message("Lesson created successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Update lesson", description = "Update an existing lesson (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateLesson(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody LessonRequest lesson) {
        log.info("Request to update lesson {}: {}", id, lesson.getTitle());
        
        var updatedLesson = lessonService.updateLesson(id, lesson);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(updatedLesson)
                        .message("Lesson updated successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Delete lesson", description = "Delete a lesson (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @DeleteMapping("/delete")
    public ResponseEntity<?> deleteLesson(@Valid @RequestBody DeleteLessonRequest deleteLessonRequest) {
        log.info("Request to delete lesson: {}", deleteLessonRequest.getLessonId());
        
        lessonService.deleteLesson(deleteLessonRequest);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Lesson deleted successfully")
                        .build()
        );
    }
}
