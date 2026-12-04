package com.shop.loyalty.notification;

import com.shop.loyalty.promotion.PromotionCreatedEvent;
import com.shop.loyalty.promotion.PromotionRepository;
import com.shop.loyalty.purchase.PurchaseCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDate;
import java.util.List;

/**
 * Creates notifications and sends their emails. Each step runs in its own transaction so a
 * slow or failing SMTP server never rolls back the in-app notifications.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDispatcher {

    private final NotificationService notificationService;
    private final EmailService emailService;
    private final PromotionRepository promotionRepository;

    /** New promotion saved → tell everyone who frequently buys the discounted item. */
    @Async
    @TransactionalEventListener
    public void onPromotionCreated(PromotionCreatedEvent event) {
        dispatchPromotion(event.promotionId());
    }

    /** Purchase saved → the customer may now qualify for a promotion that is already running. */
    @Async
    @TransactionalEventListener
    public void onPurchaseCompleted(PurchaseCompletedEvent event) {
        sendEmails(notificationService.createForCustomerActivePromotions(event.customerId()));
    }

    public int dispatchPromotion(Long promotionId) {
        List<Long> created = notificationService.createForPromotion(promotionId);
        sendEmails(created);
        return created.size();
    }

    public int dispatchAllActive() {
        int total = 0;
        for (Long id : promotionRepository.findActiveIdsOn(LocalDate.now())) {
            total += dispatchPromotion(id);
        }
        return total;
    }

    private void sendEmails(List<Long> notificationIds) {
        for (Long id : notificationIds) {
            try {
                emailService.send(id);
            } catch (RuntimeException ex) {
                log.warn("Email for notification {} failed: {}", id, ex.getMessage());
            }
        }
    }
}
