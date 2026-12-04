# Loyalty Rewards: purchase analytics and personalised offers

A supermarket loyalty-card system. Every purchase scanned with a loyalty card builds a
**buying profile** for the customer: which products and brands they buy, how often, and when
they'll probably buy again. When the store creates a **promotion**, customers who frequently buy
the discounted product, brand or category get an **in-app notification and an email**.

- **Backend:** Java 21, Spring Boot 3.5, Spring Data JPA, Flyway, Spring Mail, MySQL 8
- **Frontend:** React 18, Vite, React Router, Recharts

```
loyalty/
├── backend/    Spring Boot API (port 8090)
└── frontend/   React app (port 5173, proxies /api → 8090)
```

## How it works

```
POS checkout ──► purchase + items ──► PreferenceService ──► customer_product_preference
   (card)                              (per customer)        customer_brand_preference
                                                                     │
Admin creates promotion ──► PromotionMatcher ◄───────────────────────┘
                                   │  customers who bought the target ≥ 3× in 180 days
                                   ▼
                          notification (in-app) ──► EmailService (SMTP or console log)
```

| Concept | Where | Notes |
|---|---|---|
| Buying profile | `preference/PreferenceService` | Per product & brand: times bought (distinct baskets), quantity, avg days between purchases, recency-weighted score `count × e^(-daysSinceLast/45)` |
| Next expected purchase | `insights/InsightsService` | `lastPurchased + avgInterval`, shown as "Due soon" or "Overdue" on the dashboard |
| Matching | `promotion/PromotionMatcher` | PRODUCT/BRAND: purchase count ≥ `app.preferences.min-purchases`. CATEGORY: sum across the category's products |
| Notify triggers | `notification/NotificationDispatcher` | (1) promotion created (async, after commit) (2) after each purchase, for running promotions (3) daily 08:00 job, for promotions that just started. A customer is never notified twice for the same promotion (DB unique key) |
| Scheduled jobs | `scheduler/LoyaltyJobs` | 02:00 rebuilds all profiles; 08:00 notifies for active promotions |
| Demo data | `seed/DemoDataSeeder` | On an empty DB: 29 products, 30 customers, about 6 months of habit-driven purchases, 3 promotions |

## Setup

### 1. MySQL

Install MySQL 8, then create a user. The database itself is created automatically.

```sql
CREATE USER 'loyalty'@'localhost' IDENTIFIED BY 'loyalty';
GRANT ALL PRIVILEGES ON loyalty_db.* TO 'loyalty'@'localhost';
```

### 2. Backend config: create `backend/src/main/resources/application.yml`

```yaml
server:
  port: 8090

spring:
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:loyalty_db}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
    username: ${DB_USERNAME:loyalty}
    password: ${DB_PASSWORD:loyalty}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: none          # schema is owned by Flyway (db/migration)
    properties:
      hibernate:
        jdbc.time_zone: UTC
        default_batch_fetch_size: 50
  mail:
    host: ${MAIL_HOST:smtp.gmail.com}
    port: ${MAIL_PORT:587}
    username: ${MAIL_USERNAME:}
    password: ${MAIL_PASSWORD:}
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true

app:
  mail:
    enabled: ${MAIL_ENABLED:false}   # false = emails are logged to the console only
    from: ${MAIL_FROM:no-reply@loyalty.local}
  preferences:
    window-days: 180                 # look-back window for buying profiles
    min-purchases: 3                 # bought at least this often → gets notified
  seed:
    enabled: ${SEED_ENABLED:true}    # demo data on an empty database
  cors:
    allowed-origins: http://localhost:5173
```

Every `app.*` value has a built-in default (`config/AppProperties`), so only `spring.datasource`
is strictly required.

### 3. Run

```bash
# backend (Flyway creates the tables, then the seeder fills them)
cd backend
mvn spring-boot:run

# frontend, in a second terminal
cd frontend
npm install
npm run dev        # http://localhost:5173
```

### 4. Turning on real email (optional)

For Gmail, create an [App Password](https://myaccount.google.com/apppasswords), then:

```powershell
$env:MAIL_ENABLED="true"; $env:MAIL_USERNAME="you@gmail.com"; $env:MAIL_PASSWORD="<app password>"; $env:MAIL_FROM="you@gmail.com"
mvn spring-boot:run
```

Seeded customers have `@example.com` addresses, so register yourself under **Store admin →
Customers** with your real email. Then buy something 3+ times at the **POS** and create a promotion
on it. For testing without a real inbox, [Mailtrap](https://mailtrap.io) SMTP works with the same
variables.

## Try the flow

1. **Customer → My dashboard**: switch customers with "Signed in as". You'll see regular buys,
   how often, next expected date, favourite brands and monthly spend.
2. **Store admin → Promotions**: create e.g. 20% off a brand. The "Notified" column fills in
   within a second or two.
3. Back in **Customer → Notifications** and **Offers for me**, matching customers see the offer
   and the reason ("You bought Anchor products 9 times in the last 180 days").
4. **Store admin → POS checkout**: scan a card (the field autocompletes card numbers), add items,
   then check out. Points and the profile update right away.

## REST API

| Method | Path | Purpose |
|---|---|---|
| GET/POST | `/api/customers` | list / register (issues a card) |
| GET | `/api/customers/{id}` · `/api/cards/{cardNumber}` | customer by id / by card |
| GET | `/api/customers/{id}/insights` | buying profile, top products and brands, spend |
| GET | `/api/customers/{id}/purchases?limit=20` | purchase history |
| GET | `/api/customers/{id}/offers` | active promotions relevant to the customer |
| GET | `/api/customers/{id}/notifications` (+ `/unread-count`) | inbox |
| PATCH | `/api/notifications/{id}/read` · `/api/customers/{id}/notifications/read-all` | mark read |
| POST | `/api/purchases` | POS checkout `{cardNumber, branch, items:[{productId, quantity}]}` |
| GET/POST | `/api/products` · `/api/brands` · `/api/categories` | catalog |
| GET/POST | `/api/promotions` | list / create (triggers matching) |
| POST | `/api/promotions/{id}/notify` | re-run matching for one promotion |
| GET | `/api/admin/insights` | store-wide brand, product and category sales |
| POST | `/api/admin/recompute` | rebuild all profiles and notify (same as the nightly jobs) |

## Tests

```bash
cd backend && mvn test
```

`LoyaltyFlowTest` boots the whole app on in-memory H2 (MySQL mode), so no MySQL is needed. It runs
the Flyway schema and the seeder, then checks buying profiles, promotion matching and notifications.

## Not in the MVP yet (next steps)

- **Authentication:** the "Signed in as" picker simulates login. Add Spring Security + JWT, with
  CUSTOMER and ADMIN roles.
- Applying the discount at POS checkout. Promotions are currently notifications only.
- Points redemption, SMS or push channels, and a per-customer notification preferences page.
- Predictive reminders ("you usually buy rice around now") using `nextExpectedOn`.
