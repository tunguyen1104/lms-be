package com.project.lms.modules.communication.api;

import com.project.lms.modules.communication.application.ConversationService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/conversations")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
@Tag(name = "Conversation Management", description = "APIs for managing conversations between teachers and students")
@SecurityRequirement(name = "Bearer Authentication")
public class ConversationController {
    
    ConversationService conversationService;

    @Operation(
            summary = "Get my conversations",
            description = "Retrieve all conversations of the currently authenticated user with pagination"
    )
    @GetMapping("/my-conversations")
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> getMyConversations(
            @RequestParam(defaultValue = "1", required = false) int pageNumber,
            @RequestParam(defaultValue = "20", required = false) int pageSize) {
        log.info("Request to get my conversations - page: {}, size: {}", pageNumber, pageSize);
        
        var conversations = conversationService.getMyConversations(pageNumber, pageSize);
        
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(conversations)
                        .build()
        );
    }
}
