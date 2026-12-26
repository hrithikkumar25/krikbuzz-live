-- Seed Teams (IDs 1..4)
INSERT INTO teams (code, name, short_name, primary_color, secondary_color, logo_url) VALUES
('IND', 'India', 'IND', '#1E88E5', '#FF9933', '/teams/ind.svg'),
('AUS', 'Australia', 'AUS', '#FFB300', '#00695C', '/teams/aus.svg'),
('ENG', 'England', 'ENG', '#C62828', '#1565C0', '/teams/eng.svg'),
('RSA', 'South Africa', 'RSA', '#2E7D32', '#FBC02D', '/teams/rsa.svg');

-- Seed India Squad (Team 1, IDs 1..11)
INSERT INTO players (team_id, name, role, batting_style, bowling_style, jersey_number, batting_order) VALUES
(1, 'Rohit Sharma', 'BATTER', 'Right-hand bat', 'Right-arm offbreak', 45, 1),
(1, 'Yashasvi Jaiswal', 'BATTER', 'Left-hand bat', 'Legbreak', 64, 2),
(1, 'Virat Kohli', 'BATTER', 'Right-hand bat', 'Right-arm medium', 18, 3),
(1, 'Suryakumar Yadav', 'BATTER', 'Right-hand bat', 'Right-arm offbreak', 63, 4),
(1, 'Rishabh Pant', 'WICKETKEEPER', 'Left-hand bat', NULL, 17, 5),
(1, 'Hardik Pandya', 'ALL_ROUNDER', 'Right-hand bat', 'Right-arm fast-medium', 33, 6),
(1, 'Ravindra Jadeja', 'ALL_ROUNDER', 'Left-hand bat', 'Slow left-arm orthodox', 8, 7),
(1, 'Axar Patel', 'ALL_ROUNDER', 'Left-hand bat', 'Slow left-arm orthodox', 20, 8),
(1, 'Kuldeep Yadav', 'BOWLER', 'Left-hand bat', 'Left-arm wrist-spin', 23, 9),
(1, 'Arshdeep Singh', 'BOWLER', 'Left-hand bat', 'Left-arm fast-medium', 2, 10),
(1, 'Jasprit Bumrah', 'BOWLER', 'Right-hand bat', 'Right-arm fast', 93, 11);

-- Seed Australia Squad (Team 2, IDs 12..22)
INSERT INTO players (team_id, name, role, batting_style, bowling_style, jersey_number, batting_order) VALUES
(2, 'Travis Head', 'BATTER', 'Left-hand bat', 'Right-arm offbreak', 62, 1),
(2, 'Mitchell Marsh', 'ALL_ROUNDER', 'Right-hand bat', 'Right-arm medium', 8, 2),
(2, 'Glenn Maxwell', 'ALL_ROUNDER', 'Right-hand bat', 'Right-arm offbreak', 32, 3),
(2, 'Marcus Stoinis', 'ALL_ROUNDER', 'Right-hand bat', 'Right-arm medium', 17, 4),
(2, 'Tim David', 'BATTER', 'Right-hand bat', 'Right-arm offbreak', 85, 5),
(2, 'Josh Inglis', 'WICKETKEEPER', 'Right-hand bat', NULL, 48, 6),
(2, 'Matthew Wade', 'WICKETKEEPER', 'Left-hand bat', NULL, 13, 7),
(2, 'Pat Cummins', 'BOWLER', 'Right-hand bat', 'Right-arm fast', 30, 8),
(2, 'Mitchell Starc', 'BOWLER', 'Left-hand bat', 'Left-arm fast', 56, 9),
(2, 'Adam Zampa', 'BOWLER', 'Right-hand bat', 'Legbreak googly', 88, 10),
(2, 'Josh Hazlewood', 'BOWLER', 'Left-hand bat', 'Right-arm fast-medium', 38, 11);

-- Seed England & South Africa key players (IDs 23..28)
INSERT INTO players (team_id, name, role, batting_style, bowling_style, jersey_number, batting_order) VALUES
(3, 'Jos Buttler', 'WICKETKEEPER', 'Right-hand bat', NULL, 63, 1),
(3, 'Phil Salt', 'BATTER', 'Right-hand bat', NULL, 61, 2),
(3, 'Jofra Archer', 'BOWLER', 'Right-hand bat', 'Right-arm fast', 22, 9),
(4, 'Aiden Markram', 'BATTER', 'Right-hand bat', 'Right-arm offbreak', 4, 1),
(4, 'Heinrich Klaasen', 'WICKETKEEPER', 'Right-hand bat', NULL, 45, 4),
(4, 'Kagiso Rabada', 'BOWLER', 'Left-hand bat', 'Right-arm fast', 25, 9);

-- Seed Demo Live Match (id = 'demo')
INSERT INTO matches (id, title, series_name, format, venue, status, is_demo, overs_limit, team1_id, team2_id, toss_winner_team_id, toss_decision, current_innings, simulator_running)
VALUES ('demo', 'India vs Australia — 1st T20I (DEMO)', 'Krikbuzz Champions T20 Series', 'T20', 'Melbourne Cricket Ground, Melbourne', 'LIVE', TRUE, 20, 1, 2, 1, 'BAT', 1, TRUE);

-- Seed Initial Innings 1 for 'demo' match
INSERT INTO innings (match_id, innings_number, batting_team_id, bowling_team_id, total_runs, wickets, legal_balls, extras, wides, no_balls, byes, leg_byes, striker_id, non_striker_id, current_bowler_id, completed)
VALUES ('demo', 1, 1, 2, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 20, FALSE);

-- Seed Upcoming & Completed Demo Matches for Dashboard variety (clearly labeled DEMO)
INSERT INTO matches (id, title, series_name, format, venue, status, is_demo, overs_limit, team1_id, team2_id, current_innings, result_summary, simulator_running)
VALUES
('demo-upcoming-1', 'England vs South Africa — 2nd T20I (DEMO)', 'Krikbuzz International Series', 'T20', 'Lord''s Cricket Ground, London', 'UPCOMING', TRUE, 20, 3, 4, 1, 'Starts in 2 hours (Demo Schedule)', FALSE),
('demo-result-1', 'India vs England — Warm-up T20 (DEMO)', 'Krikbuzz Warm-up Cup', 'T20', 'Wankhede Stadium, Mumbai', 'COMPLETED', TRUE, 20, 1, 3, 2, 'India won by 18 runs (Demo Result)', FALSE);
