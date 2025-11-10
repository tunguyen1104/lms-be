package com.project.lms.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@Configuration
@EnableMongoAuditing
@EnableMongoRepositories(basePackages = "com.project.lms.modules.communication.domain")
public class MongoConfig {
    // MongoDB auditing and repositories are now enabled
}
