package com.cloud.mpesa.repository;

import com.cloud.mpesa.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, String> {
}
