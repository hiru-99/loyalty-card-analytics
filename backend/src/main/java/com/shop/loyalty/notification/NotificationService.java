package com.shop.loyalty.notification;

import com.shop.loyalty.common.NotFoundException;
import com.shop.loyalty.customer.Customer;
import com.shop.loyalty.customer.CustomerRepository;
import com.shop.loyalty.promotion.Promotion;
import com.shop.loyalty.promotion.PromotionMatcher;
import com.shop.loyalty.promotion.PromotionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy");

    private final NotificationRepository notificationRepository;
    private final PromotionRepository promotionRepository;
    private final CustomerRepository customerRepository;
    private final PromotionMatcher matcher;

    public record NotificationResponse(Long id, String title, String message, boolean read,
                                       String emailStatus, LocalDateTime createdAt, Long promotionId) {
        static NotificationResponse of(Notification n) {
            return new NotificationResponse(n.getId(), n.getTitle(), n.getMessage(), n.isRead(),
                    n.getEmailStatus().name(), n.getCreatedAt(),
                    n.getPromotion() == null ? null : n.getPromotion().getId());
        }
    }

    /**
     * Creates in-app notifications for every customer who frequently buys what the promotion
     * discounts. Customers already notified about this promotion are skipped.
     *
     * @return ids of the newly created notifications (to be emailed)
     */
    @Transactional
    public List<Long> createForPromotion(Long promotionId) {
        Promotion promotion = promotionRepository.findById(promotionId)
                .orElseThrow(() -> new NotFoundException("Promotion", promotionId));
        if (!promotion.isActiveOn(LocalDate.now())) {
            return List.of();
        }
        List<Long> created = createFor(promotion, matcher.findInterestedCustomers(promotion));
        log.info("Promotion {} '{}': {} new notifications", promotionId, promotion.getTitle(), created.size());
        return created;
    }

    /**
     * After a purchase the customer's profile changes, so they may now qualify for
     * promotions that are already running.
     */
    @Transactional
    public List<Long> createForCustomerActivePromotions(Long customerId) {
        List<Long> created = new ArrayList<>();
        for (Promotion promotion : promotionRepository.findActiveOn(LocalDate.now())) {
            if (matcher.findInterestedCustomers(promotion).contains(customerId)) {
                created.addAll(createFor(promotion, Set.of(customerId)));
            }
        }
        return created;
    }

    private List<Long> createFor(Promotion promotion, Collection<Long> customerIds) {
        List<Long> created = new ArrayList<>();
        for (Long customerId : customerIds) {
            if (notificationRepository.existsByCustomerIdAndPromotionId(customerId, promotion.getId())) {
                continue;
            }
            Customer customer = customerRepository.findById(customerId).orElse(null);
            if (customer == null) {
                continue;
            }
            Notification n = notificationRepository.save(
                    new Notification(customer, promotion, title(promotion), message(customer, promotion)));
            created.add(n.getId());
        }
        return created;
    }

    private static String title(Promotion p) {
        return p.getDiscountLabel() + " on " + p.getTargetName() + "!";
    }

    private static String message(Customer c, Promotion p) {
        String why = switch (p.getTargetType()) {
            case PRODUCT -> p.getTargetName() + " is one of your regular buys";
            case BRAND -> "You often buy " + p.getTargetName() + " products";
            case CATEGORY -> "You often shop for " + p.getTargetName();
        };
        StringBuilder sb = new StringBuilder()
                .append("Hi ").append(c.getFirstName()).append(", ")
                .append(why).append(" — enjoy ").append(p.getDiscountLabel())
                .append(" until ").append(p.getEndDate().format(DATE)).append(".");
        if (p.getDescription() != null && !p.getDescription().isBlank()) {
            sb.append(' ').append(p.getDescription().trim());
        }
        return sb.toString();
    }

    // ---- inbox --------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<NotificationResponse> forCustomer(Long customerId) {
        return notificationRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(NotificationResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long customerId) {
        return notificationRepository.countByCustomerIdAndReadFalse(customerId);
    }

    @Transactional
    public NotificationResponse markRead(Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotFoundException("Notification", notificationId));
        n.markRead();
        return NotificationResponse.of(n);
    }

    @Transactional
    public int markAllRead(Long customerId) {
        return notificationRepository.markAllRead(customerId, LocalDateTime.now());
    }
}
