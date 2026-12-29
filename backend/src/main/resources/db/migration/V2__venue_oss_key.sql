-- Apply once after V1. Keep legacy cover_url for manual reconciliation.
ALTER TABLE venue
  ADD COLUMN cover_key VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NULL
  COMMENT 'OSS object key only, no bucket, endpoint or signature' AFTER cover_url;
