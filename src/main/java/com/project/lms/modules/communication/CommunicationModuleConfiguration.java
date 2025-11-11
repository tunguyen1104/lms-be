package com.project.lms.modules.communication;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;

@Configuration
@ComponentScan(basePackages = "com.project.lms.modules.communication")
@EnableRedisRepositories(basePackages = "com.project.lms.modules.communication.domain")
public class CommunicationModuleConfiguration {
}
