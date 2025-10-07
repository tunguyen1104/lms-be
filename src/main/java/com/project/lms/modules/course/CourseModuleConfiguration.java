package com.project.lms.modules.course;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ComponentScan(basePackages = "com.project.lms.modules.course")
@EntityScan(basePackages = "com.project.lms.modules.course.domain")
@EnableJpaRepositories(basePackages = "com.project.lms.modules.course.domain")
public class CourseModuleConfiguration {
}