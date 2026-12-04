CREATE TABLE category (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE brand (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE product (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku         VARCHAR(50)    NOT NULL UNIQUE,
    name        VARCHAR(150)   NOT NULL,
    brand_id    BIGINT         NOT NULL,
    category_id BIGINT         NOT NULL,
    price       DECIMAL(10, 2) NOT NULL,
    active      BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_product_brand FOREIGN KEY (brand_id) REFERENCES brand (id),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (id)
);

CREATE TABLE customer (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name   VARCHAR(100) NOT NULL,
    last_name    VARCHAR(100) NOT NULL,
    email        VARCHAR(150) NOT NULL UNIQUE,
    phone        VARCHAR(30),
    email_opt_in BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   DATETIME     NOT NULL
);

CREATE TABLE loyalty_card (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    card_number    VARCHAR(20) NOT NULL UNIQUE,
    customer_id    BIGINT      NOT NULL UNIQUE,
    points_balance INT         NOT NULL DEFAULT 0,
    status         VARCHAR(20) NOT NULL,
    issued_at      DATETIME    NOT NULL,
    CONSTRAINT fk_card_customer FOREIGN KEY (customer_id) REFERENCES customer (id)
);

CREATE TABLE purchase (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    card_id       BIGINT         NOT NULL,
    branch        VARCHAR(100),
    total_amount  DECIMAL(12, 2) NOT NULL,
    points_earned INT            NOT NULL,
    purchased_at  DATETIME       NOT NULL,
    CONSTRAINT fk_purchase_card FOREIGN KEY (card_id) REFERENCES loyalty_card (id),
    INDEX idx_purchase_card_date (card_id, purchased_at),
    INDEX idx_purchase_date (purchased_at)
);

CREATE TABLE purchase_item (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_id BIGINT         NOT NULL,
    product_id  BIGINT         NOT NULL,
    quantity    INT            NOT NULL,
    unit_price  DECIMAL(10, 2) NOT NULL,
    line_total  DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_item_purchase FOREIGN KEY (purchase_id) REFERENCES purchase (id) ON DELETE CASCADE,
    CONSTRAINT fk_item_product FOREIGN KEY (product_id) REFERENCES product (id)
);

CREATE TABLE promotion (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    title          VARCHAR(150)   NOT NULL,
    description    VARCHAR(500),
    discount_type  VARCHAR(20)    NOT NULL,
    discount_value DECIMAL(10, 2) NOT NULL,
    target_type    VARCHAR(20)    NOT NULL,
    product_id     BIGINT,
    brand_id       BIGINT,
    category_id    BIGINT,
    start_date     DATE           NOT NULL,
    end_date       DATE           NOT NULL,
    created_at     DATETIME       NOT NULL,
    CONSTRAINT fk_promo_product FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT fk_promo_brand FOREIGN KEY (brand_id) REFERENCES brand (id),
    CONSTRAINT fk_promo_category FOREIGN KEY (category_id) REFERENCES category (id)
);

-- Buying profile per customer & product, rebuilt from purchase history.
CREATE TABLE customer_product_preference (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id        BIGINT   NOT NULL,
    product_id         BIGINT   NOT NULL,
    purchase_count     INT      NOT NULL,
    total_quantity     INT      NOT NULL,
    first_purchased_at DATETIME NOT NULL,
    last_purchased_at  DATETIME NOT NULL,
    avg_interval_days  DOUBLE,
    score              DOUBLE   NOT NULL,
    updated_at         DATETIME NOT NULL,
    CONSTRAINT uq_cpp UNIQUE (customer_id, product_id),
    CONSTRAINT fk_cpp_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_cpp_product FOREIGN KEY (product_id) REFERENCES product (id),
    INDEX idx_cpp_product (product_id, purchase_count)
);

-- Buying profile per customer & brand.
CREATE TABLE customer_brand_preference (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id       BIGINT         NOT NULL,
    brand_id          BIGINT         NOT NULL,
    purchase_count    INT            NOT NULL,
    total_quantity    INT            NOT NULL,
    total_spent       DECIMAL(12, 2) NOT NULL,
    last_purchased_at DATETIME       NOT NULL,
    score             DOUBLE         NOT NULL,
    updated_at        DATETIME       NOT NULL,
    CONSTRAINT uq_cbp UNIQUE (customer_id, brand_id),
    CONSTRAINT fk_cbp_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_cbp_brand FOREIGN KEY (brand_id) REFERENCES brand (id),
    INDEX idx_cbp_brand (brand_id, purchase_count)
);

CREATE TABLE notification (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id  BIGINT        NOT NULL,
    promotion_id BIGINT,
    title        VARCHAR(200)  NOT NULL,
    message      VARCHAR(1000) NOT NULL,
    is_read      BOOLEAN       NOT NULL DEFAULT FALSE,
    email_status VARCHAR(20)   NOT NULL,
    created_at   DATETIME      NOT NULL,
    read_at      DATETIME,
    CONSTRAINT uq_notification_customer_promo UNIQUE (customer_id, promotion_id),
    CONSTRAINT fk_notification_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT fk_notification_promotion FOREIGN KEY (promotion_id) REFERENCES promotion (id),
    INDEX idx_notification_customer (customer_id, created_at)
);
