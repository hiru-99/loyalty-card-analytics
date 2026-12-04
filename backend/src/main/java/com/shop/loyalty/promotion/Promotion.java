package com.shop.loyalty.promotion;

import com.shop.loyalty.catalog.Brand;
import com.shop.loyalty.catalog.Category;
import com.shop.loyalty.catalog.Product;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "promotion")
@Getter
@Setter
@NoArgsConstructor
public class Promotion {

    public enum DiscountType { PERCENTAGE, FIXED_AMOUNT }

    /** What the discount applies to. Exactly one of product / brand / category is set. */
    public enum TargetType { PRODUCT, BRAND, CATEGORY }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType discountType;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TargetType targetType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public boolean isActiveOn(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public Long getTargetId() {
        return switch (targetType) {
            case PRODUCT -> product.getId();
            case BRAND -> brand.getId();
            case CATEGORY -> category.getId();
        };
    }

    public String getTargetName() {
        return switch (targetType) {
            case PRODUCT -> product.getName();
            case BRAND -> brand.getName();
            case CATEGORY -> category.getName();
        };
    }

    /** e.g. "20% off" or "Rs. 150.00 off". */
    public String getDiscountLabel() {
        return discountType == DiscountType.PERCENTAGE
                ? discountValue.stripTrailingZeros().toPlainString() + "% off"
                : "Rs. " + discountValue.setScale(2, RoundingMode.HALF_UP) + " off";
    }
}
