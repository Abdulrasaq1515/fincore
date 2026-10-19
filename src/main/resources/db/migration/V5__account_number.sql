-- Add 10-digit account number to wallets
CREATE SEQUENCE wallet_account_seq START 1000000000 INCREMENT 1 MAXVALUE 9999999999;

ALTER TABLE wallets ADD COLUMN account_number VARCHAR(10) UNIQUE;

-- Backfill existing wallets (none in fresh DB, but safe to have)
UPDATE wallets SET account_number = LPAD(nextval('wallet_account_seq')::TEXT, 10, '0') WHERE account_number IS NULL;

ALTER TABLE wallets ALTER COLUMN account_number SET NOT NULL;

CREATE INDEX idx_wallets_account_number ON wallets(account_number);
