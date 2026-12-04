package com.shop.loyalty.customer;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "loyalty_card")
@Getter
@Setter
@NoArgsConstructor
public class LoyaltyCard {

    public enum Status { ACTIVE, BLOCKED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String cardNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", unique = true)
    private Customer customer;

    @Column(nullable = false)
    private int pointsBalance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    @Column(nullable = false)
    private LocalDateTime issuedAt;

    public LoyaltyCard(String cardNumber) {
        this.cardNumber = cardNumber;
        this.issuedAt = LocalDateTime.now();
    }

    public void addPoints(int points) {
        this.pointsBalance += points;
    }
}
