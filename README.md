
# 🏏 Krikbuzz Live — The Pulse of Cricket

<p align="center">
  <strong>Live Cricket • AI Intelligence • Real-Time Fan Experience</strong>
</p>

<p align="center">
  <a href="https://krikbuzz-live-phi-ten.vercel.app/">🌐 Live Demo</a> •
  <a href="https://github.com/hrithikkumar25/krikbuzz-live">💻 GitHub Repository</a>
</p>

Krikbuzz Live is a full-stack, real-time cricket match centre designed to deliver an interactive cricket experience through live score updates, ball-by-ball commentary, AI-powered match insights, predictions, leaderboards, and fan engagement.

Built using Java, Spring Boot, React, PostgreSQL, WebSockets, and Google Gemini AI, the platform combines real-time match simulation with intelligent cricket analytics.

> **Note:** The deployed frontend is available on Vercel. Full production functionality requires the backend and database to be deployed and connected.

---

## ✨ Key Features

### 🏟️ Live Cricket Match Centre
- Real-time cricket scoreboard.
- Ball-by-ball match updates.
- Batting and bowling scorecards.
- Run rate and required run rate.
- Partnership and fall of wickets.
- Over-by-over match statistics.

### ⚡ Real-Time Match Engine
- Spring Boot scheduled cricket simulator.
- Automatic delivery generation every 3 seconds.
- Persistent delivery history.
- Native WebSocket communication.
- Sequence-based event replay after reconnection.
- Automatic demo match restart.

### 🤖 AI-Powered Match Intelligence
- AI-generated ball commentary using Google Gemini.
- Ask the Match conversational interface.
- Match insights based on persisted match data.
- AI match summaries with fallback responses.

### 🎯 Prediction Arena
- Predict runs for upcoming overs.
- Three prediction buckets: 0–5, 6–10, and 11+.
- Automatic prediction locking.
- Exact and adjacent prediction scoring.
- Live leaderboard.

### 💬 Fan Zone
- Real-time fan chat.
- AI-based message moderation.
- Rate limiting.
- Stadium reaction meter.
- Fan commentary and voting.

### 🔐 Authentication & Security
- JWT-based authentication.
- BCrypt password hashing.
- Role-based access control (FAN / ADMIN).
- Passwordless Email OTP authentication.
- Protected backend endpoints.

### 🎮 Interactive 3D Stadium
- Three-dimensional cricket stadium.
- Multiple broadcast camera angles.
- Ball trajectory visualization.
- Simulated ball-tracking overlays.

---

## 🛠️ Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 18, Vite, Tailwind CSS |
| UI & Animation | Framer Motion, Lucide React |
| 3D Visualization | Three.js, React Three Fiber |
| Charts | Recharts |
| Backend | Java 21, Spring Boot 3.3.5 |
| Security | Spring Security, JWT, BCrypt |
| Database | PostgreSQL |
| ORM | Spring Data JPA, Hibernate |
| Database Migration | Flyway |
| Real-Time | Native WebSockets |
| AI Integration | Google Gemini API |
| Build & Deployment | Maven, Docker, Docker Compose, Vercel |

---

## 🏗️ Architecture

```text
                 USER
                   |
                   v
          React + Vite Frontend
                   |
           REST API / WebSocket
                   |
                   v
          Spring Boot Backend
                   |
       +-----------+-----------+
       |           |           |
       v           v           v
    Security    Simulator   AI Service
       |           |           |
       +-----------+-----------+
                   |
                   v
               PostgreSQL
                   |
                   v
           Persistent Match Data
```

---

## 📁 Project Structure

```text
krikbuzz-live/
│
├── backend/
│   ├── src/main/java/
│   │   └── live/krikbuzz/
│   │       ├── config/
│   │       ├── controller/
│   │       ├── dto/
│   │       ├── entity/
│   │       ├── exception/
│   │       ├── repository/
│   │       ├── security/
│   │       ├── service/
│   │       ├── simulator/
│   │       └── websocket/
│   │
│   └── src/main/resources/
│       └── db/migration/
│
├── frontend/
│   ├── public/
│   └── src/
│       ├── components/
│       ├── pages/
│       ├── hooks/
│       └── services/
│
├── docs/
├── .env.example
├── ARCHITECTURE.md
├── docker-compose.yml
└── README.md
```

---

## ⚙️ Getting Started

### Prerequisites

Make sure you have the following installed:

- Java 21
- Maven 3.9+
- Node.js 18+
- PostgreSQL 16 or 18
- Git
- Docker Desktop (optional)

### 1. Clone the Repository

```bash
git clone https://github.com/hrithikkumar25/krikbuzz-live.git

cd krikbuzz-live
```

### 2. Configure Environment Variables

Copy the environment example file:

**Windows PowerShell:**

```powershell
Copy-Item .env.example .env
```

**Linux / macOS:**

```bash
cp .env.example .env
```

Configure the database, JWT, AI, and SMTP credentials in your local environment.

> Never commit actual credentials or API keys to GitHub.

### 3. Configure PostgreSQL

Create the database user and database:

```sql
CREATE USER krikbuzz WITH PASSWORD 'your_password';

CREATE DATABASE krikbuzz OWNER krikbuzz;
```

Flyway automatically applies database migrations when the backend starts.

### 4. Start the Backend

```bash
cd backend

mvn spring-boot:run
```

Backend health endpoint:

```text
http://localhost:8080/api/health
```

### 5. Start the Frontend

Open another terminal:

```bash
cd frontend

npm install

npm run dev -- --port 5173
```

Open the application:

```text
http://localhost:5173
```

---

## 🔌 API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/health` | Health check |
| POST | `/api/auth/signup` | User registration |
| POST | `/api/auth/login` | User login |
| POST | `/api/auth/otp/request` | Request email OTP |
| POST | `/api/auth/otp/verify` | Verify email OTP |
| GET | `/api/matches` | Fetch matches |
| GET | `/api/matches/{id}/balls` | Ball-by-ball history |
| GET | `/api/matches/{id}/scoreboard` | Match scoreboard |
| POST | `/api/matches/{id}/predictions` | Submit prediction |
| GET | `/api/matches/{id}/leaderboard` | Match leaderboard |
| POST | `/api/matches/{id}/chat` | Send fan message |
| POST | `/api/matches/{id}/ask` | Ask the Match |
| POST | `/api/matches/{id}/simulate` | Admin match simulation |

### WebSocket

```text
/ws?matchId=demo&since=0
```

The WebSocket engine broadcasts live ball events and other match activities. Reconnecting clients can replay missed deliveries using sequence numbers.

---

## 🧪 Testing

### Backend Tests

```bash
cd backend

mvn clean test -B
```

### Frontend Production Build

```bash
cd frontend

npm run build
```

---

## 🚀 Deployment

| Component | Platform | Status |
|---|---|---|
| Frontend | Vercel | Deployed |
| Backend | Production hosting | Pending |
| PostgreSQL | Production database | Pending |
| WebSocket | Requires deployed backend | Pending |

### 🌐 Live Frontend

[https://krikbuzz-live-phi-ten.vercel.app/](https://krikbuzz-live-phi-ten.vercel.app/)

The frontend requires a publicly accessible Spring Boot backend and production PostgreSQL database for complete functionality.

---

## 🔒 Environment Configuration

Important environment variables include:

```env
DATABASE_URL=
DATABASE_USERNAME=
DATABASE_PASSWORD=

JWT_SECRET=

GEMINI_API_KEY=

SMTP_HOST=
SMTP_PORT=
SMTP_USERNAME=
SMTP_PASSWORD=

FRONTEND_URL=

VITE_API_BASE_URL=
VITE_WS_BASE_URL=
```

Refer to `.env.example` for the complete configuration.

---

## 🔮 Future Improvements

- Redis Pub/Sub for multi-instance real-time scaling.
- Progressive Web App support.
- Push notifications for wickets and match events.
- Voice-enabled Ask the Match.
- Real cricket data provider integration.

---

## 👨‍💻 Author

**Hrithik Kumar**

B.Tech — Computer Science & Engineering (Data Science)

- GitHub: [hrithikkumar25](https://github.com/hrithikkumar25)

---

<p align="center">
  <strong>Krikbuzz Live — Experience Every Ball. Understand Every Moment.</strong>
</p>
