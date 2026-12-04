package com.shop.loyalty.notification;

import com.shop.loyalty.notification.NotificationService.NotificationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/customers/{customerId}/notifications")
    public List<NotificationResponse> list(@PathVariable Long customerId) {
        return notificationService.forCustomer(customerId);
    }

    @GetMapping("/customers/{customerId}/notifications/unread-count")
    public Map<String, Long> unreadCount(@PathVariable Long customerId) {
        return Map.of("count", notificationService.unreadCount(customerId));
    }

    @PatchMapping("/notifications/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markRead(id);
    }

    @PatchMapping("/customers/{customerId}/notifications/read-all")
    public Map<String, Integer> markAllRead(@PathVariable Long customerId) {
        return Map.of("updated", notificationService.markAllRead(customerId));
    }
}
