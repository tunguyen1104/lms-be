package com.project.lms.modules.auth;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;

@Configuration
@ComponentScan(basePackages = "com.project.lms.modules.auth")
@EnableRedisRepositories(basePackages = "com.project.lms.modules.auth.domain")
public class AuthModuleConfiguration {
}