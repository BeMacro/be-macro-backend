-- CapabilityJpaEntity maps 'name' and 'status' columns that V38 never created.
ALTER TABLE capabilities ADD COLUMN IF NOT EXISTS name VARCHAR(255);
UPDATE capabilities SET name = key WHERE name IS NULL;
ALTER TABLE capabilities ALTER COLUMN name SET NOT NULL;

ALTER TABLE capabilities ADD COLUMN IF NOT EXISTS status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE';
