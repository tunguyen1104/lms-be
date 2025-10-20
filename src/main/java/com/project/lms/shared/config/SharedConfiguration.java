package com.project.lms.shared.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = "com.project.lms.shared")
@EnableConfigurationProperties({ApplicationProperties.class, SecurityProperties.class})
public class SharedConfiguration {
}