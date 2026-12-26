-- KRIKBUZZ LIVE - Initial Relational Schema

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'FAN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE teams (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(10) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    short_name VARCHAR(20) NOT NULL,
    primary_color VARCHAR(20) NOT NULL,
    secondary_color VARCHAR(20) NOT NULL,
    logo_url VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE players (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT NOT NULL REFERENCES teams(id),
    name VARCHAR(120) NOT NULL,
    role VARCHAR(40) NOT NULL,
    batting_style VARCHAR(50),
    bowling_style VARCHAR(50),
    jersey_number INTEGER,
    batting_order INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE matches (
    id VARCHAR(64) PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    series_name VARCHAR(150) NOT NULL,
    format VARCHAR(20) NOT NULL DEFAULT 'T20',
    venue VARCHAR(160) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'LIVE',
    is_demo BOOLEAN NOT NULL DEFAULT TRUE,
    overs_limit INTEGER NOT NULL DEFAULT 20,
    team1_id BIGINT NOT NULL REFERENCES teams(id),
    team2_id BIGINT NOT NULL REFERENCES teams(id),
    toss_winner_team_id BIGINT REFERENCES teams(id),
    toss_decision VARCHAR(20),
    current_innings INTEGER NOT NULL DEFAULT 1,
    target_runs INTEGER,
    winner_team_id BIGINT REFERENCES teams(id),
    result_summary VARCHAR(255),
    simulator_running BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE innings (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    innings_number INTEGER NOT NULL,
    batting_team_id BIGINT NOT NULL REFERENCES teams(id),
    bowling_team_id BIGINT NOT NULL REFERENCES teams(id),
    total_runs INTEGER NOT NULL DEFAULT 0,
    wickets INTEGER NOT NULL DEFAULT 0,
    legal_balls INTEGER NOT NULL DEFAULT 0,
    extras INTEGER NOT NULL DEFAULT 0,
    wides INTEGER NOT NULL DEFAULT 0,
    no_balls INTEGER NOT NULL DEFAULT 0,
    byes INTEGER NOT NULL DEFAULT 0,
    leg_byes INTEGER NOT NULL DEFAULT 0,
    striker_id BIGINT REFERENCES players(id),
    non_striker_id BIGINT REFERENCES players(id),
    current_bowler_id BIGINT REFERENCES players(id),
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_innings_match_num UNIQUE (match_id, innings_number)
);

CREATE TABLE deliveries (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    innings_id BIGINT NOT NULL REFERENCES innings(id) ON DELETE CASCADE,
    innings_number INTEGER NOT NULL,
    seq_no BIGINT NOT NULL,
    over_number INTEGER NOT NULL,
    ball_in_over INTEGER NOT NULL,
    legal_ball BOOLEAN NOT NULL DEFAULT TRUE,
    batsman_id BIGINT NOT NULL REFERENCES players(id),
    non_striker_id BIGINT NOT NULL REFERENCES players(id),
    bowler_id BIGINT NOT NULL REFERENCES players(id),
    runs_batter INTEGER NOT NULL DEFAULT 0,
    runs_extras INTEGER NOT NULL DEFAULT 0,
    total_runs INTEGER NOT NULL DEFAULT 0,
    extra_type VARCHAR(20),
    is_wicket BOOLEAN NOT NULL DEFAULT FALSE,
    wicket_type VARCHAR(40),
    dismissed_player_id BIGINT REFERENCES players(id),
    is_four BOOLEAN NOT NULL DEFAULT FALSE,
    is_six BOOLEAN NOT NULL DEFAULT FALSE,
    commentary_text TEXT NOT NULL,
    score_at_ball INTEGER NOT NULL DEFAULT 0,
    wickets_at_ball INTEGER NOT NULL DEFAULT 0,
    overs_at_ball VARCHAR(16) NOT NULL DEFAULT '0.0',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_deliveries_match_seq UNIQUE (match_id, seq_no)
);

CREATE TABLE predictions (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    innings_number INTEGER NOT NULL,
    over_number INTEGER NOT NULL,
    bucket VARCHAR(16) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_prediction_user_over UNIQUE (match_id, user_id, innings_number, over_number)
);

CREATE TABLE prediction_results (
    id BIGSERIAL PRIMARY KEY,
    prediction_id BIGINT NOT NULL UNIQUE REFERENCES predictions(id) ON DELETE CASCADE,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    innings_number INTEGER NOT NULL,
    over_number INTEGER NOT NULL,
    predicted_bucket VARCHAR(16) NOT NULL,
    actual_runs INTEGER NOT NULL,
    actual_bucket VARCHAR(16) NOT NULL,
    points_awarded INTEGER NOT NULL,
    outcome VARCHAR(20) NOT NULL,
    settled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE chat_messages (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    user_name VARCHAR(100) NOT NULL,
    user_role VARCHAR(20) NOT NULL,
    text VARCHAR(500) NOT NULL,
    moderated BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fan_reactions (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    delivery_seq_no BIGINT NOT NULL,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reaction_type VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_reaction_user_delivery UNIQUE (match_id, delivery_seq_no, user_id)
);

CREATE TABLE fan_commentaries (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    user_name VARCHAR(100) NOT NULL,
    over_number INTEGER NOT NULL,
    text VARCHAR(300) NOT NULL,
    votes_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE commentary_votes (
    id BIGSERIAL PRIMARY KEY,
    commentary_id BIGINT NOT NULL REFERENCES fan_commentaries(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_commentary_vote_user UNIQUE (commentary_id, user_id)
);

CREATE TABLE ai_commentaries (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    delivery_id BIGINT NOT NULL UNIQUE REFERENCES deliveries(id) ON DELETE CASCADE,
    seq_no BIGINT NOT NULL,
    text TEXT NOT NULL,
    provider VARCHAR(40) NOT NULL DEFAULT 'GEMINI',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE match_insights (
    id BIGSERIAL PRIMARY KEY,
    match_id VARCHAR(64) NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    insight_type VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    summary TEXT NOT NULL,
    verified_stats_json TEXT,
    ai_explanation TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indexes
CREATE INDEX idx_players_team ON players(team_id);
CREATE INDEX idx_deliveries_match_seq ON deliveries(match_id, seq_no);
CREATE INDEX idx_deliveries_match_innings_over ON deliveries(match_id, innings_number, over_number);
CREATE INDEX idx_predictions_match_innings_over ON predictions(match_id, innings_number, over_number);
CREATE INDEX idx_prediction_results_match_user ON prediction_results(match_id, user_id);
CREATE INDEX idx_chat_messages_match_created ON chat_messages(match_id, created_at DESC);
CREATE INDEX idx_fan_reactions_match_seq ON fan_reactions(match_id, delivery_seq_no);
CREATE INDEX idx_fan_commentaries_match_over ON fan_commentaries(match_id, over_number, votes_count DESC);
CREATE INDEX idx_ai_commentaries_match_seq ON ai_commentaries(match_id, seq_no);
CREATE INDEX idx_match_insights_match ON match_insights(match_id, insight_type);
