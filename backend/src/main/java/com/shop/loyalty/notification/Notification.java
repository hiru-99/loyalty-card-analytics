package com.shop.loyalty.notification;

import com.shop.loyalty.customer.Customer;
import com.shop.loyalty.promotion.Promotion;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    public enum EmailStatus {
        /** Waiting to be emailed. */
        PENDING,
        SENT,
        FAILED,
        /** Customer opted out of email, or email sending is disabled. */
        SKIPPED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promotion_id")
    private Promotion promotion;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmailStatus emailStatus;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime readAt;

    public Notification(Customer customer, Promotion promotion, String title, String message) {
        this.customer = customer;
        this.promotion = promotion;
        this.title = title;
        this.message = message;
        this.emailStatus = customer.isEmailOptIn() ? EmailStatus.PENDING : EmailStatus.SKIPPED;
    }

    public void markRead() {
        if (!read) {
            read = true;
            readAt = LocalDateTime.now();
        }
    }
}
