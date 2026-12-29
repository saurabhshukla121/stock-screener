CREATE SCHEMA IF NOT EXISTS reference;

CREATE TABLE reference.exchanges (
    id VARCHAR(16) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    time_zone VARCHAR(64) NOT NULL
);

CREATE TABLE reference.instruments (
    id UUID PRIMARY KEY,
    name VARCHAR(240) NOT NULL,
    instrument_type VARCHAR(32) NOT NULL,
    status VARCHAR(24) NOT NULL,
    is_synthetic BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT instruments_status_check CHECK (status IN ('ACTIVE', 'DELISTED'))
);

CREATE TABLE reference.listings (
    id UUID PRIMARY KEY,
    instrument_id UUID NOT NULL REFERENCES reference.instruments(id),
    exchange_id VARCHAR(16) NOT NULL REFERENCES reference.exchanges(id),
    currency VARCHAR(3) NOT NULL,
    is_primary BOOLEAN NOT NULL,
    listed_on DATE NOT NULL,
    delisted_on DATE
);

CREATE INDEX listings_instrument_idx ON reference.listings (instrument_id);

CREATE TABLE reference.symbol_history (
    listing_id UUID NOT NULL REFERENCES reference.listings(id),
    symbol VARCHAR(32) NOT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE,
    PRIMARY KEY (listing_id, valid_from),
    CONSTRAINT symbol_history_dates_check CHECK (valid_to IS NULL OR valid_to > valid_from)
);

CREATE INDEX symbol_history_symbol_idx ON reference.symbol_history (symbol);

-- Fictional catalog entries make the search flow visible without a market-data license.
INSERT INTO reference.exchanges (id, name, time_zone)
VALUES ('DEMO', 'Demo Exchange', 'America/New_York');

INSERT INTO reference.instruments (id, name, instrument_type, status, is_synthetic)
VALUES
    ('11111111-1111-4111-8111-111111111111', 'Northstar Demo Industries', 'EQUITY', 'ACTIVE', TRUE),
    ('22222222-2222-4222-8222-222222222222', 'Harbor Demo Holdings', 'EQUITY', 'ACTIVE', TRUE),
    ('33333333-3333-4333-8333-333333333333', 'Orchard Demo Systems', 'EQUITY', 'DELISTED', TRUE);

INSERT INTO reference.listings (id, instrument_id, exchange_id, currency, is_primary, listed_on, delisted_on)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '11111111-1111-4111-8111-111111111111', 'DEMO', 'USD', TRUE, '2020-01-01', NULL),
    ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', '22222222-2222-4222-8222-222222222222', 'DEMO', 'USD', TRUE, '2020-01-01', NULL),
    ('cccccccc-cccc-4ccc-8ccc-cccccccccccc', '33333333-3333-4333-8333-333333333333', 'DEMO', 'USD', TRUE, '2020-01-01', '2024-01-01');

INSERT INTO reference.symbol_history (listing_id, symbol, valid_from, valid_to)
VALUES
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'ZDEM', '2020-01-01', '2023-01-01'),
    ('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'ZNST', '2023-01-01', NULL),
    ('bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'ZHBR', '2020-01-01', NULL),
    ('cccccccc-cccc-4ccc-8ccc-cccccccccccc', 'ZORC', '2020-01-01', NULL);
