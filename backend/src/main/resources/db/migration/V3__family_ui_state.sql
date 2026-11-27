-- Add per-member UI layout & state persistence column for Family Mode
ALTER TABLE family_members
    ADD COLUMN ui_preferences_json VARCHAR(2000) NOT NULL DEFAULT '{"seniorMode":false,"lang":"en","activeTab":"live","commuteKm":10,"compactMap":false}';

UPDATE family_members
SET ui_preferences_json = '{"seniorMode":true,"lang":"hi","activeTab":"live","commuteKm":2,"compactMap":false}'
WHERE persona_type = 'SENIOR';

UPDATE family_members
SET ui_preferences_json = '{"seniorMode":false,"lang":"en","activeTab":"live","commuteKm":14,"compactMap":false}'
WHERE persona_type = 'ADULT';

UPDATE family_members
SET ui_preferences_json = '{"seniorMode":false,"lang":"en","activeTab":"live","commuteKm":5,"compactMap":false}'
WHERE persona_type = 'KID';
