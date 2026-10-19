CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    wallet_id UUID NOT NULL REFERENCES wallets(id),
    type VARCHAR(20) NOT NULL,
    amount NUMERIC(20,4) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    psp_name VARCHAR(50),
    psp_reference VARCHAR(255),
    account_number VARCHAR(20),
    bank_code VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_payment_tx_wallet ON payment_transactions(wallet_id);
CREATE INDEX idx_payment_tx_status ON payment_transactions(status, created_at);
