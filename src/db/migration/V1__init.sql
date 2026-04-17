-- AfriBank Database Schema
-- V1__init.sql — Creates all 8 tables

-- 1. Core identity table (BUID = Banking Universal Identifier)
CREATE TABLE identities (
    buid        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 2. Human-readable @handle mapped to BUID
CREATE TABLE handles (
    handle      VARCHAR(30) PRIMARY KEY,
    buid        UUID NOT NULL REFERENCES identities(buid),
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 3. Device public keys for ECDSA authentication
CREATE TABLE device_keys (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buid        UUID NOT NULL REFERENCES identities(buid),
    public_key  TEXT NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 4. One-time authentication challenges (nonce)
CREATE TABLE auth_challenges (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buid        UUID NOT NULL REFERENCES identities(buid),
    nonce       VARCHAR(64) NOT NULL,
    used        BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at  TIMESTAMP NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 5. Multi-currency wallet balances
CREATE TABLE accounts (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buid        UUID NOT NULL REFERENCES identities(buid),
    currency    VARCHAR(3) NOT NULL DEFAULT 'USD',
    balance     NUMERIC(19,4) NOT NULL DEFAULT 0,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(buid, currency)
);

-- 6. Immutable transaction ledger (insert-only)
CREATE TABLE transactions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    idempotency_key     UUID NOT NULL UNIQUE,
    sender_buid         UUID NOT NULL REFERENCES identities(buid),
    recipient_handle    VARCHAR(30) NOT NULL,
    amount              NUMERIC(19,4) NOT NULL,
    from_currency       VARCHAR(3) NOT NULL,
    to_currency         VARCHAR(3) NOT NULL,
    fx_rate             NUMERIC(19,6),
    status              VARCHAR(20) NOT NULL DEFAULT 'SETTLED',
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    settled_at          TIMESTAMP
);

-- 7. FX rates from ECB
CREATE TABLE fx_rates (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    from_ccy    VARCHAR(3) NOT NULL,
    to_ccy      VARCHAR(3) NOT NULL,
    rate        NUMERIC(19,6) NOT NULL,
    fetched_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    valid_until TIMESTAMP NOT NULL,
    UNIQUE(from_ccy, to_ccy)
);

-- 8. Offline queue for transfers when device has no connectivity
CREATE TABLE offline_queue (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    buid        UUID NOT NULL REFERENCES identities(buid),
    payload     JSONB NOT NULL,
    processed   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMP
);

-- Indexes for performance
CREATE INDEX idx_handles_buid ON handles(buid);
CREATE INDEX idx_device_keys_buid ON device_keys(buid);
CREATE INDEX idx_transactions_sender ON transactions(sender_buid);
CREATE INDEX idx_transactions_idempotency ON transactions(idempotency_key);
CREATE INDEX idx_offline_queue_buid ON offline_queue(buid);
CREATE INDEX idx_offline_queue_processed ON offline_queue(processed);
CREATE INDEX idx_fx_rates_pair ON fx_rates(from_ccy, to_ccy);
