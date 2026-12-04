package com.shop.loyalty.promotion;

import com.shop.loyalty.notification.NotificationDispatcher;
import com.shop.loyalty.promotion.PromotionDtos.OfferResponse;
import com.shop.loyalty.promotion.PromotionDtos.PromotionRequest;
import com.shop.loyalty.promotion.PromotionDtos.PromotionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PromotionController {

    private final PromotionService promotionService;
    private final NotificationDispatcher dispatcher;

    @GetMapping("/promotions")
    public List<PromotionResponse> list() {
        return promotionService.findAll();
    }

    @PostMapping("/promotions")
    @ResponseStatus(HttpStatus.CREATED)
    public PromotionResponse create(@Valid @RequestBody PromotionRequest request) {
        return promotionService.create(request);
    }

    /** Re-runs matching now (e.g. after profiles changed); already-notified customers are skipped. */
    @PostMapping("/promotions/{id}/notify")
    public Map<String, Integer> notifyNow(@PathVariable Long id) {
        return Map.of("notified", dispatcher.dispatchPromotion(id));
    }

    @GetMapping("/customers/{customerId}/offers")
    public List<OfferResponse> offers(@PathVariable Long customerId) {
        return promotionService.offersFor(customerId);
    }
}
