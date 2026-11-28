# MockMatch: Peer Mock Interview Matching

CSYE 6300 Software Design Patterns, final project, Milestone 1 MVP.

MockMatch helps students looking for software-engineering jobs find a classmate whose free time
matches theirs and who can interview them on a chosen question type, then book a 60-minute mock
interview. Version 1 supports **Algorithm** and **OOD** interviews. The video call happens on Zoom,
Google Meet or Microsoft Teams; the platform stores the meeting link.

| Layer | Tech |
|-------|------|
| Backend | Java 17, Spring Boot 3.4 (Web, Data JPA, Validation), BCrypt |
| Frontend | React 18 + Vite 5, React Router |
| Database | MySQL 8 (default) or in-memory H2 (zero-setup mode) |
| Tests | JUnit 5, Spring Boot Test + MockMvc (19 tests) |

## Requirements

* JDK 17+ (`java -version`)
* Node.js 18+ and npm (`node -v`)
* MySQL 8+ **or** Docker **or** nothing (use the H2 mode)

Maven is not required: the backend ships with the Maven wrapper (`./mvnw`).

## Run it

### 1. Backend (http://localhost:8080)

Option A: MySQL (default). The database `mockmatch` is created automatically.

```bash
cd backend
./mvnw spring-boot:run                       # uses root with an empty password on localhost:3306
# other credentials:
DB_USER=me DB_PASSWORD=secret ./mvnw spring-boot:run
```

No local MySQL? Start one with Docker from the repository root, then run the backend with its password:

```bash
docker compose up -d
cd backend && DB_PASSWORD=mockmatch ./mvnw spring-boot:run
```

Option B: zero setup with in-memory H2 (data is lost when the backend stops):

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

On Windows use `mvnw.cmd` instead of `./mvnw`.

### 2. Frontend (http://localhost:5173)

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The dev server forwards `/api` to the backend.

### 3. Tests

```bash
cd backend
./mvnw test          # runs on H2, no MySQL needed
```

## Demo accounts

On an empty database the backend creates these accounts (password `password123` for all).
The login page has one-click buttons for them.

| Account | Wants to practise | Can coach | Free time (relative to when the backend starts) |
|---------|-------------------|-----------|-------------------------------------------------|
| murphy@mockmatch.dev | OOD | Algorithm | tonight (now + 2 h), tomorrow 19:00, 20:00, 21:00 |
| ben@mockmatch.dev | Algorithm | OOD | tonight (now + 2 h), the day after tomorrow 10:00 |
| kevin@mockmatch.dev | Algorithm | OOD | tomorrow 19:00, 20:00, 21:00 |
| admin@mockmatch.dev | (administrator) | | |

Times are generated in `America/New_York` (`mockmatch.demo-timezone`). To reset the demo, drop the
database and restart the backend: `mysql -uroot -e "DROP DATABASE mockmatch"`.

### Acceptance scenario

1. **Strategy.** Log in as Murphy and open *Find partners* (OOD). With *Earliest available*, Ben is #1
   (free tonight, 1 common slot). Switch to *Most common slots*: Kevin becomes #1 (3 common slots).
2. **Invite.** Click Ben's tonight slot and Kevin's tomorrow 19:00 slot and send both invitations.
3. **State.** Log in as Ben, open *My sessions*, accept, and add a Zoom link. Log in as Kevin and
   decline. Murphy now sees Ben's session *Confirmed* with the link, and Kevin's *Declined* with no
   actions left.
4. **Conflict rule.** Accepting an invitation fails if either person already has a confirmed session
   at that time. Accepting also cancels the other pending invitations either person had for that
   time slot.

## Features (Milestone 1)

* Register / log in / log out (token auth, BCrypt passwords). Roles: user and administrator.
* One profile page: *what I want to practise*, *what I can coach*, *when I'm free* (60-minute slots, stored in UTC, shown in local time).
* Partner recommendations with a reason ("Can coach OOD · 3 common free slots") and two switchable rankings.
* Send an invitation for a common free slot, with an optional message.
* Receiver accepts or declines; sender can withdraw; either participant can cancel a confirmed session before it starts.
* Confirmed sessions: either participant adds or changes the meeting link (Zoom / Meet / Teams only).
* Pending invitations expire at their start time; confirmed sessions complete at their end time.
* *My sessions* page with All / Received / Sent tabs and full history.
* Admin page: all users and all invitations (read-only).

## Invitation lifecycle

```
            accept (receiver)                 end time passes
 PENDING ───────────────────▶ CONFIRMED ─────────────────────▶ COMPLETED
   │  │                          │
   │  │ decline (receiver)       │ cancel (either participant, before start)
   │  └──────────▶ DECLINED      └──────────▶ CANCELLED
   │ withdraw (sender) / slot taken ────────▶ CANCELLED
   └ start time passes ─────────────────────▶ EXPIRED
```

## Design patterns

| Pattern | Where | What it does |
|---------|-------|--------------|
| **State** | `backend/.../invitation/state/` | One class per status. Each state allows only its own transitions and decides which buttons the UI shows (`allowedActions`). |
| **Strategy** | `backend/.../matching/strategy/` | `EarliestAvailableStrategy` and `MostCommonSlotsStrategy` rank the same eligible partners differently; switchable at runtime. |
| **Chain of Responsibility** | `backend/.../matching/filter/` | Eligibility rules as a chain: not yourself → student accounts → can coach the topic → has a common free slot. Used both for recommendations and to validate new invitations. |
| **Builder** | `Invitation.builder()` | The only way to create an invitation; sets the 60-minute end time and validates required fields. |
| **Factory Method** | `backend/.../user/AccountFactory` | `StudentAccountFactory` (public sign-up) and `AdminAccountFactory` (seeded) share one account-creation algorithm. |

Planned for Milestone 2: **Observer** (in-app notifications when a meeting link changes or a session is confirmed/cancelled), plus P1 profile and written feedback.

## API overview

| Method | Path | Notes |
|--------|------|-------|
| POST | `/api/auth/register`, `/api/auth/login`, `/api/auth/logout` | returns `{token, user}` |
| GET / PUT | `/api/me`, `/api/me/profile` | profile and practice preferences |
| GET / POST / DELETE | `/api/me/availability[/{id}]` | free 60-minute slots |
| GET | `/api/recommendations?topic=OOD&strategy=earliest\|most-slots` | ranked partners |
| POST / GET | `/api/invitations`, `/api/invitations?box=all\|sent\|received` | create, list |
| POST | `/api/invitations/{id}/accept\|decline\|cancel` | lifecycle actions |
| PUT | `/api/invitations/{id}/meeting-link` | confirmed sessions only |
| GET | `/api/admin/users`, `/api/admin/invitations` | administrators only |

All endpoints except register/login need `Authorization: Bearer <token>`. Errors are returned as `{"error": "..."}`.

## Project layout

```
backend/    Spring Boot API (packages: auth, user, profile, matching, invitation, admin, config, common)
frontend/   React app (pages: Login, Register, Profile, Find partners, My sessions, Admin)
docker-compose.yml   optional MySQL
```
