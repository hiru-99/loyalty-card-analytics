package com.shop.loyalty.purchase;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** How often and how much a customer bought of one brand. */
public record BrandAggregate(Long brandId, Long purchaseCount, Long totalQuantity,
                             BigDecimal totalSpent, LocalDateTime lastPurchasedAt) {
}
