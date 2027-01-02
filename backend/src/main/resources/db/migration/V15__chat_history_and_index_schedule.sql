-- =====================================================================
-- Flyway migration V15 — Chatbot history and vector index scheduling
-- 1. Persist storefront chat conversations and messages for owner review
--    and file export (JSON, CSV, Markdown).
-- 2. Persist catalog vectorization schedule, change snapshot, and run
--    history with step-by-step progress tracking.
-- =====================================================================

CREATE TABLE shopflow.chat_conversations (
    id          VARCHAR(64)              PRIMARY KEY,
    user_id     BIGINT                   REFERENCES shopflow.users(id),
    source      VARCHAR(32)              NOT NULL DEFAULT 'STOREFRONT',
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_chat_conversations_updated ON shopflow.chat_conversations (updated_at DESC);

CREATE TABLE shopflow.chat_messages (
    id               BIGSERIAL                PRIMARY KEY,
    conversation_id  VARCHAR(64)              NOT NULL REFERENCES shopflow.chat_conversations(id) ON DELETE CASCADE,
    role             VARCHAR(16)              NOT NULL CHECK (role IN ('user', 'assistant')),
    content          TEXT                     NOT NULL,
    reply_source     VARCHAR(16)              NOT NULL CHECK (reply_source IN ('USER', 'RULE', 'AI', 'NO_MATCH', 'ERROR')),
    product_ids      TEXT,
    status           VARCHAR(16)              NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    error_code       VARCHAR(64),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_chat_messages_conversation ON shopflow.chat_messages (conversation_id, created_at, id);

CREATE TABLE shopflow.catalog_index_settings (
    id                        INT                      PRIMARY KEY CHECK (id = 1),
    interval_days             INT                      CHECK (interval_days IS NULL OR (interval_days >= 1 AND interval_days <= 30)),
    product_change_threshold  INT                      CHECK (product_change_threshold IS NULL OR (product_change_threshold >= 1 AND product_change_threshold <= 10000)),
    last_indexed_at           TIMESTAMP WITH TIME ZONE,
    next_run_at               TIMESTAMP WITH TIME ZONE,
    last_indexed_hashes       TEXT,
    pending_product_changes   INT                      NOT NULL DEFAULT 0 CHECK (pending_product_changes >= 0),
    updated_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO shopflow.catalog_index_settings (id, interval_days, product_change_threshold, pending_product_changes)
VALUES (1, NULL, NULL, 0);

CREATE TABLE shopflow.catalog_index_runs (
    id                    BIGSERIAL                PRIMARY KEY,
    trigger_type          VARCHAR(24)              NOT NULL CHECK (trigger_type IN ('MANUAL', 'SCHEDULE', 'PRODUCT_THRESHOLD')),
    status                VARCHAR(16)              NOT NULL CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED')),
    total_products        INT                      NOT NULL DEFAULT 0 CHECK (total_products >= 0),
    processed_products    INT                      NOT NULL DEFAULT 0 CHECK (processed_products >= 0),
    indexed_count         INT                      NOT NULL DEFAULT 0 CHECK (indexed_count >= 0),
    removed_count         INT                      NOT NULL DEFAULT 0 CHECK (removed_count >= 0),
    dimensions            INT                      NOT NULL DEFAULT 0 CHECK (dimensions >= 0),
    current_step          VARCHAR(120),
    current_product_name  VARCHAR(255),
    error_message         TEXT,
    started_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at           TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_catalog_index_runs_started ON shopflow.catalog_index_runs (started_at DESC, id DESC);
