-- Pre-seeded Indian Multi-Generational Demo Dataset (Sharma Family) & 5 Indian Urban CPCB City Telemetry Stations

INSERT INTO households (household_code, family_name, city_key, home_grid_id, location_tracking_enabled, pm25_saved_total_ug, co2_saved_total_g)
VALUES ('SHARMA_DEMO', 'Sharma Family (Demo)', 'DELHI', 'DEL_2865_7731', TRUE, 142.5, 1850.0);

-- Demo login user (password: SharmaDemo@2026)
INSERT INTO user_accounts (email, password_hash, display_name, household_id, role)
SELECT 'sharma.demo@vayukavach.in', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Rajesh Sharma', id, 'USER'
FROM households WHERE household_code = 'SHARMA_DEMO';

-- Note: encrypted_health_conditions starts plain in seed and gets encrypted on write, or handled gracefully by AesGcmAttributeConverter
-- (AesGcmAttributeConverter checks for 'ENC:v1:' prefix; any seeded values without prefix are seamlessly readable & re-encrypted on update!)
INSERT INTO family_members (household_id, persona_type, anonymized_code, display_name, age, encrypted_health_conditions, sensitivity_multiplier)
SELECT id, 'SENIOR', 'Member_A: Senior_72_Asthma', 'Dada Ji (72)', 72, 'Mild Bronchial Asthma & Hypertension', 1.45
FROM households WHERE household_code = 'SHARMA_DEMO';

INSERT INTO family_members (household_id, persona_type, anonymized_code, display_name, age, encrypted_health_conditions, sensitivity_multiplier)
SELECT id, 'ADULT', 'Member_B: Adult_38_Commuter', 'Priya (38)', 38, 'Allergic Rhinitis during peak winter smog', 1.15
FROM households WHERE household_code = 'SHARMA_DEMO';

INSERT INTO family_members (household_id, persona_type, anonymized_code, display_name, age, encrypted_health_conditions, sensitivity_multiplier)
SELECT id, 'KID', 'Member_C: Kid_9_School', 'Aarav (9)', 9, 'Developing Lungs - Morning School Bus', 1.35
FROM households WHERE household_code = 'SHARMA_DEMO';

-- Delhi (Anand Vihar & surrounding stations)
INSERT INTO aqi_hotspots (city_key, station_name, grid_id, lat, lon, aqi, pm25, pm10, no2, so2, co, o3, dominant_trigger, is_hazard_pin)
VALUES
('DELHI', 'Anand Vihar ISBT (Primary)', 'DEL_2865_7731', 28.6469, 77.3164, 386, 224.0, 392.0, 74.0, 22.0, 2.4, 38.0, 'Traffic Bottleneck Idling & Thermal Inversion', FALSE),
('DELHI', 'Ghazipur Road Dust Corridor', 'DEL_2863_7733', 28.6315, 77.3282, 428, 268.0, 445.0, 88.0, 26.0, 3.1, 32.0, 'Construction Dust & Diesel Truck Idling', FALSE),
('DELHI', 'Patparganj Green Belt Corridor', 'DEL_2863_7729', 28.6348, 77.2945, 242, 108.0, 196.0, 42.0, 14.0, 1.3, 44.0, 'Buffered Green Zone (Lower Exposure)', FALSE),
('DELHI', 'Community Pin: Biomass Burning', 'DEL_2864_7732', 28.6410, 77.3210, 445, 285.0, 460.0, 79.0, 29.0, 3.6, 28.0, 'Open Garbage / Biomass Burning', TRUE);

-- Bengaluru (Silk Board / Kengeri)
INSERT INTO aqi_hotspots (city_key, station_name, grid_id, lat, lon, aqi, pm25, pm10, no2, so2, co, o3, dominant_trigger, is_hazard_pin)
VALUES
('BENGALURU', 'Central Silk Board Junction', 'BLR_1292_7762', 12.9177, 77.6238, 178, 82.0, 148.0, 68.0, 14.0, 1.9, 52.0, 'Traffic Bottleneck Idling & Metro Construction Dust', FALSE),
('BENGALURU', 'Kengeri Satellite Town', 'BLR_1291_7748', 12.9077, 77.4820, 92, 41.0, 86.0, 32.0, 9.0, 0.9, 41.0, 'Light Morning Mist', FALSE),
('BENGALURU', 'HSR Sector 2 Construction Hotspot', 'BLR_1291_7764', 12.9121, 77.6446, 268, 118.0, 228.0, 62.0, 16.0, 2.0, 49.0, 'Construction/Road Dust & DG Sets', FALSE),
('BENGALURU', 'Agara Lake Breeze Path', 'BLR_1292_7763', 12.9225, 77.6380, 88, 38.0, 76.0, 29.0, 8.0, 0.8, 39.0, 'Lakeside Tree Canopy Corridor', FALSE);

-- Mumbai (BKC)
INSERT INTO aqi_hotspots (city_key, station_name, grid_id, lat, lon, aqi, pm25, pm10, no2, so2, co, o3, dominant_trigger, is_hazard_pin)
VALUES
('MUMBAI', 'Bandra Kurla Complex (BKC)', 'MUM_1906_7287', 19.0653, 72.8681, 214, 96.0, 184.0, 64.0, 18.0, 1.7, 46.0, 'Coastal Inversion & Metro Construction Dust', FALSE),
('MUMBAI', 'Kurla LBS Marg Bottleneck', 'MUM_1907_7288', 19.0726, 72.8794, 286, 132.0, 248.0, 78.0, 22.0, 2.5, 41.0, 'Traffic Bottleneck Idling & Road Dust', FALSE),
('MUMBAI', 'BKC Mithi Promenade Walk', 'MUM_1906_7286', 19.0612, 72.8595, 136, 61.0, 114.0, 41.0, 12.0, 1.1, 44.0, 'Sea Breeze Dispersion Zone', FALSE);

-- Kolkata (Ballygunge)
INSERT INTO aqi_hotspots (city_key, station_name, grid_id, lat, lon, aqi, pm25, pm10, no2, so2, co, o3, dominant_trigger, is_hazard_pin)
VALUES
('KOLKATA', 'Ballygunge Circular Road', 'CCU_2253_8836', 22.5305, 88.3639, 276, 121.0, 218.0, 58.0, 19.0, 2.2, 39.0, 'Evening Thermal Inversion & Coal/Biomass Smoke', FALSE),
('KOLKATA', 'Gariahat Crossing Hotspot', 'CCU_2252_8837', 22.5194, 88.3665, 318, 152.0, 268.0, 72.0, 24.0, 2.7, 36.0, 'Traffic Idling & Roadside Biomass Stoves', FALSE),
('KOLKATA', 'Rabindra Sarobar Lake Path', 'CCU_2251_8835', 22.5121, 88.3532, 148, 66.0, 118.0, 34.0, 11.0, 1.0, 42.0, 'Urban Park Canopy', FALSE);

-- Pune (Shivajinagar)
INSERT INTO aqi_hotspots (city_key, station_name, grid_id, lat, lon, aqi, pm25, pm10, no2, so2, co, o3, dominant_trigger, is_hazard_pin)
VALUES
('PUNE', 'Shivajinagar / JM Road', 'PNQ_1853_7385', 18.5308, 73.8475, 162, 74.0, 142.0, 54.0, 13.0, 1.4, 48.0, 'Two-Wheeler Exhaust & Road Dust', FALSE),
('PUNE', 'Hinjewadi Phase 2 Construction', 'PNQ_1859_7372', 18.5913, 73.7185, 258, 112.0, 224.0, 59.0, 17.0, 1.9, 44.0, 'Construction Dust & DG Sets', FALSE),
('PUNE', 'Vetal Tekdi Green Ridge', 'PNQ_1852_7381', 18.5245, 73.8165, 84, 36.0, 74.0, 26.0, 8.0, 0.7, 39.0, 'Hilltop Clean Air Zone', FALSE);

-- Initial Prioritized Remedies (Max 3 active shown per view)
INSERT INTO action_recommendations (household_id, member_id, persona_type, title_en, title_hi, description_en, description_hi, category, priority, status, estimated_pm25_saved_ug, estimated_co2_saved_g, grap_stage, trigger_reason)
SELECT h.id, m.id, 'SENIOR',
       'Damp Cloth Draft-Stopper + Indoor Rest',
       'दरवाज़ों के नीचे गीला कपड़ा लगाएं और अंदर रहें',
       'Place damp folded cloth along main door gaps and keep Dada Ji indoors; avoid morning walk before 11:30 AM.',
       'मुख्य दरवाज़े के नीचे गीला कपड़ा रखें और दादा जी को सुबह 11:30 बजे से पहले बाहर न टहलने दें।',
       'INDOOR_SHIELD', 1, 'PENDING', 42.0, 0.0, 'STAGE_III', 'Morning Thermal Inversion (AQI 386)'
FROM households h JOIN family_members m ON m.household_id = h.id AND m.persona_type = 'SENIOR'
WHERE h.household_code = 'SHARMA_DEMO';

INSERT INTO action_recommendations (household_id, member_id, persona_type, title_en, title_hi, description_en, description_hi, category, priority, status, estimated_pm25_saved_ug, estimated_co2_saved_g, grap_stage, trigger_reason)
SELECT h.id, m.id, 'ADULT',
       'Switch Scooter Commute to AC Metro + N95 Fit',
       'दोपहिया की जगह एसी मेट्रो और एन95 मास्क चुनें',
       'Swap two-wheeler trip near Anand Vihar bottleneck for AC Metro; perform 2-finger nose-bridge seal check on N95.',
       'आनंद विहार जाम से बचने के लिए एसी मेट्रो लें और एन95 मास्क की नोज़-क्लिप ठीक से दबाकर जांचें।',
       'COMMUTE_SWITCH', 2, 'PENDING', 68.5, 1420.0, 'STAGE_III', 'Traffic Bottleneck NO2 + PM2.5 Spike'
FROM households h JOIN family_members m ON m.household_id = h.id AND m.persona_type = 'ADULT'
WHERE h.household_code = 'SHARMA_DEMO';

INSERT INTO action_recommendations (household_id, member_id, persona_type, title_en, title_hi, description_en, description_hi, category, priority, status, estimated_pm25_saved_ug, estimated_co2_saved_g, grap_stage, trigger_reason)
SELECT h.id, m.id, 'KID',
       'Wet-Mop Floors & Run Exhaust During Tadka',
       'झाड़ू के बजाय गीला पोंछा और तड़के के समय एग्जॉस्ट चलाएं',
       'Use wet mopping instead of dry broom sweeping to prevent dust resuspension; keep kitchen exhaust ON during tadka.',
       'सूखी झाड़ू से धूल उड़ती है—गीला पोंछा लगाएं और तड़का लगाते समय किचन एग्जॉस्ट ज़रूर चलाएं।',
       'HOUSEHOLD_HYGIENE', 3, 'PENDING', 31.0, 0.0, 'STAGE_III', 'Indoor PM2.5 Resuspension Control'
FROM households h JOIN family_members m ON m.household_id = h.id AND m.persona_type = 'KID'
WHERE h.household_code = 'SHARMA_DEMO';

-- Filter Lifespan Tracking
INSERT INTO filter_equipment (household_id, equipment_type, label, total_capacity_hours, used_hours)
SELECT id, 'N95_MASK', 'Priya & Aarav N95/N99 Masks', 40, 26.5 FROM households WHERE household_code = 'SHARMA_DEMO';

INSERT INTO filter_equipment (household_id, equipment_type, label, total_capacity_hours, used_hours)
SELECT id, 'HEPA_PURIFIER', 'Living Room HEPA-13 Filter', 1800, 1140.0 FROM households WHERE household_code = 'SHARMA_DEMO';

-- Initial fuzzed telemetry log (300m snapped grid, no raw GPS)
INSERT INTO telemetry_logs (household_id, grid_id, fuzzed_lat, fuzzed_lon, city_key, aqi, pm25, grap_stage)
SELECT id, 'DEL_2865_7731', 28.647, 77.316, 'DELHI', 386, 224.0, 'STAGE_III'
FROM households WHERE household_code = 'SHARMA_DEMO';

-- Initial Wellness Check-in
INSERT INTO wellness_checkins (household_id, member_id, mood, notes, aqi_at_checkin)
SELECT h.id, m.id, 'MILD_IRRITATION', 'Slight throat scratchiness around 7:30 AM', 386
FROM households h JOIN family_members m ON m.household_id = h.id AND m.persona_type = 'SENIOR'
WHERE h.household_code = 'SHARMA_DEMO';
