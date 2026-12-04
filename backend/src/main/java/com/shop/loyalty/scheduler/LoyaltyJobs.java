package com.shop.loyalty.scheduler;

import com.shop.loyalty.notification.NotificationDispatcher;
import com.shop.loyalty.preference.PreferenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoyaltyJobs {

    private final PreferenceService preferenceService;
    private final NotificationDispatcher dispatcher;

    /** Nightly: rebuild every buying profile so recency scores and habits stay current. */
    @Scheduled(cron = "${app.jobs.recompute-cron:0 0 2 * * *}")
    public void recomputePreferences() {
        preferenceService.recomputeAll();
    }

    /**
     * Every morning: notify customers about promotions that started today, or that they
     * newly qualify for. Customers are never notified twice about the same promotion.
     */
    @Scheduled(cron = "${app.jobs.notify-cron:0 0 8 * * *}")
    public void notifyActivePromotions() {
        int created = dispatcher.dispatchAllActive();
        log.info("Daily promotion run created {} notifications", created);
    }
}
