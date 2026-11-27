-- Align seeded AQI 386 (Very Poor: 301-400) records with official CAQM GRAP Stage II
UPDATE action_recommendations
SET grap_stage = 'STAGE_II'
WHERE grap_stage = 'STAGE_III' AND trigger_reason LIKE '%386%';

UPDATE telemetry_logs
SET grap_stage = 'STAGE_II'
WHERE aqi BETWEEN 301 AND 400 AND grap_stage = 'STAGE_III';
