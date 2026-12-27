# KRIKBUZZ LIVE — The Pulse of Cricket

**Core positioning:** Live Cricket + AI Intelligence + Fan-Powered Experience.

Krikbuzz Live is a full-stack real-time cricket match centre built with **Java 21 + Spring Boot 3**, **PostgreSQL + Flyway**, **Native WebSockets** (with sequence-based event replay), **Google Gemini AI**, and **React + Vite + Tailwind CSS + Three.js**.

---

## Features Implemented

- **Authentication & RBAC:** JWT Bearer authentication, BCrypt password hashing, `FAN` and `ADMIN` roles enforced by Spring Security (`SecurityConfig` + `@PreAuthorize`), environment-driven initial admin provisioning, and **passwordless Email OTP** login (`POST /api/auth/otp/request`, `POST /api/auth/otp/verify`) with 5-minute expiry, 30-second resend cooldown, and 5-attempt lockout.
- **Live Cricket Match Centre:** Real-time scoreboard, current striker/non-striker, bowler figures, partnership, last 6 deliveries, run rate, required run rate, win probability estimate, full batting/bowling scorecard with Fall of Wickets, and Recharts over-by-over statistics—all calculated from persisted deliveries.
- **3D Stadium & CV Analytics Arena (`3D ARENA` tab):** Three.js / React Three Fiber PBR cricket stadium with 6 broadcast camera angles and glowing ball-tracking trajectory & landing-zone overlays (clearly labeled as simulated visual estimates derived from persisted deliveries), plus a `GLTFLoader` skeletal rig slot for optional `.glb` athlete models.
- **Player Profiles:** Live player batting, bowling, and impact telemetry (`GET /api/players`, `GET /api/players/{id}`) accessible from Trending Players, Match Centre, and Scorecard.
- **Ball-by-Ball Match Simulator (`demo`):** Runs every 3 seconds (`@Scheduled`), persists every delivery to PostgreSQL with strictly increasing `seq_no`, handles legal balls, wides, no-balls, byes/leg-byes, wickets, strike rotation, over completion, innings transitions, and automatic demo loop restart after completion via `MatchResetService`.
- **Real-Time WebSocket Engine (`/ws?matchId=demo&since=0`):** Broadcasts `{"type":"ball","seq":...}`, `AI_COMMENTARY`, `CHAT`, `REACTION`, `PREDICTION_SETTLED`, `FAN_COMMENTARY`, `COMMENTARY_VOTE`, and `MATCH_RESET` events; replays missed deliveries in ascending `seq` order on reconnect.
- **Prediction Arena & Leaderboard:** Over-by-over run bucket predictions (`0-5`, `6-10`, `11+`), automatic lock when an over starts, exact (10 pts) / adjacent (3 pts) scoring, and global/match leaderboards.
- **Fan Zone:** Live AI-moderated chat (max 5 msgs / 10s, HTTP 422 on abuse), Stadium Roar Meter (`FIRE`, `SHOCK`, `HEART`, `LAUGH`, `SLEEPY` + Crowd Pulse %), and Fan Commentary Battle with single-vote enforcement.
- **Match Time Machine:** Scrub through any persisted delivery sequence number (including deep-linking from Most Exciting Moments) to inspect exact historical score, commentary, and match situation.
- **AI Match Intelligence Centre:** Asynchronous Gemini ball commentary (`@Async`), Ask the Match grounded in PostgreSQL context, deterministic Hidden Hero Detector, and AI Match Summary with graceful fallback when `GEMINI_API_KEY` is unset or unavailable.

---

## Tech Stack

- **Frontend:** React 18, Vite, Tailwind CSS, React Router, Axios, Framer Motion, Recharts, Lucide React, Three.js (`@react-three/fiber`, `@react-three/drei`)
- **Backend:** Java 21, Spring Boot 3.3.5, Spring Security, Spring Data JPA, Hibernate, Flyway, JJWT, Spring WebSocket
- **Database:** PostgreSQL 16 / 18 (H2 in PostgreSQL mode for automated tests)
- **AI:** Google Gemini API (`gemini-2.0-flash`)
- **Infrastructure:** Docker, Docker Compose, Nginx

---

## Prerequisites

For **Docker Compose**:
- Docker Desktop (includes Docker Engine + Docker Compose)

For **Manual Local Run**:
- Java 21 (JDK 21)
- Apache Maven 3.9+
- Node.js 18+ / 20+ and npm
- PostgreSQL 16 or 18

---

## Environment Variables

Copy `.env.example` to `.env` (and `frontend/.env.example` to `frontend/.env` for local Vite development):

| Variable | Description | Default / Placeholder |
|---|---|---|
| `DATABASE_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:5432/krikbuzz` |
| `DATABASE_USERNAME` | PostgreSQL username | `krikbuzz` |
| `DATABASE_PASSWORD` | PostgreSQL password | `krikbuzz_dev_password` |
| `JWT_SECRET` | HMAC-SHA256 signing secret (64+ chars recommended) | Dev fallback in `application.yml` |
| `JWT_EXPIRATION_MS` | JWT lifetime in milliseconds | `86400000` |
| `ADMIN_BOOTSTRAP_EMAIL` | Initial admin email | `admin@krikbuzz.live` |
| `ADMIN_BOOTSTRAP_PASSWORD` | Initial admin password (set to provision admin) | Empty (skipped if unset) |
| `ADMIN_BOOTSTRAP_NAME` | Initial admin display name | `Krikbuzz Admin` |
| `GEMINI_API_KEY` | Google Gemini API key (optional; deterministic fallback if unset) | `your-gemini-api-key-here` |
| `GEMINI_MODEL` | Gemini model name | `gemini-2.0-flash` |
| `SMTP_HOST` | SMTP server host (e.g., `smtp.gmail.com`) | Empty (required for Email OTP) |
| `SMTP_PORT` | SMTP server port | `587` |
| `SMTP_USERNAME` | SMTP username / Gmail address | Empty (required for Email OTP) |
| `SMTP_PASSWORD` | Gmail App Password (16 chars, never commit real secrets) | Empty (required for Email OTP) |
| `SMTP_AUTH` | Enable SMTP authentication | `true` |
| `SMTP_STARTTLS_ENABLE` | Enable STARTTLS encryption | `true` |
| `MAIL_FROM` | Sender email address for OTPs (falls back to `SMTP_USERNAME`) | `noreply@krikbuzz.live` |
| `OTP_EXPIRY_SECONDS` | OTP validity window in seconds | `300` |
| `OTP_COOLDOWN_SECONDS` | Minimum seconds between OTP resend requests | `30` |
| `OTP_MAX_ATTEMPTS` | Max wrong OTP attempts before lockout | `5` |
| `REDIS_ENABLED` | Enable Redis config | `false` |
| `REDIS_URL` | Redis connection URL | `redis://localhost:6379` |
| `FRONTEND_URL` | Allowed CORS origin(s) | `http://localhost:5173` |
| `SIMULATOR_AUTO_START` | Auto-run `demo` simulator every 3s | `true` |
| `SIMULATOR_AUTO_RESTART_DEMO` | Auto-restart `demo` match after completion | `true` |
| `SIMULATOR_INTERVAL_MS` | Simulator tick interval in ms | `3000` |
| `VITE_API_BASE_URL` | Frontend API base URL (leave empty in dev to use Vite proxy) | `http://localhost:8080` (Docker) / empty (dev) |
| `VITE_WS_BASE_URL` | Frontend WebSocket base URL (leave empty in dev to use Vite proxy) | `ws://localhost:8080` (Docker) / empty (dev) |

---

## Database Setup & Flyway Migrations

1. Create the PostgreSQL user and database (for manual local runs):
   ```sql
   CREATE USER krikbuzz WITH PASSWORD 'krikbuzz_dev_password';
   CREATE DATABASE krikbuzz OWNER krikbuzz;
   ```
2. Flyway runs all migrations automatically on Spring Boot startup (`classpath:db/migration`):
   - `V1__init_schema.sql`: Creates 14 core relational tables, foreign keys, unique constraints, and indexes.
   - `V2__seed_demo_match.sql`: Seeds 4 teams (`IND`, `AUS`, `ENG`, `RSA`), 28 players, the `demo` live match + Innings 1, and 2 upcoming/completed demo fixtures.
   - `V3__otp_and_oauth.sql`: Creates `otp_tokens` table for Email OTP authentication.
   - `V4__match_last_seq.sql`: Adds `last_seq_no` column to `matches` so WebSocket delivery sequence numbers remain strictly increasing across demo restarts.
   - `V5__otp_attempts.sql`: Adds `attempts` column to `otp_tokens` to enforce OTP verification attempt limits.

---

## Running Locally (Windows PowerShell)

### Option 1: Docker Compose (Recommended)
```powershell
Copy-Item .env.example .env
docker compose up --build
```
- Frontend: `http://localhost:5173`
- Backend API: `http://localhost:8080/api/health`

### Option 2: Manual Local Run
1. Start PostgreSQL and ensure the `krikbuzz` database exists.
2. Start the Spring Boot backend:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
   $env:DATABASE_USERNAME = "krikbuzz"
   $env:DATABASE_PASSWORD = "krikbuzz_dev_password"
   cd backend
   mvn spring-boot:run
   ```
3. Start the React + Vite frontend:
   ```powershell
   cd frontend
   Copy-Item .env.example .env
   npm install
   npm run dev -- --port 5173
   ```
4. Open `http://localhost:5173/`.

---

## API & WebSocket Contract

- **Health:** `GET /api/health` → `{"status":"ok"}`
- **Auth:** `POST /api/auth/signup`, `POST /api/auth/login`, `POST /api/auth/logout`, `POST /api/auth/otp/request`, `POST /api/auth/otp/verify`
- **Matches & Replay:** `GET /api/matches`, `GET /api/matches/{id}/scoreboard`, `GET /api/matches/{id}/balls?since={seq}`, `GET /api/matches/{id}/scorecard`, `GET /api/matches/{id}/stats`, `GET /api/matches/{id}/timeline`, `GET /api/matches/{id}/moments`
- **Predictions & Leaderboard:** `POST /api/matches/{id}/predictions`, `GET /api/matches/{id}/leaderboard`, `GET /api/leaderboard`
- **Fan Zone & AI:** `POST /api/matches/{id}/chat`, `POST /api/matches/{id}/reactions`, `POST /api/matches/{id}/commentary`, `POST /api/matches/{id}/ask` → `{"answer":"..."}`, `GET /api/matches/{id}/insights`
- **Admin (`ADMIN` role required):** `POST /api/matches/{id}/simulate`, `GET /api/admin/overview`
- **WebSocket:** `WS /ws?matchId=demo&since=0`
  - Ball events: `{"type":"ball","seq":123,"matchId":"demo","replay":false,"delivery":{...},"scoreboard":{...}}`
  - Also broadcasts `AI_COMMENTARY`, `CHAT`, `REACTION`, `PREDICTION_SETTLED`, `FAN_COMMENTARY`, `COMMENTARY_VOTE`, and `MATCH_RESET`.
  - **Simulator Behaviour:** Generates one delivery every 3 seconds (`SIMULATOR_INTERVAL_MS=3000`). When `"demo"` completes both innings, `MatchResetService` atomically resets deliveries/innings/predictions while preserving `users`, `chat_messages`, and strictly increasing `matches.last_seq_no`.

---

## Running Tests & Builds (Windows PowerShell)

### Backend (JUnit 5 + Mockito + Spring Boot Test)
```powershell
cd backend
mvn clean test -B
```

### Frontend Production Build
```powershell
cd frontend
npm run build
```

---

## Known Limitations

- Optional photorealistic `.glb` athlete models (`frontend/public/models/{bowler,batsman,fielder}.glb`) are not included; the 3D Arena renders the PBR stadium and CV ball-tracking overlays without cartoon substitutes.
- Live Gemini AI responses require `GEMINI_API_KEY` (graceful deterministic fallback is active when unset).
- Real Email OTP dispatch requires `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS_ENABLE`, and `MAIL_FROM` (when SMTP is not configured or fails authentication/transport, `POST /api/auth/otp/request` returns HTTP `503`/`502` and never pretends an email was sent).
- Redis Pub/Sub cross-instance scaling, Offline PWA, and Voice Ask Match are not implemented.

---

## Deployment Guide

- **Frontend (Vercel):** Deploy `frontend/` with Root Directory `frontend`, Build Command `npm run build`, Output Directory `dist`. Set `VITE_API_BASE_URL` and `VITE_WS_BASE_URL`.
- **Backend (Railway / Render):** Deploy `backend/` using `backend/Dockerfile`. Configure `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET`, `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`, `GEMINI_API_KEY`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS_ENABLE`, `MAIL_FROM`, and `FRONTEND_URL`. Ensure WebSocket support is enabled.
- **Database:** Managed PostgreSQL (Neon, Supabase, Railway Postgres, or Render Postgres). Flyway runs `V1`–`V5` automatically on startup.
