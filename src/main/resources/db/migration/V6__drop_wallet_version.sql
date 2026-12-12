-- Remove optimistic lock version column.
-- Transfer path uses pessimistic SELECT FOR UPDATE exclusively.
ALTER TABLE wallets DROP COLUMN IF EXISTS version;
