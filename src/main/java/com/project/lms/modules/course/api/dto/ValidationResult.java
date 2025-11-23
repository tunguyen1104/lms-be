package com.project.lms.modules.course.api.dto;

import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public class ValidationResult {
    private final Map<String, List<String>> errors = new LinkedHashMap<>();

    public void addError(String field, String message) {
        errors.computeIfAbsent(field, k -> new ArrayList<>()).add(message);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public int getTotalErrors() {
        return errors.values().stream()
                .mapToInt(List::size)
                .sum();
    }

    public Map<String, Object> toErrorResponse() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("valid", false);
        response.put("errorCount", getTotalErrors());
        response.put("errors", errors);
        return response;
    }
}