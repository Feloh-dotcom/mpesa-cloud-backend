package com.cloud.mpesa.repository;

import com.cloud.mpesa.entity.SalesEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SalesRepository extends JpaRepository<SalesEntity, Long> {

    Optional<SalesEntity> findBySaleId(String saleId);

    List<SalesEntity> findByTillIdOrderByCreatedAtDesc(String tillId);

    List<SalesEntity> findByStatusOrderByCreatedAtDesc(String status);

    List<SalesEntity> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime startDate, LocalDateTime endDate);

    List<SalesEntity> findByTillIdAndCreatedAtBetweenOrderByCreatedAtDesc(String tillId, LocalDateTime startDate, LocalDateTime endDate);

    List<SalesEntity> findByPaymentMethodOrderByCreatedAtDesc(String paymentMethod);

    @Query("SELECT s FROM SalesEntity s ORDER BY s.createdAt DESC LIMIT :limit")
    List<SalesEntity> findLatestSales(@Param("limit") int limit);

    @Query("SELECT s FROM SalesEntity s WHERE s.createdAt > :since ORDER BY s.createdAt DESC")
    List<SalesEntity> findSalesAfter(@Param("since") LocalDateTime since);

    long countByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
}
