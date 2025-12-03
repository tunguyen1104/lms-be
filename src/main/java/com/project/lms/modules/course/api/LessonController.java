package com.project.lms.modules.course.api;

import com.project.lms.modules.course.api.dto.DeleteLessonRequest;
import com.project.lms.modules.course.api.dto.LessonRequest;
import com.project.lms.modules.course.application.LessonService;
import com.project.lms.modules.file.api.dto.FileDownloadResponse;
import com.project.lms.modules.file.api.dto.FileResponse;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/lessons")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Lesson Management", description = "APIs for managing lessons")
public class LessonController {
    
    LessonService lessonService;
    
    @Operation(summary = "Get lesson by ID", description = "Get detailed information about a specific lesson")
    @GetMapping("/{id}")
    public ResponseEntity<?> getLessonById(@PathVariable @NotNull Long id) {
        log.info("Request to get lesson details for ID: {}", id);
        
        var lesson = lessonService.getLessonById(id);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(lesson)
                        .message("Lesson retrieved successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Create new lesson", description = "Create a new lesson for a chapter with optional video and materials (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping(value = "/{chapterId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createLesson(
            @PathVariable @NotNull Long chapterId,
            @Valid @ModelAttribute LessonRequest lessonRequest,
            @RequestParam(value = "videoFile", required = false) MultipartFile videoFile,
            @RequestParam(value = "materialFiles", required = false) List<MultipartFile> materialFiles) {
        
        log.info("Request to create lesson: {} in chapterId: {} with {} material(s)", 
                lessonRequest.getTitle(), chapterId, materialFiles != null ? materialFiles.size() : 0);
        
        var createdLesson = lessonService.createLesson(chapterId, lessonRequest, videoFile, materialFiles);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(createdLesson)
                        .message("Lesson created successfully")
                        .build()
        );
    }
    
    @Operation(summary = "Update lesson", description = "Update an existing lesson with optional new video and materials (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateLesson(
            @PathVariable @NotNull Long id,
            @Valid @ModelAttribute LessonRequest lessonRequest,
            @RequestParam(value = "videoFile", required = false) MultipartFile videoFile,
            @RequestParam(value = "materialFiles", required = false) List<MultipartFile> materialFiles) {
        
        log.info("Request to update lesson {}: {} with {} material(s)", 
                id, lessonRequest.getTitle(), materialFiles != null ? materialFiles.size() : 0);
        
        var updatedLesson = lessonService.updateLesson(id, lessonRequest, videoFile, materialFiles);
        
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

    @Operation(summary = "Upload lesson material", description = "Upload a material/document for a lesson (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping("/{lessonId}/materials")
    public ResponseEntity<ApiResponse<FileResponse>> uploadLessonMaterial(
            @PathVariable Long lessonId,
            @RequestParam("file") MultipartFile file) {
        
        log.info("Request to upload material for lesson ID: {}", lessonId);
        FileResponse fileResponse = lessonService.uploadLessonMaterial(lessonId, file);
        
        return ResponseEntity.ok(
                ApiResponse.<FileResponse>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Material uploaded successfully")
                        .data(fileResponse)
                        .build()
        );
    }

    @Operation(summary = "Delete lesson video", description = "Delete video file or YouTube URL from a VIDEO type lesson (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @DeleteMapping("/{lessonId}/video")
    public ResponseEntity<ApiResponse<?>> deleteLessonVideo(@PathVariable Long lessonId) {

        log.info("Request to delete video for lesson ID: {}", lessonId);
        lessonService.deleteLessonVideo(lessonId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Video deleted successfully")
                        .build()
        );
    }

    @Operation(summary = "Get lesson materials", description = "Get all materials for a lesson")
    @GetMapping("/{lessonId}/materials")
    public ResponseEntity<ApiResponse<List<FileResponse>>> getLessonMaterials(@PathVariable Long lessonId) {
        
        log.info("Request to get materials for lesson ID: {}", lessonId);
        List<FileResponse> materials = lessonService.getLessonMaterials(lessonId);
        
        return ResponseEntity.ok(
                ApiResponse.<List<FileResponse>>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Materials retrieved successfully")
                        .data(materials)
                        .build()
        );
    }

    @Operation(summary = "Delete lesson material", description = "Delete a material from a lesson (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @DeleteMapping("/{lessonId}/materials/{fileId}")
    public ResponseEntity<ApiResponse<Void>> deleteLessonMaterial(
            @PathVariable Long lessonId,
            @PathVariable String fileId) {
        
        log.info("Request to delete material {} from lesson ID: {}", fileId, lessonId);
        lessonService.deleteLessonMaterial(lessonId, fileId);
        
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Material deleted successfully")
                        .build()
        );
    }

    @Operation(summary = "Download lesson material", description = "Download a material/document from a lesson")
    @GetMapping("/{lessonId}/materials/{fileId}/download")
    public ResponseEntity<byte[]> downloadLessonMaterial(
            @PathVariable Long lessonId,
            @PathVariable String fileId) {
        
        log.info("Request to download material {} from lesson ID: {}", fileId, lessonId);
        FileDownloadResponse fileDownload = lessonService.downloadLessonMaterial(lessonId, fileId);
        
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileDownload.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileDownload.getFileName() + "\"")
                .body(fileDownload.getContent());
    }
}
