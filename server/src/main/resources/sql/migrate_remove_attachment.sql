BEGIN;
SET search_path TO portal;

ALTER TABLE portal.competition DROP COLUMN IF EXISTS attachment_url;
ALTER TABLE portal.competition DROP COLUMN IF EXISTS attachment_name;

COMMIT;
