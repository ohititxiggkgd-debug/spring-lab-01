-- Task E: a NEW migration (V1-V3 are never edited after they have been applied)
CREATE INDEX idx_accounts_owner_name ON accounts (owner_name);
