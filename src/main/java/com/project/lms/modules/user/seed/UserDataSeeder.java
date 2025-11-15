package com.project.lms.modules.user.seed;

import com.project.lms.modules.user.domain.Role;
import com.project.lms.modules.user.domain.RoleRepository;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRepository;
import com.project.lms.modules.user.domain.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
@Log4j2
public class UserDataSeeder {

    private final PasswordEncoder passwordEncoder;

    @Bean
    @Order(1)
    public ApplicationRunner seedRoles(RoleRepository roleRepository) {
        return args -> {
            for (UserRole roleEnum : UserRole.values()) {
                roleRepository.findByName(roleEnum.name())
                        .orElseGet(() -> {
                            Role newRole = new Role();
                            newRole.setName(roleEnum.name());
                            System.out.println("Seeding role: " + roleEnum.name());
                            return roleRepository.save(newRole);
                        });
            }
        };
    }

    @Bean
    @Order(2)
    public ApplicationRunner seedUsers(UserRepository userRepository, RoleRepository roleRepository) {
        return args -> {
            log.info("=== Starting User Seeding ===");

            seedUserIfNotExists(
                    userRepository,
                    roleRepository,
                    "admin@lms.com",
                    "Admin123!",
                    "System Administrator",
                    "System admin account with full access",
                    "Manage and maintain the LMS platform",
                    UserRole.ADMIN
            );

            seedUserIfNotExists(
                    userRepository,
                    roleRepository,
                    "teacher@lms.com",
                    "Teacher123!",
                    "John Teacher",
                    "Experienced educator specializing in Computer Science",
                    "Help students learn programming and software development",
                    UserRole.TEACHER
            );

            seedUserIfNotExists(
                    userRepository,
                    roleRepository,
                    "user@lms.com",
                    "User123!",
                    "Alice Student",
                    "Passionate learner interested in technology",
                    "Master web development and cloud computing",
                    UserRole.STUDENT
            );

            log.info("=== User Seeding Completed ===");
        };
    }

    private void seedUserIfNotExists(
            UserRepository userRepository,
            RoleRepository roleRepository,
            String email,
            String password,
            String fullName,
            String bio,
            String learningGoals,
            UserRole userRole
    ) {
        if (userRepository.existsByEmail(email)) {
            log.info("User already exists: {}", email);
            return;
        }

        Role role = roleRepository.findByName(userRole.name())
                .orElseThrow(() -> new RuntimeException("Role not found: " + userRole.name()));

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(password))
                .fullName(fullName)
                .bio(bio)
                .learningGoals(learningGoals)
                .enabled(true)  // Auto-enable for seed accounts
                .theme(User.Theme.LIGHT)
                .role(role)
                .build();

        userRepository.save(user);
        log.info("✓ Created {} account: {} (password: {})", userRole.name(), email, password);
    }
}
