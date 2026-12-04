package com.shop.loyalty.preference;

import com.shop.loyalty.catalog.Brand;
import com.shop.loyalty.customer.Customer;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A customer's buying profile for one brand, rebuilt from purchase history. */
@Entity
@Table(name = "customer_brand_preference")
@Getter
@Setter
@NoArgsConstructor
public class CustomerBrandPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @Column(nullable = false)
    private int purchaseCount;

    @Column(nullable = false)
    private int totalQuantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalSpent;

    @Column(nullable = false)
    private LocalDateTime lastPurchasedAt;

    @Column(nullable = false)
    private double score;

    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
