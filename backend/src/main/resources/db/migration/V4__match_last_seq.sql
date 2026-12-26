ALTER TABLE matches ADD COLUMN last_seq_no BIGINT NOT NULL DEFAULT 0;

UPDATE matches m
SET last_seq_no = COALESCE((SELECT MAX(d.seq_no) FROM deliveries d WHERE d.match_id = m.id), 0);
