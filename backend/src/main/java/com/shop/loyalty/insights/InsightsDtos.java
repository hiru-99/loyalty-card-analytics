package com.shop.loyalty.insights;

import com.shop.loyalty.purchase.SalesRow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class InsightsDtos {

    private InsightsDtos() {
    }

    public record VisitSummary(int windowDays, int visits, BigDecimal totalSpent, BigDecimal avgBasket,
                               Double avgDaysBetweenVisits, LocalDateTime lastVisit) {
    }

    /** "Buys Anchor Milk Powder 400g every ~14 days, next expected 12 Dec." */
    public record ProductHabit(Long productId, String productName, String brandName, String categoryName,
                               int purchaseCount, int totalQuantity, Double avgIntervalDays,
                               LocalDateTime lastPurchasedAt, LocalDate nextExpectedOn, double score) {
    }

    public record BrandHabit(Long brandId, String brandName, int purchaseCount, int totalQuantity,
                             BigDecimal totalSpent, double sharePercent) {
    }

    public record AmountByLabel(String label, BigDecimal amount) {
    }

    public record CustomerInsights(Long customerId, VisitSummary summary, List<ProductHabit> topProducts,
                                   List<BrandHabit> topBrands, List<AmountByLabel> spendByCategory,
                                   List<AmountByLabel> monthlySpend) {
    }

    public record StoreInsights(int windowDays, long customers, long purchases, BigDecimal revenue,
                                List<SalesRow> topBrands, List<SalesRow> topProducts,
                                List<SalesRow> categories) {
    }
}
