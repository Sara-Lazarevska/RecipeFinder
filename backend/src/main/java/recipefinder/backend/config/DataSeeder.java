package recipefinder.backend.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import recipefinder.backend.entity.AppUser;
import recipefinder.backend.entity.UserRole;
import recipefinder.backend.repository.UserRepository;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // Seed users make login testing easy in H2, Postgres-in-Docker, and local IntelliJ runs.
            seedUser(userRepository, passwordEncoder, "demo", "demo123", UserRole.USER);
            seedUser(userRepository, passwordEncoder, "planner", "planner123", UserRole.USER);
            seedUser(userRepository, passwordEncoder, "admin", "admin123", UserRole.ADMIN);
        };
    }

    private void seedUser(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          String username,
                          String rawPassword,
                          UserRole role) {
        userRepository.findByUsername(username)
                .orElseGet(() -> userRepository.save(AppUser.builder()
                        .username(username)
                        .password(passwordEncoder.encode(rawPassword))
                        .role(role)
                        .enabled(true)
                        .build()));
    }
}
