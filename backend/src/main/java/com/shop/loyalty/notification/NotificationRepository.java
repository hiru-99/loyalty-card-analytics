package com.shop.loyalty.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    long countByCustomerIdAndReadFalse(Long customerId);

    long countByPromotionId(Long promotionId);

    boolean existsByCustomerIdAndPromotionId(Long customerId, Long promotionId);

    @Modifying
    @Query("""
            update Notification n set n.read = true, n.readAt = :now
            where n.customer.id = :customerId and n.read = false
            """)
    int markAllRead(@Param("customerId") Long customerId, @Param("now") LocalDateTime now);
}
