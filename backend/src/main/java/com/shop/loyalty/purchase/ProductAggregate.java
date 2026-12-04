package com.shop.loyalty.purchase;

import java.time.LocalDateTime;

/** How often (distinct baskets) and how much a customer bought of one product. */
public record ProductAggregate(Long productId, Long purchaseCount, Long totalQuantity,
                               LocalDateTime firstPurchasedAt, LocalDateTime lastPurchasedAt) {
}
