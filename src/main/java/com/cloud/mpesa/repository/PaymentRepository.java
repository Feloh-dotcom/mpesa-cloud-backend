package com.cloud.mpesa.repository;

import com.cloud.mpesa.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<PaymentEntity, String> {

    Optional<PaymentEntity> findByReceiptNumber(String receiptNumber);

    List<PaymentEntity> findByTillNumber(String tillNumber);

    List<PaymentEntity> findByPhoneNumber(String phoneNumber);

    List<PaymentEntity> findByStatus(String status);

    @Query("SELECT p FROM PaymentEntity p WHERE p.tillNumber = :tillNumber AND p.status = :status")
    List<PaymentEntity> findByTillNumberAndStatus(@Param("tillNumber") String tillNumber, 
                                                   @Param("status") String status);
}
