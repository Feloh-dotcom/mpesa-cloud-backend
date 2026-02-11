package com.cloud.mpesa.config;

import com.cloud.mpesa.entity.UserEntity;
import com.cloud.mpesa.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.logging.Logger;

/**
 * Database Initialization Configuration
 * Automatically creates default admin and developer users on startup
 */
@Configuration
public class DataInitializationConfig {

    private static final Logger logger = Logger.getLogger(DataInitializationConfig.class.getName());

    @Bean
    public CommandLineRunner initializeDefaultUsers(UserRepository userRepository) {
        return args -> {
            logger.info("Starting database initialization...");

            try {
                // Check if admin user already exists
                if (!userRepository.existsByUsername("admin")) {
                    UserEntity adminUser = new UserEntity();
                    adminUser.setUsername("admin");
                    // Password: Nyati254@
                    // Bcrypt hash: $2a$10$pGzPeHfXqxmPKfYe9YzPF.JhKBCLxOgkfCNtIZ5p6ZJ3lZkYw2M1K
                    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
                    adminUser.setPassword(encoder.encode("Nyati254@"));
                    adminUser.setFullName("Administrator");
                    adminUser.setEmail("admin@littlecayman.local");
                    adminUser.setRole("ADMIN");
                    adminUser.setIsActive(true);
                    adminUser.setIsLocked(false);

                    userRepository.save(adminUser);
                    logger.info("✓ Default admin user created - Username: admin | Password: Nyati254@");
                } else {
                    logger.info("✓ Admin user already exists");
                }

                // Check if developer user already exists
                if (!userRepository.existsByUsername("smarteq")) {
                    UserEntity developerUser = new UserEntity();
                    developerUser.setUsername("smarteq");
                    // Password: Nyati254@Felix
                    // Bcrypt hash: $2a$10$YQvDKvQs.XnGhxF3m6K4m.qb9b3J3Q4vJ2qL7w8nI.0VKvQKJy0nW
                    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
                    developerUser.setPassword(encoder.encode("Nyati254@Felix"));
                    developerUser.setFullName("Developer User");
                    developerUser.setEmail("developer@littlecayman.local");
                    developerUser.setRole("DEVELOPER");
                    developerUser.setIsActive(true);
                    developerUser.setIsLocked(false);

                    userRepository.save(developerUser);
                    logger.info("✓ Default developer user created - Username: smarteq | Password: Nyati254@Felix");
                } else {
                    logger.info("✓ Developer user already exists");
                }

                logger.info("✓ Database initialization completed successfully!");
                logger.info("═══════════════════════════════════════════════════════════════");
                logger.info("║         LITTLECAYMAN SALES DASHBOARD - LOGIN READY           ║");
                logger.info("═══════════════════════════════════════════════════════════════");
                logger.info("║ ADMIN ACCESS:                                               ║");
                logger.info("║   Username: admin                                           ║");
                logger.info("║   Password: Nyati254@                                       ║");
                logger.info("║                                                             ║");
                logger.info("║ DEVELOPER ACCESS:                                           ║");
                logger.info("║   Username: smarteq                                         ║");
                logger.info("║   Password: Nyati254@Felix                                  ║");
                logger.info("║                                                             ║");
                logger.info("║ 🔐 Both users can change their credentials after login      ║");
                logger.info("═══════════════════════════════════════════════════════════════");

            } catch (Exception e) {
                logger.severe("Error initializing database: " + e.getMessage());
                e.printStackTrace();
            }
        };
    }
}
