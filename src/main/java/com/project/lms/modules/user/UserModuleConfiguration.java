package com.project.lms.modules.user;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ComponentScan(basePackages = "com.project.lms.modules.user")
@EntityScan(basePackages = "com.project.lms.modules.user.domain")
@EnableJpaRepositories(basePackages = "com.project.lms.modules.user.domain")
public class UserModuleConfiguration {
}