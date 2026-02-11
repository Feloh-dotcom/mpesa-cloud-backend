package com.cloud.mpesa.config;

import com.cloud.mpesa.entity.UserEntity;
import com.cloud.mpesa.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

/**
 * Data Initializer Component
 * Initializes default admin and developer users on application startup
 * Runs only if users don't already exist
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = Logger.getLogger(DataInitializer.class.getName());
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        logger.info("Starting Data Initialization...");
        
        initializeDefaultUsers();
        
        logger.info("Data Initialization completed successfully!");
    }

    /**
     * Initialize default admin and developer users
     */
    private void initializeDefaultUsers() {
        try {
            // Check and create ADMIN user
            if (!userRepository.existsByUsername("admin")) {
                UserEntity admin = new UserEntity();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("Nyati254@"));
                admin.setFullName("System Administrator");
                admin.setEmail("admin@littlecayman.local");
                admin.setRole("ADMIN");
                admin.setIsActive(true);
                admin.setIsLocked(false);
                
                userRepository.save(admin);
                logger.info("✓ Default ADMIN user created: username='admin'");
            } else {
                logger.info("✓ ADMIN user already exists");
            }

            // Check and create DEVELOPER user
            if (!userRepository.existsByUsername("smarteq")) {
                UserEntity developer = new UserEntity();
                developer.setUsername("smarteq");
                developer.setPassword(passwordEncoder.encode("Nyati254@Felix"));
                developer.setFullName("Developer Account");
                developer.setEmail("developer@littlecayman.local");
                developer.setRole("DEVELOPER");
                developer.setIsActive(true);
                developer.setIsLocked(false);
                
                userRepository.save(developer);
                logger.info("✓ Default DEVELOPER user created: username='smarteq'");
            } else {
                logger.info("✓ DEVELOPER user already exists");
            }

            logger.info("Default users initialization completed!");

        } catch (Exception e) {
            logger.severe("Error initializing default users: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
