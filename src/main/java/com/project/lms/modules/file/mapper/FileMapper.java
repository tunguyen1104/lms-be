package com.project.lms.modules.file.mapper;

import com.project.lms.modules.file.api.dto.FileResponse;
import com.project.lms.modules.file.domain.FileManagement;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FileMapper {
    FileResponse toFileResponse(FileManagement file);
}
