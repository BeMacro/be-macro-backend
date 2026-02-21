-- Align work_item_source with BaseEntity: rename updated_at to last_modified_at, add version column

ALTER TABLE work_item_source RENAME COLUMN updated_at TO last_modified_at;
ALTER TABLE work_item_source ADD COLUMN IF NOT EXISTS version BIGINT DEFAULT 0;
