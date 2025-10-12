package com.project.lms.modules.auth;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;

@Configuration
@ComponentScan(basePackages = "com.project.lms.modules.auth")
@EntityScan(basePackages = "com.project.lms.modules.auth.domain")
@EnableJpaRepositories(basePackages = "com.project.lms.modules.auth.domain")
@EnableRedisRepositories(basePackages = "com.project.lms.modules.auth.domain")
public class AuthModuleConfiguration {
}