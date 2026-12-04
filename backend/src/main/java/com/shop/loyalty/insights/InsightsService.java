package com.shop.loyalty.insights;

import com.shop.loyalty.config.AppProperties;
import com.shop.loyalty.customer.CustomerService;
import com.shop.loyalty.customer.CustomerRepository;
import com.shop.loyalty.insights.InsightsDtos.*;
import com.shop.loyalty.preference.BrandPreferenceRepository;
import com.shop.loyalty.preference.CustomerBrandPreference;
import com.shop.loyalty.preference.CustomerProductPreference;
import com.shop.loyalty.preference.ProductPreferenceRepository;
import com.shop.loyalty.purchase.Purchase;
import com.shop.loyalty.purchase.PurchaseItem;
import com.shop.loyalty.purchase.PurchaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Service
@RequiredArgsConstructor
public class InsightsService {

    private static final int TOP_PRODUCTS = 10;
    private static final int TOP_BRANDS = 8;
    private static final int MONTHS = 6;

    private final CustomerService customerService;
    private final CustomerRepository customerRepository;
    private final PurchaseRepository purchaseRepository;
    private final ProductPreferenceRepository productPreferenceRepository;
    private final BrandPreferenceRepository brandPreferenceRepository;
    private final AppProperties props;

    @Transactional(readOnly = true)
    public CustomerInsights forCustomer(Long customerId) {
        customerService.getCustomer(customerId); // 404 if unknown
        int windowDays = props.preferences().windowDays();
        LocalDateTime since = LocalDateTime.now().minusDays(windowDays);

        List<Purchase> purchases = purchaseRepository
                .findByCardCustomerIdAndPurchasedAtGreaterThanEqualOrderByPurchasedAtAsc(customerId, since);

        List<ProductHabit> topProducts = productPreferenceRepository.findByCustomerIdOrderByScoreDesc(customerId)
                .stream().limit(TOP_PRODUCTS).map(InsightsService::toHabit).toList();

        List<CustomerBrandPreference> brandPrefs =
                brandPreferenceRepository.findByCustomerIdOrderByTotalSpentDesc(customerId);
        BigDecimal brandTotal = brandPrefs.stream().map(CustomerBrandPreference::getTotalSpent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<BrandHabit> topBrands = brandPrefs.stream().limit(TOP_BRANDS)
                .map(bp -> new BrandHabit(bp.getBrand().getId(), bp.getBrand().getName(), bp.getPurchaseCount(),
                        bp.getTotalQuantity(), bp.getTotalSpent(), percent(bp.getTotalSpent(), brandTotal)))
                .toList();

        return new CustomerInsights(customerId, summarize(purchases, windowDays), topProducts, topBrands,
                spendByCategory(purchases), monthlySpend(purchases));
    }

    @Transactional(readOnly = true)
    public StoreInsights forStore() {
        int windowDays = props.preferences().windowDays();
        LocalDateTime since = LocalDateTime.now().minusDays(windowDays);
        return new StoreInsights(windowDays,
                customerRepository.count(),
                purchaseRepository.countByPurchasedAtGreaterThanEqual(since),
                purchaseRepository.revenueSince(since),
                purchaseRepository.brandSales(since).stream().limit(10).toList(),
                purchaseRepository.productSales(since).stream().limit(10).toList(),
                purchaseRepository.categorySales(since));
    }

    private static ProductHabit toHabit(CustomerProductPreference pp) {
        LocalDate next = pp.getAvgIntervalDays() == null ? null
                : pp.getLastPurchasedAt().plusHours(Math.round(pp.getAvgIntervalDays() * 24)).toLocalDate();
        return new ProductHabit(pp.getProduct().getId(), pp.getProduct().getName(),
                pp.getProduct().getBrand().getName(), pp.getProduct().getCategory().getName(),
                pp.getPurchaseCount(), pp.getTotalQuantity(), pp.getAvgIntervalDays(),
                pp.getLastPurchasedAt(), next, pp.getScore());
    }

    private static VisitSummary summarize(List<Purchase> purchases, int windowDays) {
        int visits = purchases.size();
        BigDecimal total = purchases.stream().map(Purchase::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgBasket = visits == 0 ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(visits), 2, RoundingMode.HALF_UP);
        Double avgGap = null;
        LocalDateTime last = null;
        if (visits > 0) {
            last = purchases.get(visits - 1).getPurchasedAt();
            if (visits > 1) {
                double days = Duration.between(purchases.get(0).getPurchasedAt(), last).toHours() / 24.0;
                avgGap = Math.round(days / (visits - 1) * 10) / 10.0;
            }
        }
        return new VisitSummary(windowDays, visits, total, avgBasket, avgGap, last);
    }

    private static List<AmountByLabel> spendByCategory(List<Purchase> purchases) {
        Map<String, BigDecimal> totals = new HashMap<>();
        for (Purchase p : purchases) {
            for (PurchaseItem i : p.getItems()) {
                totals.merge(i.getProduct().getCategory().getName(), i.getLineTotal(), BigDecimal::add);
            }
        }
        return totals.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .map(e -> new AmountByLabel(e.getKey(), e.getValue()))
                .toList();
    }

    private static List<AmountByLabel> monthlySpend(List<Purchase> purchases) {
        Map<YearMonth, BigDecimal> totals = new LinkedHashMap<>();
        YearMonth current = YearMonth.now();
        for (int i = MONTHS - 1; i >= 0; i--) {
            totals.put(current.minusMonths(i), BigDecimal.ZERO);
        }
        for (Purchase p : purchases) {
            totals.computeIfPresent(YearMonth.from(p.getPurchasedAt()), (k, v) -> v.add(p.getTotalAmount()));
        }
        return totals.entrySet().stream().map(e -> new AmountByLabel(e.getKey().toString(), e.getValue())).toList();
    }

    private static double percent(BigDecimal part, BigDecimal total) {
        if (total.signum() == 0) {
            return 0;
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP).doubleValue();
    }
}
