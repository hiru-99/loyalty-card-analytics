package com.shop.loyalty.purchase;

import java.math.BigDecimal;

/** Store-wide sales for a brand / product / category. */
public record SalesRow(Long id, String name, Long quantity, BigDecimal revenue, Long customers) {
}
