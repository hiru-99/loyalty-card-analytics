package com.shop.loyalty.preference;

import com.shop.loyalty.catalog.BrandRepository;
import com.shop.loyalty.catalog.ProductRepository;
import com.shop.loyalty.config.AppProperties;
import com.shop.loyalty.customer.Customer;
import com.shop.loyalty.customer.CustomerRepository;
import com.shop.loyalty.purchase.BrandAggregate;
import com.shop.loyalty.purchase.ProductAggregate;
import com.shop.loyalty.purchase.PurchaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Builds each customer's buying profile (which products/brands, how often, how recently)
 * from their loyalty-card purchase history.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PreferenceService {

    /** Habits fade: a purchase this many days old counts ~37% as much as one made today. */
    private static final double RECENCY_DECAY_DAYS = 45.0;

    private final PurchaseRepository purchaseRepository;
    private final ProductPreferenceRepository productPreferenceRepository;
    private final BrandPreferenceRepository brandPreferenceRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;
    private final AppProperties props;

    @Transactional
    public void recomputeForCustomer(Long customerId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime since = now.minusDays(props.preferences().windowDays());
        Customer customer = customerRepository.getReferenceById(customerId);

        productPreferenceRepository.deleteByCustomerId(customerId);
        brandPreferenceRepository.deleteByCustomerId(customerId);

        List<ProductAggregate> products = purchaseRepository.productAggregates(customerId, since);
        for (ProductAggregate agg : products) {
            int count = agg.purchaseCount().intValue();
            CustomerProductPreference pref = new CustomerProductPreference();
            pref.setCustomer(customer);
            pref.setProduct(productRepository.getReferenceById(agg.productId()));
            pref.setPurchaseCount(count);
            pref.setTotalQuantity(agg.totalQuantity().intValue());
            pref.setFirstPurchasedAt(agg.firstPurchasedAt());
            pref.setLastPurchasedAt(agg.lastPurchasedAt());
            pref.setAvgIntervalDays(averageInterval(agg.firstPurchasedAt(), agg.lastPurchasedAt(), count));
            pref.setScore(score(count, agg.lastPurchasedAt(), now));
            pref.setUpdatedAt(now);
            productPreferenceRepository.save(pref);
        }

        List<BrandAggregate> brands = purchaseRepository.brandAggregates(customerId, since);
        for (BrandAggregate agg : brands) {
            int count = agg.purchaseCount().intValue();
            CustomerBrandPreference pref = new CustomerBrandPreference();
            pref.setCustomer(customer);
            pref.setBrand(brandRepository.getReferenceById(agg.brandId()));
            pref.setPurchaseCount(count);
            pref.setTotalQuantity(agg.totalQuantity().intValue());
            pref.setTotalSpent(agg.totalSpent());
            pref.setLastPurchasedAt(agg.lastPurchasedAt());
            pref.setScore(score(count, agg.lastPurchasedAt(), now));
            pref.setUpdatedAt(now);
            brandPreferenceRepository.save(pref);
        }
    }

    @Transactional
    public int recomputeAll() {
        List<Long> ids = customerRepository.findAllIds();
        ids.forEach(this::recomputeForCustomer);
        log.info("Recomputed buying profiles for {} customers", ids.size());
        return ids.size();
    }

    static Double averageInterval(LocalDateTime first, LocalDateTime last, int count) {
        if (count < 2) {
            return null;
        }
        double days = Duration.between(first, last).toHours() / 24.0;
        return Math.round(days / (count - 1) * 10) / 10.0;
    }

    static double score(int count, LocalDateTime last, LocalDateTime now) {
        double daysSinceLast = Math.max(0, Duration.between(last, now).toHours() / 24.0);
        double raw = count * Math.exp(-daysSinceLast / RECENCY_DECAY_DAYS);
        return Math.round(raw * 1000) / 1000.0;
    }
}
