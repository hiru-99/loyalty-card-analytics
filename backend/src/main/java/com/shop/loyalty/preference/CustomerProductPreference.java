package com.shop.loyalty.preference;

import com.shop.loyalty.catalog.Product;
import com.shop.loyalty.customer.Customer;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A customer's buying profile for one product, rebuilt from purchase history. */
@Entity
@Table(name = "customer_product_preference")
@Getter
@Setter
@NoArgsConstructor
public class CustomerProductPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    /** Number of distinct baskets containing the product. */
    @Column(nullable = false)
    private int purchaseCount;

    @Column(nullable = false)
    private int totalQuantity;

    @Column(nullable = false)
    private LocalDateTime firstPurchasedAt;

    @Column(nullable = false)
    private LocalDateTime lastPurchasedAt;

    /** Average days between purchases; null when bought only once. */
    private Double avgIntervalDays;

    /** Frequency weighted by recency — higher means a stronger, more current habit. */
    @Column(nullable = false)
    private double score;

    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
