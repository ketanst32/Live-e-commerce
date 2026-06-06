-- ============================================================================
--  LiveShop — reference PostgreSQL schema.
--  Hibernate generates this automatically (ddl-auto: update); this file is for
--  reference and manual setup. Column types match the JPA entity mappings.
-- ============================================================================

CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    email       VARCHAR(255) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,          -- BCrypt hash
    full_name   VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL,          -- ADMIN | STREAMER | USER
    enabled     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE streamers (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL UNIQUE REFERENCES users(id),
    display_name VARCHAR(255) NOT NULL,
    bio          VARCHAR(1000),
    avatar_url   VARCHAR(255),
    approved     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE products (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255)   NOT NULL,
    description VARCHAR(4000),
    image_urls  VARCHAR(2000),                  -- comma-separated; first = primary
    price       NUMERIC(12,2)  NOT NULL,
    stock       INTEGER        NOT NULL,
    active      BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP      NOT NULL DEFAULT now()
);

CREATE TABLE streams (
    id                   BIGSERIAL PRIMARY KEY,
    title                VARCHAR(255) NOT NULL,
    description          VARCHAR(2000),
    streamer_id          BIGINT       NOT NULL REFERENCES streamers(id),
    status               VARCHAR(20)  NOT NULL,  -- SCHEDULED | LIVE | ENDED
    scheduled_start_time TIMESTAMP    NOT NULL,
    actual_start_time    TIMESTAMP,
    ended_at             TIMESTAMP,
    featured_product_id  BIGINT,                 -- currently "now showing" product
    playback_url         VARCHAR(255),           -- mock:// today; real HLS/WebRTC later
    peak_viewers         INTEGER      NOT NULL DEFAULT 0
);

-- product <-> stream assignment (supports 4+ products per stream)
CREATE TABLE stream_products (
    id            BIGSERIAL PRIMARY KEY,
    stream_id     BIGINT  NOT NULL REFERENCES streams(id) ON DELETE CASCADE,
    product_id    BIGINT  NOT NULL REFERENCES products(id),
    display_order INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_stream_product UNIQUE (stream_id, product_id)
);

CREATE TABLE orders (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT        NOT NULL REFERENCES users(id),
    stream_id  BIGINT        REFERENCES streams(id),    -- nullable: sales attribution
    status     VARCHAR(20)   NOT NULL,                  -- PENDING | PAID | CANCELLED
    total      NUMERIC(12,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE order_items (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT        NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id BIGINT        NOT NULL REFERENCES products(id),
    quantity   INTEGER       NOT NULL,
    unit_price NUMERIC(12,2) NOT NULL                   -- price snapshot at purchase
);

CREATE TABLE cart_items (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT  NOT NULL REFERENCES users(id),
    product_id      BIGINT  NOT NULL REFERENCES products(id),
    quantity        INTEGER NOT NULL,
    source_stream_id BIGINT,
    CONSTRAINT uq_user_product_cart UNIQUE (user_id, product_id)
);

CREATE TABLE stream_reminders (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT    NOT NULL REFERENCES users(id),
    stream_id  BIGINT    NOT NULL REFERENCES streams(id),
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_user_stream_reminder UNIQUE (user_id, stream_id)
);

-- Helpful indexes
CREATE INDEX idx_streams_status        ON streams(status);
CREATE INDEX idx_stream_products_strm  ON stream_products(stream_id);
CREATE INDEX idx_orders_stream         ON orders(stream_id);
CREATE INDEX idx_orders_user           ON orders(user_id);
CREATE INDEX idx_order_items_order     ON order_items(order_id);
