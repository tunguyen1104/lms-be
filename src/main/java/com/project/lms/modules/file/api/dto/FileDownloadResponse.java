package com.project.lms.modules.file.api.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class FileDownloadResponse {
    private byte[] content;
    private String fileName;
    private String contentType;
}