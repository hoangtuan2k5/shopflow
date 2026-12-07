-- =====================================================================
-- Flyway migration V11 — Add product categories, sizes, and size stock
-- =====================================================================

ALTER TABLE shopflow.products
    ADD COLUMN category VARCHAR(100);

CREATE INDEX idx_products_category ON shopflow.products (category);

CREATE TABLE shopflow.product_sizes (
    id          BIGSERIAL    PRIMARY KEY,
    product_id  BIGINT       NOT NULL,
    label       VARCHAR(50)  NOT NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_product_sizes_product
        FOREIGN KEY (product_id) REFERENCES shopflow.products(id) ON DELETE CASCADE,
    CONSTRAINT uq_product_sizes_product_label
        UNIQUE (product_id, label)
);

CREATE INDEX idx_product_sizes_product_id
    ON shopflow.product_sizes (product_id, sort_order, id);

CREATE TABLE shopflow.size_inventory_items (
    id              BIGSERIAL    PRIMARY KEY,
    size_id         BIGINT       NOT NULL UNIQUE,
    on_hand_stock   INT          NOT NULL DEFAULT 0 CHECK (on_hand_stock >= 0),
    reserved_stock  INT          NOT NULL DEFAULT 0 CHECK (reserved_stock >= 0),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_size_inventory_size
        FOREIGN KEY (size_id) REFERENCES shopflow.product_sizes(id) ON DELETE RESTRICT,
    CONSTRAINT chk_size_reserved_le_onhand
        CHECK (reserved_stock <= on_hand_stock)
);

ALTER TABLE shopflow.order_items
    ADD COLUMN size_id BIGINT;

ALTER TABLE shopflow.order_items
    ADD COLUMN size_label VARCHAR(50);

ALTER TABLE shopflow.order_items
    ADD CONSTRAINT fk_order_items_size
        FOREIGN KEY (size_id) REFERENCES shopflow.product_sizes(id) ON DELETE RESTRICT;

CREATE INDEX idx_order_items_size_id ON shopflow.order_items (size_id);

ALTER TABLE shopflow.stock_movements
    ADD COLUMN size_id BIGINT;

ALTER TABLE shopflow.stock_movements
    ADD CONSTRAINT fk_stock_movements_size
        FOREIGN KEY (size_id) REFERENCES shopflow.product_sizes(id) ON DELETE RESTRICT;

CREATE INDEX idx_stock_movements_size_created
    ON shopflow.stock_movements (size_id, created_at DESC);

ALTER TABLE shopflow.receiving_records
    ADD COLUMN size_id BIGINT;

ALTER TABLE shopflow.receiving_records
    ADD CONSTRAINT fk_receiving_records_size
        FOREIGN KEY (size_id) REFERENCES shopflow.product_sizes(id) ON DELETE RESTRICT;

CREATE INDEX idx_receiving_records_size_id ON shopflow.receiving_records (size_id);
