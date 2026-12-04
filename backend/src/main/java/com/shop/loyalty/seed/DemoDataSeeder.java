package com.shop.loyalty.seed;

import com.shop.loyalty.catalog.*;
import com.shop.loyalty.customer.Customer;
import com.shop.loyalty.customer.CustomerRepository;
import com.shop.loyalty.customer.CustomerService;
import com.shop.loyalty.customer.LoyaltyCard;
import com.shop.loyalty.preference.PreferenceService;
import com.shop.loyalty.promotion.Promotion.DiscountType;
import com.shop.loyalty.promotion.Promotion.TargetType;
import com.shop.loyalty.promotion.PromotionDtos.PromotionRequest;
import com.shop.loyalty.promotion.PromotionService;
import com.shop.loyalty.purchase.PurchaseDtos.CheckoutItem;
import com.shop.loyalty.purchase.PurchaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Fills an empty database with a supermarket catalog, 30 customers and ~6 months of
 * habit-driven purchases, then creates a few promotions so notifications appear straight away.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final String[] BRANCHES = {"Colombo 07", "Nugegoda", "Rajagiriya", "Kandy City Centre", "Galle"};

    private static final String[][] CUSTOMERS = {
            {"Nimal", "Perera"}, {"Kasuni", "Fernando"}, {"Tharindu", "Silva"}, {"Dilini", "Jayasinghe"},
            {"Ruwan", "Wickramasinghe"}, {"Ishara", "Bandara"}, {"Chamara", "Rajapaksha"}, {"Sanduni", "Herath"},
            {"Kasun", "Dissanayake"}, {"Nadeesha", "Gunawardena"}, {"Pradeep", "Kumara"}, {"Hiruni", "Senanayake"},
            {"Lahiru", "Weerasekara"}, {"Anjali", "Mendis"}, {"Sachith", "Abeysekera"}, {"Malsha", "Ranasinghe"},
            {"Janith", "Karunaratne"}, {"Thilini", "Samarasinghe"}, {"Dinesh", "Ekanayake"}, {"Nethmi", "Wijesinghe"},
            {"Asela", "Amarasinghe"}, {"Upeksha", "Liyanage"}, {"Gayan", "Pathirana"}, {"Shehani", "De Silva"},
            {"Mahesh", "Ratnayake"}, {"Oshadi", "Kodikara"}, {"Isuru", "Hettiarachchi"}, {"Piumi", "Gamage"},
            {"Ravindu", "Munasinghe"}, {"Yasodha", "Siriwardena"}
    };

    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final PurchaseService purchaseService;
    private final PreferenceService preferenceService;
    private final PromotionService promotionService;
    private final TransactionTemplate tx;

    @Override
    public void run(String... args) {
        if (customerRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo data...");
        Map<String, Product> products = tx.execute(status -> seedCatalog());
        tx.executeWithoutResult(status -> seedCustomersAndPurchases(new ArrayList<>(products.values())));
        preferenceService.recomputeAll();
        seedPromotions(products);
        log.info("Demo data ready: {} products, {} customers", products.size(), CUSTOMERS.length);
    }

    // ---- catalog ------------------------------------------------------------------------------

    private Map<String, Product> seedCatalog() {
        Map<String, Category> cats = new HashMap<>();
        for (String c : List.of("Dairy", "Beverages", "Biscuits & Snacks", "Rice & Grains", "Household",
                "Personal Care", "Bakery & Noodles", "Spices")) {
            cats.put(c, categoryRepository.save(new Category(c)));
        }
        Map<String, Brand> brands = new HashMap<>();
        Map<String, Product> products = new LinkedHashMap<>();
        Object[][] rows = {
                // sku, name, brand, category, price
                {"DAI-001", "Anchor Full Cream Milk Powder 400g", "Anchor", "Dairy", 1150},
                {"DAI-002", "Anchor Full Cream Milk Powder 1kg", "Anchor", "Dairy", 2650},
                {"DAI-003", "Highland Fresh Milk 1L", "Highland", "Dairy", 480},
                {"DAI-004", "Highland Set Yoghurt 80g", "Highland", "Dairy", 90},
                {"DAI-005", "Pelwatte Butter 200g", "Pelwatte", "Dairy", 950},
                {"DAI-006", "Pelwatte Milk Powder 400g", "Pelwatte", "Dairy", 1080},
                {"BEV-001", "Dilmah Pure Ceylon Tea 200g", "Dilmah", "Beverages", 890},
                {"BEV-002", "Lipton Ceylonta Tea 200g", "Lipton", "Beverages", 760},
                {"BEV-003", "Elephant House Ginger Beer 1L", "Elephant House", "Beverages", 320},
                {"BEV-004", "Elephant House Cream Soda 1.5L", "Elephant House", "Beverages", 380},
                {"BEV-005", "Milo Chocolate Malt 400g", "Nestle", "Beverages", 1250},
                {"BEV-006", "Nescafe Classic 50g", "Nestle", "Beverages", 980},
                {"BIS-001", "Maliban Cream Crackers 490g", "Maliban", "Biscuits & Snacks", 560},
                {"BIS-002", "Maliban Chocolate Cream 200g", "Maliban", "Biscuits & Snacks", 340},
                {"BIS-003", "Munchee Lemon Puff 200g", "Munchee", "Biscuits & Snacks", 320},
                {"BIS-004", "Munchee Cream Crackers 490g", "Munchee", "Biscuits & Snacks", 540},
                {"RIC-001", "Araliya Keeri Samba 5kg", "Araliya", "Rice & Grains", 1650},
                {"RIC-002", "Araliya Nadu Rice 5kg", "Araliya", "Rice & Grains", 1300},
                {"RIC-003", "Nipuna Red Raw Rice 5kg", "Nipuna", "Rice & Grains", 1400},
                {"HOU-001", "Sunlight Washing Bar 120g", "Sunlight", "Household", 140},
                {"HOU-002", "Sunlight Dishwash Liquid 500ml", "Sunlight", "Household", 450},
                {"HOU-003", "Surf Excel Washing Powder 1kg", "Surf Excel", "Household", 1100},
                {"PER-001", "Signal Toothpaste 120g", "Signal", "Personal Care", 360},
                {"PER-002", "Clogard Toothpaste 120g", "Clogard", "Personal Care", 330},
                {"PER-003", "Lifebuoy Soap 100g", "Lifebuoy", "Personal Care", 180},
                {"BAK-001", "Prima Kottu Mee 400g", "Prima", "Bakery & Noodles", 350},
                {"BAK-002", "Prima Sandwich Bread 450g", "Prima", "Bakery & Noodles", 200},
                {"SPI-001", "MD Chilli Powder 100g", "MD", "Spices", 320},
                {"SPI-002", "MD Curry Powder 100g", "MD", "Spices", 300},
        };
        for (Object[] r : rows) {
            Brand brand = brands.computeIfAbsent((String) r[2], n -> brandRepository.save(new Brand(n)));
            Product p = new Product((String) r[0], (String) r[1], brand, cats.get((String) r[3]),
                    BigDecimal.valueOf((Integer) r[4]));
            products.put((String) r[0], productRepository.save(p));
        }
        return products;
    }

    // ---- customers & purchase history ----------------------------------------------------------

    private record Habit(Product product, int intervalDays, int quantity) {
    }

    private void seedCustomersAndPurchases(List<Product> products) {
        Random rnd = new Random(42);
        LocalDateTime now = LocalDateTime.now();
        LocalDate start = now.toLocalDate().minusDays(180);

        for (int c = 0; c < CUSTOMERS.length; c++) {
            String first = CUSTOMERS[c][0];
            String last = CUSTOMERS[c][1];
            Customer customer = new Customer(first, last,
                    (first + "." + last).toLowerCase().replace(" ", "") + "@example.com",
                    "07" + (1 + rnd.nextInt(8)) + String.format("%07d", rnd.nextInt(10_000_000)));
            customer.setEmailOptIn(c % 7 != 6); // a few customers opted out of email
            customer.attachCard(new LoyaltyCard(customerService.generateCardNumber()));
            customerRepository.save(customer);
            LoyaltyCard card = customer.getCard();

            // Each customer has 4–7 regular products, each bought every 7–28 days.
            List<Product> shuffled = new ArrayList<>(products);
            Collections.shuffle(shuffled, rnd);
            List<Habit> habits = shuffled.subList(0, 4 + rnd.nextInt(4)).stream()
                    .map(p -> new Habit(p, 7 + rnd.nextInt(22), 1 + rnd.nextInt(2)))
                    .toList();
            Map<Habit, LocalDate> nextDue = new HashMap<>();
            habits.forEach(h -> nextDue.put(h, start.plusDays(rnd.nextInt(h.intervalDays()))));

            String homeBranch = BRANCHES[rnd.nextInt(BRANCHES.length)];
            int visitGap = 3 + rnd.nextInt(6);
            LocalDate day = start.plusDays(rnd.nextInt(5));

            while (day.isBefore(now.toLocalDate())) {
                Map<Long, Integer> basket = new LinkedHashMap<>();
                for (Habit h : habits) {
                    if (!nextDue.get(h).isAfter(day)) {
                        basket.merge(h.product().getId(), h.quantity(), Integer::sum);
                        nextDue.put(h, day.plusDays(h.intervalDays() + rnd.nextInt(5) - 2));
                    }
                }
                int impulse = basket.isEmpty() ? 1 + rnd.nextInt(2) : rnd.nextInt(3);
                for (int i = 0; i < impulse; i++) {
                    basket.merge(products.get(rnd.nextInt(products.size())).getId(), 1, Integer::sum);
                }
                List<CheckoutItem> items = basket.entrySet().stream()
                        .map(e -> new CheckoutItem(e.getKey(), e.getValue())).toList();
                String branch = rnd.nextInt(10) < 8 ? homeBranch : BRANCHES[rnd.nextInt(BRANCHES.length)];
                LocalDateTime when = day.atTime(8 + rnd.nextInt(13), rnd.nextInt(60));
                purchaseService.record(card, branch, when, items);

                day = day.plusDays(Math.max(1, visitGap + rnd.nextInt(5) - 2));
            }
        }
    }

    // ---- promotions -----------------------------------------------------------------------------

    private void seedPromotions(Map<String, Product> products) {
        LocalDate today = LocalDate.now();
        Product anchor = products.get("DAI-001");
        Product rice = products.get("RIC-001");
        Product crackers = products.get("BIS-001");

        promotionService.create(new PromotionRequest("Anchor Month",
                "Valid on all Anchor products at every branch.", DiscountType.PERCENTAGE,
                BigDecimal.valueOf(15), TargetType.BRAND, anchor.getBrand().getId(),
                today.minusDays(2), today.plusDays(20)));
        promotionService.create(new PromotionRequest("Rice Saver",
                null, DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(200), TargetType.PRODUCT, rice.getId(),
                today, today.plusDays(10)));
        // Starts in the future — the daily 08:00 job will notify customers when it begins.
        promotionService.create(new PromotionRequest("Biscuit Bonanza",
                "10% off every biscuit pack.", DiscountType.PERCENTAGE, BigDecimal.valueOf(10),
                TargetType.CATEGORY, crackers.getCategory().getId(), today.plusDays(5), today.plusDays(15)));
    }
}
