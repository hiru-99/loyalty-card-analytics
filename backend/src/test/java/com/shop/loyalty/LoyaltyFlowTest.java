package com.shop.loyalty;

import com.shop.loyalty.customer.CustomerDtos.CustomerResponse;
import com.shop.loyalty.customer.CustomerService;
import com.shop.loyalty.insights.InsightsDtos.CustomerInsights;
import com.shop.loyalty.insights.InsightsDtos.StoreInsights;
import com.shop.loyalty.insights.InsightsService;
import com.shop.loyalty.notification.NotificationRepository;
import com.shop.loyalty.promotion.Promotion;
import com.shop.loyalty.promotion.PromotionDtos.PromotionRequest;
import com.shop.loyalty.promotion.PromotionDtos.PromotionResponse;
import com.shop.loyalty.promotion.PromotionService;
import com.shop.loyalty.purchase.PurchaseDtos.CheckoutItem;
import com.shop.loyalty.purchase.PurchaseDtos.CheckoutRequest;
import com.shop.loyalty.purchase.PurchaseDtos.PurchaseResponse;
import com.shop.loyalty.purchase.PurchaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the whole app on in-memory H2 (MySQL mode): Flyway schema, demo seeder,
 * buying profiles, promotion matching and notifications.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:loyalty;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.seed.enabled=true",
        "app.mail.enabled=false"
})
class LoyaltyFlowTest {

    @Autowired CustomerService customerService;
    @Autowired InsightsService insightsService;
    @Autowired PurchaseService purchaseService;
    @Autowired PromotionService promotionService;
    @Autowired NotificationRepository notificationRepository;

    @Test
    void seededDataProducesBuyingProfilesAndNotifications() throws Exception {
        List<CustomerResponse> customers = customerService.findAll();
        assertThat(customers).hasSize(30);

        CustomerResponse customer = customers.get(0);
        CustomerInsights insights = insightsService.forCustomer(customer.id());
        assertThat(insights.summary().visits()).isGreaterThan(10);
        assertThat(insights.topProducts()).isNotEmpty();
        assertThat(insights.topProducts().get(0).avgIntervalDays()).isNotNull();
        assertThat(insights.topBrands()).isNotEmpty();
        assertThat(insights.monthlySpend()).hasSize(6);

        StoreInsights store = insightsService.forStore();
        assertThat(store.purchases()).isPositive();
        assertThat(store.topBrands()).isNotEmpty();

        // Seeded active promotions notify matching customers asynchronously.
        waitFor(() -> notificationRepository.count() > 0);
        assertThat(promotionService.findAll()).hasSizeGreaterThanOrEqualTo(3); // other tests may add more
    }

    @Test
    void newPromotionNotifiesFrequentBuyersOfTheProduct() throws Exception {
        CustomerResponse customer = customerService.findAll().get(1);
        Long productId = insightsService.forCustomer(customer.id()).topProducts().get(0).productId();

        // Make sure this customer clearly qualifies (min-purchases = 3).
        for (int i = 0; i < 3; i++) {
            PurchaseResponse r = purchaseService.checkout(new CheckoutRequest(customer.cardNumber(), "Test",
                    List.of(new CheckoutItem(productId, 1))));
            assertThat(r.pointsBalance()).isGreaterThanOrEqualTo(customer.pointsBalance());
        }

        PromotionResponse promo = promotionService.create(new PromotionRequest("Test deal", null,
                Promotion.DiscountType.PERCENTAGE, BigDecimal.TEN, Promotion.TargetType.PRODUCT, productId,
                LocalDate.now(), LocalDate.now().plusDays(3)));

        waitFor(() -> notificationRepository.existsByCustomerIdAndPromotionId(customer.id(), promo.id()));
        assertThat(promotionService.offersFor(customer.id()))
                .anyMatch(o -> o.promotion().id().equals(promo.id()));
    }

    private static void waitFor(java.util.function.BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 100 && !condition.getAsBoolean(); i++) {
            Thread.sleep(100);
        }
        assertThat(condition.getAsBoolean()).as("condition met within 10s").isTrue();
    }
}
