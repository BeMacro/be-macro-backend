-- V22: Add source_displays to development_analyses for card avatars
-- JSON array of { "name": string, "avatarUrl": string|null, "personal": boolean }
-- Used to show org/repo avatars on analysis cards; personal = do not show user avatar

ALTER TABLE development_analyses
ADD COLUMN IF NOT EXISTS source_displays TEXT;

COMMENT ON COLUMN development_analyses.source_displays IS 'JSON array of source display info: name, avatarUrl (null for personal), personal (true = user repo, do not show avatar)';
