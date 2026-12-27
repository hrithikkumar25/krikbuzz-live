# KRIKBUZZ LIVE — Architecture Overview

## 1. High-Level System Architecture

```
[React + Vite + Three.js SPA] <--REST (JWT Bearer)--> [Spring Boot 3 API] <---> [PostgreSQL 18 + Flyway]
        ^                                                     |
        |                                                     +--> [Async AI Executor] --> [Gemini API]
        +------- WebSocket (/ws?matchId&since) ---------------+
```

## 2. Backend Module Structure (`live.krikbuzz`)

- `auth` (layered across `controller`, `service`, `repository`, `entity`, `security`, `integration`): `AuthController`, `AuthService`, `JwtService`, `JwtAuthFilter`, `EmailService`, `OtpToken`, `OtpTokenRepository` (JWT + passwordless Email OTP with 5-min expiry, 30s cooldown, and 5-attempt lockout)
- `user`: `User`, `Role` (`FAN`, `ADMIN`), `UserRepository`, `UserDto`, `UserController`
- `team` & `player`: `Team`, `Player`, `PlayerService`, `PlayerController`, repositories seeded via Flyway `V2__seed_demo_match.sql`
- `match` & `innings`: `Match`, `Innings`, `MatchService`, `MatchController`, `MatchDtos`
- `delivery`: `Delivery`, `AiCommentary`, `CricketScoreCalculator` (overs, RR, RRR, partnership, batting/bowling cards, Fall of Wickets, win probability), `DeliveryDto`
- `simulator`: `CricketSimulatorService`, `CricketOutcome`, `DeliveryRecordedEvent`, `SimulatorController`
- `websocket`: `WebSocketConfig`, `MatchWebSocketHandler`, `MatchEventBroadcaster`
- `prediction` & `leaderboard`: `Prediction`, `PredictionResult`, `PredictionService`, `PredictionController`, `LeaderboardService`, `LeaderboardController`
- `chat`, `reaction`, `commentary`: `ChatService` + `ChatRateLimiter`, `ReactionService`, `FanCommentaryService`
- `ai`: `GeminiClient`, `AiService`, `AiController`, `MatchInsight`
- `admin`: `AdminController` (`/api/admin/overview`)
- `config` & `common`: `SecurityConfig`, `CorsConfig`, `AsyncConfig`, `AdminBootstrapRunner`, `GlobalExceptionHandler`

## 3. Frontend Architecture (`frontend/src`)

- **Routing (`App.jsx`):** 17 routes covering Home (`/`), Auth (`/login`, `/signup`), Match Centre (`/matches/:id`), Commentary, Scorecard, Stats, Predictions, Leaderboard, Fan Zone, Roar Meter, Commentary Battle, Time Machine, AI Insights, Ask Match, User Profile (`/profile`), and Admin Dashboard (`/admin`).
- **API & Auth State:**
  - `api/client.js`: Axios instance with Bearer token interceptor and `getWsUrl(matchId, since)` helper.
  - `context/AuthContext.jsx`: Manages JWT session, login, signup, Email OTP, Google Sign-In, and role checks (`isAdmin`).
  - `context/ToastContext.jsx`: Animated toast notification provider.
- **Real-Time Hooks:**
  - `hooks/useMatchWebSocket.js`: Connects to `/ws?matchId=<id>&since=<seq>`, deduplicates deliveries by `seqNo`, handles `BALL`, `AI_COMMENTARY`, `CHAT`, `REACTION`, `PREDICTION_SETTLED`, `FAN_COMMENTARY`, `COMMENTARY_VOTE`, and `MATCH_RESET` events, and reconnects with exponential backoff.
  - `hooks/useMatchData.js`: Combines initial REST hydration (`/scoreboard`, `/balls?since=0`) with live WebSocket updates.
- **3D Broadcast & UI Components:**
  - `components/Cricket3DArena.jsx` & `components/RiggedAthleteSlot.jsx`: Three.js / React Three Fiber PBR stadium, 6 camera presets, CV trajectory/heatmap overlays, and `GLTFLoader` hookup for optional rigged `.glb` athlete models in `frontend/public/models/`.
  - `components/ScoreboardBanner.jsx`, `components/TeamBadge.jsx`, `components/PlayerAvatar.jsx`, `components/PlayerProfileModal.jsx`, `components/Layout.jsx`, `components/UiStates.jsx`.

## 4. Simulator, Sequence Numbers & WebSocket Replay

1. **Monotonic Sequence Numbers (`matches.last_seq_no`):** Every persisted delivery increments `matches.last_seq_no` (`Math.max(match.getLastSeqNo(), maxDeliverySeq) + 1`) and enforces `UNIQUE (match_id, seq_no)`.
2. **Automatic Demo Restart:** `CricketSimulatorService.scheduledTick()` runs every 3 seconds (guarded by an `AtomicBoolean` `tickRunning` lock). When `krikbuzz.simulator.auto-restart-demo=true` and match `"demo"` reaches `COMPLETED`, `ensureDemoLiveIfCompleted()` acquires `resetLock`, clears `"demo"` `prediction_results`, `predictions`, `deliveries`, and `innings` (preserving `users`, `chat_messages`, other matches, and `matches.last_seq_no`), recreates Innings 1 as `LIVE`, and broadcasts a `MATCH_RESET` WebSocket event.
3. **Reconnect & Replay:** When a client connects to `/ws?matchId=demo&since=N`, `MatchWebSocketHandler` acquires the session lock, queries `deliveries` with `seq_no > N` ordered ascending, and streams them as `BALL` events before adding the session to the live broadcast set. Both server (`sessionLastSeq`) and client (`seenSeqsRef`) deduplicate by `seqNo`.

## 5. Database Schema (Flyway `V1`–`V4`)

15 relational tables managed via Flyway:
- `V1__init_schema.sql`: `users`, `teams`, `players`, `matches`, `innings`, `deliveries`, `predictions`, `prediction_results`, `chat_messages`, `fan_reactions`, `fan_commentaries`, `commentary_votes`, `ai_commentaries`, `match_insights`.
- `V2__seed_demo_match.sql`: Initial teams, squads, `"demo"` live match, and demo schedule/result fixtures.
- `V3__otp_and_oauth.sql`: `otp_tokens` (hashed 6-digit OTPs with expiration and `used` flag).
- `V4__match_last_seq.sql`: Adds `matches.last_seq_no` for strictly increasing sequence numbers across demo restarts.

## 6. API Endpoint Contract

- **Health:** `GET /api/health` -> `{"status":"ok"}`
- **Auth:** `POST /api/auth/signup`, `POST /api/auth/login`, `POST /api/auth/logout`, `POST /api/auth/otp/request`, `POST /api/auth/otp/verify`
- **Users:** `GET /api/users/me`, `GET /api/users/me/stats`
- **Matches & Stats:** `GET /api/matches`, `GET /api/matches/{id}`, `GET /api/matches/{id}/scoreboard`, `GET /api/matches/{id}/balls?since={seq}`, `GET /api/matches/{id}/scorecard`, `GET /api/matches/{id}/stats`, `GET /api/matches/{id}/timeline`, `GET /api/matches/{id}/moments`
- **Players:** `GET /api/players`, `GET /api/players/{id}`
- **Predictions & Leaderboard:** `POST /api/matches/{id}/predictions`, `GET /api/matches/{id}/predictions/me`, `GET /api/matches/{id}/leaderboard`, `GET /api/leaderboard`
- **Fan Zone:** `GET /api/matches/{id}/chat`, `POST /api/matches/{id}/chat`, `GET /api/matches/{id}/reactions`, `POST /api/matches/{id}/reactions`, `GET /api/matches/{id}/commentary`, `POST /api/matches/{id}/commentary`, `POST /api/matches/{id}/commentary/{cid}/vote`
- **AI Intelligence:** `POST /api/matches/{id}/ask`, `GET /api/matches/{id}/insights`
- **Admin (`ADMIN` role required):** `POST /api/matches/{id}/simulate`, `GET /api/admin/overview`
- **WebSocket:** `WS /ws?matchId=demo&since=0`
