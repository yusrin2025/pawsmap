-- OPTIONAL: three clearly-labelled SAMPLE rows so you can test the app before real reports exist.
-- Coordinates are approximate (Arau, Perlis). Delete these rows before the demo:
--   DELETE FROM reports WHERE username = 'Sample';

INSERT INTO reports (username, category, description, latitude, longitude, location_name, device_info, user_agent, created_at) VALUES
('Sample', 'Needs Help',       '[SAMPLE] Injured orange kitten near the car park, limping.', 6.444000, 100.278000, 'Sample location', 'Sample device', 'sample-seed', NOW()),
('Sample', 'Feeding Spot',     '[SAMPLE] Colony of about 6 cats, fed every evening at 6 pm.', 6.445500, 100.279500, 'Sample location', 'Sample device', 'sample-seed', NOW()),
('Sample', 'Up for Adoption',  '[SAMPLE] Friendly white puppy, vaccinated. Contact 01X-XXXXXXX.', 6.443000, 100.276500, 'Sample location', 'Sample device', 'sample-seed', NOW());
