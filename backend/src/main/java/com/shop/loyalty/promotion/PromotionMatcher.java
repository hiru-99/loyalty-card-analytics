package com.shop.loyalty.promotion;

import com.shop.loyalty.config.AppProperties;
import com.shop.loyalty.preference.BrandPreferenceRepository;
import com.shop.loyalty.preference.ProductPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Decides which customers should hear about a promotion: those who frequently buy
 * the discounted product, brand or category (per their buying profile).
 */
@Component
@RequiredArgsConstructor
public class PromotionMatcher {

    private final ProductPreferenceRepository productPreferenceRepository;
    private final BrandPreferenceRepository brandPreferenceRepository;
    private final AppProperties props;

    public Set<Long> findInterestedCustomers(Promotion promotion) {
        int min = props.preferences().minPurchases();
        return new LinkedHashSet<>(switch (promotion.getTargetType()) {
            case PRODUCT -> productPreferenceRepository.customersBuyingProduct(promotion.getTargetId(), min);
            case BRAND -> brandPreferenceRepository.customersBuyingBrand(promotion.getTargetId(), min);
            case CATEGORY -> productPreferenceRepository.customersBuyingCategory(promotion.getTargetId(), min);
        });
    }
}
