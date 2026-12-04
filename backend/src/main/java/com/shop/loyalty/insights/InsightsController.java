package com.shop.loyalty.insights;

import com.shop.loyalty.insights.InsightsDtos.CustomerInsights;
import com.shop.loyalty.insights.InsightsDtos.StoreInsights;
import com.shop.loyalty.notification.NotificationDispatcher;
import com.shop.loyalty.preference.PreferenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class InsightsController {

    private final InsightsService insightsService;
    private final PreferenceService preferenceService;
    private final NotificationDispatcher dispatcher;

    @GetMapping("/customers/{customerId}/insights")
    public CustomerInsights customer(@PathVariable Long customerId) {
        return insightsService.forCustomer(customerId);
    }

    @GetMapping("/admin/insights")
    public StoreInsights store() {
        return insightsService.forStore();
    }

    /** Same work as the nightly jobs, on demand: rebuild profiles, then notify for active promotions. */
    @PostMapping("/admin/recompute")
    public Map<String, Integer> recompute() {
        int customers = preferenceService.recomputeAll();
        int notified = dispatcher.dispatchAllActive();
        return Map.of("customersProfiled", customers, "notificationsCreated", notified);
    }
}
