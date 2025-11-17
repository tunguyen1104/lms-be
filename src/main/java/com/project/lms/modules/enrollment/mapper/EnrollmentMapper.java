package com.project.lms.modules.enrollment.mapper;

import com.project.lms.modules.course.mapper.CourseMapper;
import com.project.lms.modules.enrollment.api.dto.EnrollmentPreviewResponse;
import com.project.lms.modules.enrollment.api.dto.EnrollmentResponse;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.user.mapper.UserMapper;
import org.mapstruct.*;

@Mapper(
    componentModel = "spring", 
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    uses = {CourseMapper.class, UserMapper.class}
)
public interface EnrollmentMapper {
    
    @Mapping(target = "course", source = "course")
    @Mapping(target = "student", source = "student")
    EnrollmentResponse toEnrollmentResponse(Enrollment enrollment);

    @Mapping(target = "course", source = "course")
    EnrollmentPreviewResponse  toEnrollmentPreviewResponse(Enrollment enrollment);
}
