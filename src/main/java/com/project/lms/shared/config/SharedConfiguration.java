package com.project.lms.shared.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@ComponentScan(basePackages = "com.project.lms.shared")
@EntityScan(basePackages = "com.project.lms.shared.domain")
@EnableJpaAuditing
@EnableConfigurationProperties({ApplicationProperties.class, SecurityProperties.class})
public class SharedConfiguration {
}