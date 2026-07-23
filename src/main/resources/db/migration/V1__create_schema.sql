CREATE TABLE IF NOT EXISTS orders (
                                      order_id        VARCHAR(20) PRIMARY KEY,
    customer_email  VARCHAR(255) NOT NULL,
    status          VARCHAR(50)  NOT NULL,
    items           TEXT         NOT NULL,
    total_amount    VARCHAR(20)  NOT NULL,
    order_date      DATE         NOT NULL,
    delivery_date   DATE,
    tracking_number VARCHAR(50),
    carrier         VARCHAR(50)
    );

CREATE TABLE IF NOT EXISTS customers (
                                         email                VARCHAR(255) PRIMARY KEY,
    name                 VARCHAR(255) NOT NULL,
    tier                 VARCHAR(20)  NOT NULL,
    total_orders         INT          NOT NULL DEFAULT 0,
    previous_complaints  INT          NOT NULL DEFAULT 0,
    blacklisted          BOOLEAN      NOT NULL DEFAULT FALSE
    );

CREATE INDEX idx_orders_customer_email ON orders(customer_email);