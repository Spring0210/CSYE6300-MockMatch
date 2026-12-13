# MockMatch

**CSYE 6300 Software Design Patterns, Group 11 final project**

Yun Xu, Jiajun Zheng, Zehao Wu, Rajath Kiran Hegde and Harshitha Kasu

MockMatch pairs students for a 60-minute practice interview. Two classmates can work on the
same topic or trade coaching in algorithms, object-oriented design (OOD) or behavioral questions.
The application checks for a shared hour before an invitation and again when the recipient accepts.

## Build and run with the demo data

Extract the whole archive. In two terminals, start in the `MockMatch` folder that contains
this README, `backend/` and `frontend/`. Use JDK 17 and set `JAVA_HOME` to its installation directory.
Use Node.js 22 with npm. The first build downloads Maven and dependencies,
so it requires internet access. The Maven wrapper is included. The H2 profile needs no
external database, Docker, account, API key or environment file.

Check your tools with `java -version`, `javac -version`, `node -v` and `npm -v`.
The tested versions are JDK 17.0.12, Node.js 22.19.0 and npm 10.9.3.

### Terminal 1. Build and launch the API

On macOS or Linux, run the following commands. The package step runs the Java tests.

```sh
cd backend
sh ./mvnw clean package
java -jar target/mockmatch-backend-1.0.0.jar --spring.profiles.active=h2
```

On Windows, use PowerShell.

```powershell
cd backend
.\mvnw.cmd clean package
java -jar target/mockmatch-backend-1.0.0.jar --spring.profiles.active=h2
```

Wait for the backend to start on port 8080 and seed the four accounts.
Leave this terminal running. H2 holds data in memory. Restarting the API resets the demo.

### Terminal 2. Build and launch the web app

```sh
cd frontend
npm ci
npm test
npm run build
npm run dev -- --strictPort
```

Open <http://localhost:5173>. Vite forwards `/api` to Spring Boot. Use a demo account button
to fill the login form, then click **Log in**. Stop each server with Ctrl+C.
To run tests alone, use `sh ./mvnw test` (Windows `.\mvnw.cmd test`) in `backend` and
`npm test` in `frontend` after installing the dependencies.

**If 8080 or 5173 is busy**, use these launch commands after the builds. Keep the same
working directories as above. The demo then runs at <http://127.0.0.1:5189>.

```sh
# Terminal 1 in backend
java -jar target/mockmatch-backend-1.0.0.jar --spring.profiles.active=h2 --server.address=127.0.0.1 --server.port=8098 --mockmatch.web-origins=http://127.0.0.1:5189

# Terminal 2 in frontend (macOS or Linux)
MOCKMATCH_API_TARGET=http://127.0.0.1:8098 npm run dev -- --host 127.0.0.1 --port 5189 --strictPort
```

For Terminal 2 on Windows, set `$env:MOCKMATCH_API_TARGET="http://127.0.0.1:8098"` on
its own line before `npm run dev -- --host 127.0.0.1 --port 5189 --strictPort`.

### Optional persistent database

Run `docker compose up -d` from the folder containing this README, wait for MySQL 8.4 to
finish initializing on port 3306, then replace the H2 launch command in `backend` with
`java -jar target/mockmatch-backend-1.0.0.jar --spring.profiles.active=mysql --spring.datasource.password=mockmatch`.
The compose password is for this local demo only. To stop the database, run
`docker compose down` from the same folder as `docker-compose.yml`. The named volume
retains its data. For an existing MySQL server set `DB_HOST`, `DB_PORT`, `DB_NAME`,
`DB_USER` and `DB_PASSWORD` for an empty database, and omit the password flag.
Demo data loads only when the users table is empty. Use H2 to replay the demo without
changing a previous milestone's database.

## Demo accounts and walkthrough

The password for the four local demo accounts is `password123`. The sign-in page
provides a button for each. Use separate browser profiles for simultaneous logins,
or log out to change roles. The browser displays times in its local time zone.

| Account | What to show |
| --- | --- |
| murphy@mockmatch.dev | Wants to practice OOD and can coach algorithms. |
| ben@mockmatch.dev | Can coach OOD. Shares the earliest available hour with Murphy. |
| kevin@mockmatch.dev | Can coach OOD. Shares three later hours and Murphy's time zone. |
| admin@mockmatch.dev | Can inspect accounts, session statistics and the audit log. |

1. **Compare partners.** As Murphy, choose OOD under **Find partners**. **Earliest available** puts Ben first. **Most common slots** and **Similar time zone** put Kevin first. Both qualify under the same matching rules.
2. **Rate a past session.** In **My sessions**, find the completed Algorithm session with Kevin under **History**. Choose **Leave feedback**, write a comment and select 5 out of 5. Send it. The action disappears for Murphy on this session.
3. **Compare ratings.** Return to **Find partners**, choose **Best rated** and check that Kevin ranks above unrated Ben. Only the average and count appear on partner cards. The written comment stays between the participants.
4. **Book an hour.** Pick Ben's free slot and send the invitation. Log in as Ben, open **My sessions** and accept. Add a meeting link from Zoom, Meet or Teams if desired. Choose **Export calendar (.ics)** to save the confirmed session. This is a one-time export. Download a new copy if the meeting details change.
5. **Verify results.** Murphy's notification bell shows Ben's acceptance. Log in as Admin. The table shows one confirmed OOD session and one completed Algorithm session. The audit log lists events without revealing feedback text.
6. **Try the reminder separately.** Start fresh in H2. In each student's **Profile**, add the same future half-hour boundary within the next hour, for example 3:30 PM if it is 3:10 PM. Book that specific slot. An immediate reminder goes to both participants when they confirm inside the one-hour window. For earlier bookings, the scheduler checks once per minute. Repeated checks skip sessions that already received a reminder.

## What changed after Milestone 2

| Feature | Behavior |
| --- | --- |
| Session reminders | Both participants get one in-app reminder during the hour before a confirmed session. |
| Session ratings | Each participant can add a whole-number rating from 1 to 5 to their written feedback after completion. |
| Best rated | Average received rating determines rank. Unrated partners follow rated partners. Earlier slots, then name and ID break ties. |
| Admin statistics | Each invitation counts once by topic and current status. The overview also counts accounts. |
| Calendar export | A client-side Adapter converts a confirmed session to an iCalendar event with UTC start and end times. |

## Technology

| Layer | Tech |
|-------|------|
| Backend | Java 17, Spring Boot 3.4 (Web, Data JPA, Validation), BCrypt |
| Frontend | React 18.3.1, Vite 6.4.6, React Router 7.18.7 |
| Database | MySQL 8 (default) or in-memory H2 (zero-setup mode) |
| Tests | JUnit 5, Spring Boot Test, MockMvc, Node.js test runner |

## Milestone history

### Milestone 2

* **In-app notifications** for invitations received, accepted, declined, withdrawn, cancelled
  (by a person or automatically), expired and completed, meeting-link changes and new feedback.
  Unread badge in the top bar (refreshed every 30 s and on every page change), a Notifications page
  with *Mark all as read*. Nobody is notified about their own action.
* **Audit log** of every invitation event for administrators.
* **Written feedback** after a completed session, once per participant, private to the pair.
* **Extended profile**: bio, experience level and target roles, shown on partner cards.
* **Blocking**: blocked pairs are never recommended to each other and cannot invite each other,
  in either direction. Blocking cancels pending invitations between them.
* **Similar time zone** ranking, and partner cards show how many hours apart a partner is.
* **Redesigned interface**: dark graphite-and-blue design system, sign-in page with product overview,
  avatars, empty states, loading skeletons and phone-friendly layouts.

### Milestone 1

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

Every transition below is recorded as an event and published to the observers (notifications and
audit log). A completed session additionally accepts one piece of feedback from each participant.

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
| **Observer** | `backend/.../notification/` | `InvitationEventPublisher` (subject) notifies `NotificationObserver` and `AuditLogObserver` of every invitation event. `Invitation` records its own events, and every service path publishes them. |
| **State** (feedback) | `CompletedState` | Each participant may give feedback once in COMPLETED. `allowedActions` offers `LEAVE_FEEDBACK` until then. The same state checks the optional rating. |
| **Strategy** | `backend/.../matching/strategy/` | `EarliestAvailableStrategy`, `MostCommonSlotsStrategy`, `SimilarTimezoneStrategy` and `BestRatedStrategy` rank the same eligible partners differently. Students can switch at runtime. |
| **Decorator** | `backend/.../matching/eligibility/` | Wraps the basic student check with (M2) `BlockedPartnerEligibilityDecorator`, then topic and availability checks. Recommendations and invitations use the same composition and return the first rejection. |
| **Builder** | `Invitation.builder()` | Validates the required fields and sets the end time 60 minutes after the start. |
| **Factory Method** | `backend/.../user/AccountFactory` | `StudentAccountFactory` (public sign-up) and `AdminAccountFactory` (seeded) share one account-creation algorithm. |
| **Adapter** | `frontend/src/calendarAdapter.js` | Converts a participant’s confirmed session view to an iCalendar event for download. |

## API overview

| Method | Path | Notes |
|--------|------|-------|
| POST | `/api/auth/register`, `/api/auth/login`, `/api/auth/logout` | login and registration return `{token, user}` |
| GET / PUT | `/api/me`, `/api/me/profile` | profile, practice preferences, bio, experience level, target roles |
| GET / POST / DELETE | `/api/me/availability[/{id}]` | free 60-minute slots |
| GET | `/api/recommendations?topic=OOD&strategy=earliest\|most-slots\|timezone\|best-rated` | ranked partners |
| POST / GET | `/api/invitations`, `/api/invitations?box=all\|sent\|received` | create, list |
| POST | `/api/invitations/{id}/accept\|decline\|cancel` | lifecycle actions |
| PUT | `/api/invitations/{id}/meeting-link` | confirmed sessions only |
| POST | `/api/invitations/{id}/feedback` | `{"text":"Helpful examples","rating":5}`, rating optional, completed sessions only, once per participant |
| GET | `/api/notifications`, `/api/notifications/unread-count` | my latest 50 notifications, unread count |
| POST | `/api/notifications/{id}/read`, `/api/notifications/read-all` | mark as read |
| GET / POST / DELETE | `/api/me/blocks[/{userId}]` | my block list |
| GET | `/api/admin/users`, `/api/admin/invitations`, `/api/admin/audit-log` | administrators only |

Protected endpoints need `Authorization: Bearer <token>`. Errors are returned as `{"error": "..."}`.

## Project layout

```
backend/    Spring Boot API (packages: auth, user, profile, matching, invitation, notification, block, admin, config, common)
frontend/   React app (pages: Login, Register, Profile, Find partners, My sessions, Notifications, Admin)
docker-compose.yml   optional MySQL
```
