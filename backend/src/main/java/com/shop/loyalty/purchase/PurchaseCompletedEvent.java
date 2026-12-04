package com.shop.loyalty.purchase;

public record PurchaseCompletedEvent(Long purchaseId, Long customerId) {
}
