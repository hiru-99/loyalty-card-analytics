package com.shop.loyalty.purchase;

import com.shop.loyalty.catalog.Product;
import com.shop.loyalty.catalog.ProductRepository;
import com.shop.loyalty.common.NotFoundException;
import com.shop.loyalty.customer.CustomerService;
import com.shop.loyalty.customer.LoyaltyCard;
import com.shop.loyalty.preference.PreferenceService;
import com.shop.loyalty.purchase.PurchaseDtos.CheckoutItem;
import com.shop.loyalty.purchase.PurchaseDtos.CheckoutRequest;
import com.shop.loyalty.purchase.PurchaseDtos.PurchaseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PurchaseService {

    /** 1 loyalty point for every Rs. 100 spent. */
    private static final BigDecimal RUPEES_PER_POINT = BigDecimal.valueOf(100);

    private final PurchaseRepository purchaseRepository;
    private final ProductRepository productRepository;
    private final CustomerService customerService;
    private final PreferenceService preferenceService;
    private final ApplicationEventPublisher events;

    /** POS checkout: records the basket against the loyalty card and refreshes the buying profile. */
    @Transactional
    public PurchaseResponse checkout(CheckoutRequest request) {
        LoyaltyCard card = customerService.getCard(request.cardNumber());
        if (card.getStatus() != LoyaltyCard.Status.ACTIVE) {
            throw new IllegalStateException("Loyalty card " + card.getCardNumber() + " is " + card.getStatus());
        }

        Purchase purchase = record(card, request.branch(), LocalDateTime.now(), request.items());
        Long customerId = card.getCustomer().getId();
        preferenceService.recomputeForCustomer(customerId);
        events.publishEvent(new PurchaseCompletedEvent(purchase.getId(), customerId));
        return PurchaseResponse.of(purchase);
    }

    /** Persists a purchase and awards points. Also used by the demo data seeder. */
    @Transactional
    public Purchase record(LoyaltyCard card, String branch, LocalDateTime when, List<CheckoutItem> items) {
        Purchase purchase = new Purchase(card, branch, when);
        for (CheckoutItem item : items) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new NotFoundException("Product", item.productId()));
            if (!product.isActive()) {
                throw new IllegalStateException("Product " + product.getName() + " is not available");
            }
            purchase.addItem(new PurchaseItem(product, item.quantity()));
        }
        int points = purchase.getTotalAmount().divide(RUPEES_PER_POINT, 0, RoundingMode.FLOOR).intValue();
        purchase.setPointsEarned(points);
        card.addPoints(points);
        return purchaseRepository.save(purchase);
    }

    @Transactional(readOnly = true)
    public List<PurchaseResponse> history(Long customerId, int limit) {
        return purchaseRepository
                .findByCardCustomerIdOrderByPurchasedAtDesc(customerId, PageRequest.of(0, Math.min(limit, 100)))
                .stream().map(PurchaseResponse::of).toList();
    }
}
