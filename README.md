# MockMatch: Peer Mock Interview Matching

CSYE 6300 Software Design Patterns, Group 11, final project, Milestone 1 MVP.

MockMatch helps students looking for software-engineering jobs book a 60-minute mock interview
with a classmate. Students can practise **Algorithm**, **OOD**, or **Behavioral Questions (BQ)**
together when they share a free hour. They can choose the same topic or help each other with
different topics. The invitation records the chosen topic and time. Participants can add a Zoom,
Google Meet or Microsoft Teams link.

| Layer | Tech |
|-------|------|
| Backend | Java 17, Spring Boot 3.4 (Web, Data JPA, Validation), BCrypt |
| Frontend | React 18 + Vite 5, React Router |
| Database | MySQL 8 (default) or in-memory H2 (zero-setup mode) |
| Tests | JUnit 5, Spring Boot Test + MockMvc |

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

#### Windows (PowerShell) notes

Use `mvnw.cmd` instead of `./mvnw`, and set environment variables with `$env:NAME="value"` on its
own line (PowerShell does not support the `NAME=value command` prefix form used above):

```powershell
cd backend
$env:DB_PASSWORD="mockmatch"; .\mvnw.cmd spring-boot:run
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"   # H2 mode; quote the -D flag
```

Run every command from inside `backend/` or `frontend/`, not the repository root — `npm ci` and
`mvnw.cmd` fail if `package.json` / `pom.xml` aren't in the current directory.

### 2. Frontend (http://localhost:5173)

```bash
cd frontend
npm ci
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

Times are generated in `America/New_York` (`mockmatch.demo-timezone`). Restarting the backend in
H2 mode gives you a fresh copy of the demo accounts and upcoming slots.

### Acceptance scenario

1. **Strategy.** Log in as Murphy and open *Find partners* (OOD). Ben and Kevin can both coach Murphy
   on OOD, and Murphy can coach each of them on Algorithm. With *Earliest available*, Ben is #1
   (1 common slot). Switch to *Most common slots* and Kevin becomes #1 (3 common slots).
2. **Invite.** Click Ben's tonight slot and Kevin's tomorrow 19:00 slot and send both invitations.
3. **State.** Log in as Ben, open *My sessions*, accept, and add a Zoom link. Log in as Kevin and
   decline. Murphy now sees Ben's session *Confirmed* with the link, and Kevin's *Declined* with no
   actions left.
4. **Conflict rule.** Accepting an invitation fails if either person already has a confirmed session
   at that time. Accepting also cancels overlapping pending invitations for either person.
5. **Availability changes.** Send a new invitation, then remove its free slot from either
   participant's profile. The pending invitation moves to history with an explanation. Opening
   it from an older tab and trying to accept it returns a conflict.

To try a BQ match, register two students who both want to practise Behavioral Questions, leave their
optional help topics empty, and give them the same future start time. Open *Find partners* as
either student, select *Behavioral Questions (BQ)* and invite the other student for that hour.

## Features (Milestone 1)

* Register / log in / log out (token auth, BCrypt passwords). Roles: user and administrator.
* One profile page: *what I want to practise*, *what I can coach*, *when I'm free*. Times are stored
  in UTC and displayed in the browser's time zone.
* Partner recommendations explain the shared practice topic or the topics each student can help
  with, plus the number of common free slots.
  Changing the ranking reorders the same eligible partners.
* Send an invitation for a common free slot, with an optional message. If the other student has
  already invited you for that hour, the recommendation links to the received invitation.
* Removing a free slot cancels pending invitations at that start time. Accepting checks both
  participants' current availability again.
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
   │ withdraw (sender) / slot taken or removed ──▶ CANCELLED
   └ start time passes ─────────────────────▶ EXPIRED
```

## Design patterns

| Pattern | Where | What it does |
|---------|-------|--------------|
| **State** | `backend/.../invitation/state/` | One class per status. Each state allows only its own transitions and decides which buttons the UI shows (`allowedActions`). |
| **Strategy** | `backend/.../matching/strategy/` | `EarliestAvailableStrategy` and `MostCommonSlotsStrategy` rank the same eligible partners differently; switchable at runtime. |
| **Decorator** | `backend/.../matching/eligibility/` | Wraps the basic student check with topic and availability checks. Recommendations and invitations use the same composition and return the first rejection. |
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
