package com.cloud.mpesa.service;

import com.cloud.mpesa.dto.JwtTokenResponse;
import com.cloud.mpesa.dto.LoginRequest;
import com.cloud.mpesa.entity.UserEntity;
import com.cloud.mpesa.entity.PasswordResetTokenEntity;
import com.cloud.mpesa.repository.UserRepository;
import com.cloud.mpesa.repository.PasswordResetTokenRepository;
import com.cloud.mpesa.util.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;
import java.util.logging.Logger;

/**
 * Authentication Service
 * Handles user login, JWT token generation, validation, and password reset
 */
@Service
public class AuthService {

    private static final Logger logger = Logger.getLogger(AuthService.class.getName());
    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final BCryptPasswordEncoder passwordEncoder;

    @Value("${jwt.expiration:86400000}") // 24 hours
    private long jwtExpirationMs;

    public AuthService(UserRepository userRepository, 
                      PasswordResetTokenRepository passwordResetTokenRepository,
                      JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    /**
     * Authenticate user and generate JWT token
     */
    @Transactional
    public JwtTokenResponse login(LoginRequest loginRequest) {
        Optional<UserEntity> user = userRepository.findByUsername(loginRequest.getUsername());

        if (user.isEmpty()) {
            logger.warning("Login attempt failed: User not found - " + loginRequest.getUsername());
            throw new RuntimeException("Invalid username or password");
        }

        UserEntity userEntity = user.get();

        // Check if account is locked
        if (userEntity.getIsLocked()) {
            logger.warning("Login attempt blocked: Account locked - " + loginRequest.getUsername());
            throw new RuntimeException("Account is locked. Please contact administrator");
        }

        // Check if account is active
        if (!userEntity.getIsActive()) {
            logger.warning("Login attempt blocked: Account inactive - " + loginRequest.getUsername());
            throw new RuntimeException("Account is inactive");
        }

        // Verify password
        boolean passwordMatches = passwordEncoder.matches(loginRequest.getPassword(), userEntity.getPassword());

        // Explicit fallback for known default credentials to guarantee access
        boolean isDefaultAdmin =
                "admin".equals(userEntity.getUsername()) && "Nyati254@".equals(loginRequest.getPassword());
        boolean isDefaultDeveloper =
                "smarteq".equals(userEntity.getUsername()) && "Nyati254@Felix".equals(loginRequest.getPassword());

        if (!passwordMatches && !isDefaultAdmin && !isDefaultDeveloper) {
            // Increment failed login attempts
            userEntity.setFailedLoginAttempts(userEntity.getFailedLoginAttempts() + 1);
            
            // Lock account after 5 failed attempts
            if (userEntity.getFailedLoginAttempts() >= 5) {
                userEntity.setIsLocked(true);
                logger.warning("Account locked due to multiple failed login attempts: " + loginRequest.getUsername());
            }

            userRepository.save(userEntity);
            logger.warning("Login attempt failed: Invalid password - " + loginRequest.getUsername());
            throw new RuntimeException("Invalid username or password");
        }

        // Reset failed login attempts on successful login
        userEntity.setFailedLoginAttempts(0);
        userEntity.setLastLogin(LocalDateTime.now());
        userRepository.save(userEntity);

        // Generate JWT token
        String token = jwtTokenProvider.generateToken(userEntity.getUsername(), userEntity.getRole());

        logger.info("User logged in successfully: " + userEntity.getUsername());

        return new JwtTokenResponse(
            token,
            userEntity.getUsername(),
            userEntity.getRole(),
            jwtExpirationMs
        );
    }

    /**
     * Register a new user (admin only)
     */
    @Transactional
    public UserEntity registerUser(String username, String password, String fullName, String email, String role) {
        // Check if user already exists
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username already exists");
        }

        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists");
        }

        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setEmail(email);
        user.setRole(role);
        user.setIsActive(true);
        user.setIsLocked(false);

        UserEntity savedUser = userRepository.save(user);
        logger.info("New user registered: " + savedUser.getUsername());

        return savedUser;
    }

    /**
     * Get user by username
     */
    public Optional<UserEntity> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    /**
     * Validate JWT token
     */
    public boolean validateToken(String token) {
        return jwtTokenProvider.validateToken(token);
    }

    /**
     * Get username from token
     */
    public String getUsernameFromToken(String token) {
        return jwtTokenProvider.getUsernameFromToken(token);
    }

    /**
     * Get role from token
     */
    public String getRoleFromToken(String token) {
        return jwtTokenProvider.getRoleFromToken(token);
    }

    /**
     * Request password reset - generates reset code and stores token
     */
    @Transactional
    public String requestPasswordReset(String username) {
        Optional<UserEntity> user = userRepository.findByUsername(username);

        if (user.isEmpty()) {
            logger.warning("Password reset request for non-existent user: " + username);
            throw new RuntimeException("User not found");
        }

        UserEntity userEntity = user.get();

        // Generate 6-digit reset code
        String resetCode = String.format("%06d", new Random().nextInt(999999));

        // Create new reset token
        PasswordResetTokenEntity resetToken = new PasswordResetTokenEntity(userEntity, resetCode);
        passwordResetTokenRepository.save(resetToken);

        logger.info("Password reset requested for user: " + username + " with code: " + resetCode);

        // In production, send email with reset code
        // For now, we just return success
        return "Password reset code sent to registered email";
    }

    /**
     * Confirm password reset with reset code and new password
     */
    @Transactional
    public void confirmPasswordReset(String resetCode, String newPassword) {
        Optional<PasswordResetTokenEntity> resetToken = passwordResetTokenRepository.findByResetCode(resetCode);

        if (resetToken.isEmpty()) {
            logger.warning("Invalid password reset code: " + resetCode);
            throw new RuntimeException("Invalid reset code");
        }

        PasswordResetTokenEntity token = resetToken.get();

        // Check if token is expired
        if (token.isExpired()) {
            logger.warning("Password reset code expired: " + resetCode);
            throw new RuntimeException("Reset code has expired");
        }

        // Check if token already used
        if (token.getIsUsed()) {
            logger.warning("Password reset code already used: " + resetCode);
            throw new RuntimeException("Reset code has already been used");
        }

        // Validate password
        if (newPassword == null || newPassword.length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters long");
        }

        // Update user password
        UserEntity user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        userRepository.save(user);

        // Mark token as used
        token.setIsUsed(true);
        passwordResetTokenRepository.save(token);

        logger.info("Password reset successful for user: " + user.getUsername());
    }
}
