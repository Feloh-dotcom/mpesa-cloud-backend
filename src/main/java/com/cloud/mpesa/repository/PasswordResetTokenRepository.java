package com.cloud.mpesa.repository;

import com.cloud.mpesa.entity.PasswordResetTokenEntity;
import com.cloud.mpesa.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetTokenEntity, Long> {

    Optional<PasswordResetTokenEntity> findByResetCode(String resetCode);

    Optional<PasswordResetTokenEntity> findByToken(String token);

    Optional<PasswordResetTokenEntity> findByUserAndIsUsedFalse(UserEntity user);
}
