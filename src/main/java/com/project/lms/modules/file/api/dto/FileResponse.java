package com.project.lms.modules.file.api.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@Builder
public class FileResponse implements Serializable {
    private String id;
    private String name;
    private String contentType;
    private long size;
    private String checksum;
    private String path;
    private String url;
}
