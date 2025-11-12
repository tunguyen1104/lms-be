package com.project.lms.shared.exceptions;

import com.project.lms.modules.course.api.dto.ValidationResult;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;
@Getter
public class BatchValidationException extends RuntimeException {
    private final ValidationResult validationResult;

    public BatchValidationException(ValidationResult validationResult) {
        super(String.format("Batch validation failed with %d errors",
                validationResult.getTotalErrors()));
        this.validationResult = validationResult;
    }

    public Map<String, Object> getErrorResponse() {
        return validationResult.toErrorResponse();
    }
}
