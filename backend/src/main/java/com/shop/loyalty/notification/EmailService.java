package com.shop.loyalty.notification;

import com.shop.loyalty.config.AppProperties;
import com.shop.loyalty.customer.Customer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Emails a notification to the customer. When {@code app.mail.enabled=false} the email is
 * only logged, so the app works without SMTP credentials.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final NotificationRepository notificationRepository;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties props;

    @Transactional
    public void send(Long notificationId) {
        Notification n = notificationRepository.findById(notificationId).orElse(null);
        if (n == null || n.getEmailStatus() != Notification.EmailStatus.PENDING) {
            return;
        }
        Customer customer = n.getCustomer();
        JavaMailSender sender = mailSender.getIfAvailable();

        if (!props.mail().enabled() || sender == null) {
            log.info("[email disabled] to={} subject=\"{}\"", customer.getEmail(), n.getTitle());
            n.setEmailStatus(Notification.EmailStatus.SKIPPED);
            return;
        }

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(props.mail().from());
        mail.setTo(customer.getEmail());
        mail.setSubject(n.getTitle());
        mail.setText(n.getMessage() + "\n\nShow your loyalty card at checkout to get the discount."
                + "\n\nTo stop these emails, update your preferences in the loyalty portal.");
        try {
            sender.send(mail);
            n.setEmailStatus(Notification.EmailStatus.SENT);
        } catch (MailException ex) {
            log.warn("Failed to email notification {} to {}: {}", n.getId(), customer.getEmail(), ex.getMessage());
            n.setEmailStatus(Notification.EmailStatus.FAILED);
        }
    }
}
