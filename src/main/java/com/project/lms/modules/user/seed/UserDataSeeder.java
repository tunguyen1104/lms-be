package com.project.lms.modules.user.seed;

import com.project.lms.modules.user.domain.Role;
import com.project.lms.modules.user.domain.RoleRepository;
import com.project.lms.modules.user.domain.UserRole;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserDataSeeder {

    @Bean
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
}
