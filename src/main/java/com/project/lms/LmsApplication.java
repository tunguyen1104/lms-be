package com.project.lms;

import com.project.lms.infrastructure.persistence.PersistenceConfiguration;
import com.project.lms.infrastructure.security.SecurityConfiguration;
import com.project.lms.modules.auth.AuthModuleConfiguration;
import com.project.lms.modules.course.CourseModuleConfiguration;
import com.project.lms.modules.user.UserModuleConfiguration;
import com.project.lms.shared.config.SharedConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({
	SharedConfiguration.class,
	PersistenceConfiguration.class,
	SecurityConfiguration.class,
    AuthModuleConfiguration.class,
	UserModuleConfiguration.class,
	CourseModuleConfiguration.class
})
public class LmsApplication {

	public static void main(String[] args) {
		SpringApplication.run(LmsApplication.class, args);
	}

}
