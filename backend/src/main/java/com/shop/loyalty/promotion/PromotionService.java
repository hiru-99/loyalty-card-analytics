package com.shop.loyalty.promotion;

import com.shop.loyalty.catalog.BrandRepository;
import com.shop.loyalty.catalog.CategoryRepository;
import com.shop.loyalty.catalog.ProductRepository;
import com.shop.loyalty.common.NotFoundException;
import com.shop.loyalty.config.AppProperties;
import com.shop.loyalty.notification.NotificationRepository;
import com.shop.loyalty.preference.BrandPreferenceRepository;
import com.shop.loyalty.preference.CustomerBrandPreference;
import com.shop.loyalty.preference.CustomerProductPreference;
import com.shop.loyalty.preference.ProductPreferenceRepository;
import com.shop.loyalty.promotion.PromotionDtos.OfferResponse;
import com.shop.loyalty.promotion.PromotionDtos.PromotionRequest;
import com.shop.loyalty.promotion.PromotionDtos.PromotionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PromotionService {

    private final PromotionRepository promotionRepository;
    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final NotificationRepository notificationRepository;
    private final ProductPreferenceRepository productPreferenceRepository;
    private final BrandPreferenceRepository brandPreferenceRepository;
    private final ApplicationEventPublisher events;
    private final AppProperties props;

    @Transactional(readOnly = true)
    public List<PromotionResponse> findAll() {
        return promotionRepository.findAllByOrderByStartDateDesc().stream()
                .map(p -> PromotionResponse.of(p, notificationRepository.countByPromotionId(p.getId())))
                .toList();
    }

    /** Saves the promotion; matching customers are notified asynchronously after commit. */
    @Transactional
    public PromotionResponse create(PromotionRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("endDate must be on or after startDate");
        }
        if (request.discountType() == Promotion.DiscountType.PERCENTAGE
                && request.discountValue().doubleValue() > 100) {
            throw new IllegalArgumentException("Percentage discount cannot exceed 100");
        }

        Promotion p = new Promotion();
        p.setTitle(request.title().trim());
        p.setDescription(request.description());
        p.setDiscountType(request.discountType());
        p.setDiscountValue(request.discountValue());
        p.setTargetType(request.targetType());
        p.setStartDate(request.startDate());
        p.setEndDate(request.endDate());
        Long targetId = request.targetId();
        switch (request.targetType()) {
            case PRODUCT -> p.setProduct(productRepository.findById(targetId)
                    .orElseThrow(() -> new NotFoundException("Product", targetId)));
            case BRAND -> p.setBrand(brandRepository.findById(targetId)
                    .orElseThrow(() -> new NotFoundException("Brand", targetId)));
            case CATEGORY -> p.setCategory(categoryRepository.findById(targetId)
                    .orElseThrow(() -> new NotFoundException("Category", targetId)));
        }
        promotionRepository.save(p);
        events.publishEvent(new PromotionCreatedEvent(p.getId()));
        return PromotionResponse.of(p, 0);
    }

    /** Active promotions on things this customer buys, most relevant first. */
    @Transactional(readOnly = true)
    public List<OfferResponse> offersFor(Long customerId) {
        List<CustomerProductPreference> productPrefs =
                productPreferenceRepository.findByCustomerIdOrderByScoreDesc(customerId);
        Map<Long, Integer> byProduct = productPrefs.stream().collect(Collectors.toMap(
                pp -> pp.getProduct().getId(), CustomerProductPreference::getPurchaseCount));
        Map<Long, Integer> byCategory = productPrefs.stream().collect(Collectors.toMap(
                pp -> pp.getProduct().getCategory().getId(), CustomerProductPreference::getPurchaseCount,
                Integer::sum));
        Map<Long, Integer> byBrand = brandPreferenceRepository.findByCustomerIdOrderByTotalSpentDesc(customerId)
                .stream().collect(Collectors.toMap(bp -> bp.getBrand().getId(),
                        CustomerBrandPreference::getPurchaseCount));

        int window = props.preferences().windowDays();
        List<OfferResponse> offers = new ArrayList<>();
        for (Promotion p : promotionRepository.findActiveOn(LocalDate.now())) {
            Map<Long, Integer> counts = switch (p.getTargetType()) {
                case PRODUCT -> byProduct;
                case BRAND -> byBrand;
                case CATEGORY -> byCategory;
            };
            int times = counts.getOrDefault(p.getTargetId(), 0);
            if (times == 0) {
                continue;
            }
            String what = switch (p.getTargetType()) {
                case PRODUCT -> "this product";
                case BRAND -> p.getTargetName() + " products";
                case CATEGORY -> "from " + p.getTargetName();
            };
            String reason = "You bought " + what + " " + times + (times == 1 ? " time" : " times")
                    + " in the last " + window + " days";
            offers.add(new OfferResponse(
                    PromotionResponse.of(p, notificationRepository.countByPromotionId(p.getId())), times, reason));
        }
        offers.sort(Comparator.comparingInt(OfferResponse::timesBought).reversed());
        return offers;
    }
}
