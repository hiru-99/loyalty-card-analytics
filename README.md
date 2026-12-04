# Loyalty Rewards

A small supermarket loyalty-card project I built to practise Spring Boot and React.

Every purchase scanned with a loyalty card updates that customer's buying profile: what they buy, how often, and when they're likely to buy it again. When the store creates a promotion, customers who regularly buy that product, brand or category get an in-app notification and an email.

I wanted to try building something closer to a real business problem than the usual CRUD app, and personalised offers seemed like a good one.


## Tech

- Backend: Java 21, Spring Boot 3.5, JPA, Flyway, MySQL 8
- Frontend: React 18, Vite, Recharts

## How the matching works

Each time a customer buys something, I count how many separate baskets it appeared in over the last 180 days. If that reaches 3 or more for the promoted product or brand, they get notified. For categories, I add up the purchases across all products in that category. Nobody gets notified twice for the same promotion.

There's also a nightly job that rebuilds all profiles and a morning job that checks for newly started promotions.

## Running it locally

You'll need Java 21, Node, and MySQL 8.

1. Create a MySQL user (the database is created automatically):
   ```sql
   CREATE USER 'loyalty'@'localhost' IDENTIFIED BY 'loyalty';
   GRANT ALL PRIVILEGES ON loyalty_db.* TO 'loyalty'@'localhost';
   ```
2. Create `backend/src/main/resources/application.yml` with your DB details (see `application-example.yml`).
3. Start the backend:
   ```
   cd backend
   mvn spring-boot:run
   ```
4. Start the frontend in another terminal:
   ```
   cd frontend
   npm install
   npm run dev
   ```

Open http://localhost:5173. On the first run it fills the database with demo customers, products and purchases so there's something to look at.

Emails are only printed to the console by default. To send real ones, set `MAIL_ENABLED=true` along with your SMTP details (a Gmail app password works).

## Trying it out

- Open the customer dashboard and switch between customers to see their profiles.
- In Store admin, create a promotion (say, 20% off a brand) and watch the "Notified" count update.
- Use the POS page to add purchases for a card.

## Tests

```
cd backend && mvn test
```

The tests run on in-memory H2, so you don't need MySQL for them.
