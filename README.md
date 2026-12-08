# SmartWaste AI

**AI-Powered Smart Waste Management Reporting, Tracking, and Decision Support System**
Java 21 · Spring Boot 3 · Spring JDBC (JdbcTemplate) · MySQL 8 · HTML/CSS/JavaScript (no frontend framework)

A 2nd-year Computer Science mini project. Citizens report waste problems with a photo, get a complaint ID,
and track it through Submitted → Under Review → Assigned → In Progress → Resolved (or Rejected). An AI
service (or a transparent rule-based fallback when none is configured) suggests a category, priority,
summary and next action. Staff review, assign, resolve, and see analytics and decision-support answers
built entirely from the live database.

## Problem statement
Improper waste disposal — overflowing bins, illegal dumping, delayed collection — is common, and phone-call
or in-person reporting is slow and hard to track. This system gives every report a visible ID and status,
and gives staff a queue they can search, filter, prioritise and act on.

## Features
- Citizen registration/login, complaint reporting with an optional photo, complaint tracking by ID, edit/withdraw while Submitted, notifications, profile.
- Staff login, dashboard, complaint search/filter/sort, assignment, status changes, priority override (with reason), notes, resolution, staff accounts, CSV reports.
- **AI features** (input → processing → output → storage → display, for each): complaint classification, priority prediction, summary, suggested action, and a help assistant — all advisory; staff make the final call. See "AI implementation" below.
- Analytics and decision support computed from the database: complaint trend, category/area/priority breakdowns, average resolution time, top areas, repeated problem areas, complaints needing attention, oldest unresolved, rising categories.

## Technology stack
Java 21 · Spring Boot 3.3 (Web, JDBC, Validation) · Spring JDBC (`JdbcTemplate`, prepared statements — **no ORM**) · MySQL 8 · Maven · `spring-security-crypto` (BCrypt password hashing only — the full Spring Security framework is **not** used; authentication/authorization is handled by a small `AuthInterceptor` and `AuthContext`, described below) · Plain HTML/CSS/JavaScript with hand-written SVG charts (no frontend framework, no build step).

## Project structure
```
smart-waste-management/
├── pom.xml
├── .env.example                  # copy to .env and fill in
├── database/schema.sql           # same schema also auto-runs on startup
├── docs/                         # ER diagram, API reference, viva prep
├── src/main/java/com/smartwaste/
│   ├── controller/                # REST endpoints
│   ├── service/                   # business logic (incl. AIService, AdminService, AnalyticsService)
│   ├── repository/                # JdbcTemplate + prepared-statement SQL
│   ├── model/                     # User, Admin, WasteCategory, Priority, Status
│   ├── dto/                       # request/response records
│   ├── ai/                        # RuleBasedAnalyzer (transparent fallback), HelpBot
│   ├── config/                    # AuthInterceptor, AuthContext, WebConfig, startup data
│   └── exception/                 # ApiException, GlobalExceptionHandler
├── src/main/resources/
│   ├── application.properties
│   ├── schema.sql
│   └── static/                    # the whole website (plain HTML/CSS/JS)
│       ├── index.html, login.html, register.html, track.html, ...
│       ├── admin/                 # staff pages
│       ├── css/theme.css
│       └── js/app.js              # shared API client, rendering, charts
└── src/test/java/...              # unit tests for the rule-based analyzer
```

## Required software
- JDK 21
- Maven 3.9+ (or use an IDE's built-in Maven)
- MySQL 8 (and optionally MySQL Workbench)
- IntelliJ IDEA or VS Code
- Git
- A browser
- (Optional) Postman, to try the API directly

## Setup and running
1. **Install MySQL** and make sure it is running. You do **not** need to create the database or tables by
   hand — the app creates the `smart_waste_management` database and every table automatically on startup
   (`spring.datasource.url` includes `createDatabaseIfNotExist=true`, and `schema.sql` runs on every start;
   it only uses `CREATE TABLE IF NOT EXISTS`, so it is safe to restart the app repeatedly).
2. **Configure your environment.** Copy `.env.example` to `.env` in the project root (same folder as
   `pom.xml`) and fill in your MySQL username/password:
   ```
   cp .env.example .env
   ```
3. **Run it:**
   ```
   mvn spring-boot:run
   ```
   or build a jar and run that:
   ```
   mvn clean package
   java -jar target/smart-waste-management-1.0.0.jar
   ```
4. Open **http://localhost:8080**.
5. **First staff login**: on first startup (when no staff account exists yet), an administrator account is
   created automatically from `ADMIN_EMAIL` / `ADMIN_PASSWORD` in your `.env` (defaults:
   `admin@smartwaste.local` / `Admin@12345` — **change this** before using the system for anything real).
   Sign in at **/admin/login**.
6. **(Optional) demo data** for a presentation: set `DEMO_DATA=true` in `.env` before first startup. This
   loads about three dozen complaints in different areas, categories, priorities and statuses, every one
   titled with a `[DEMO]` prefix so it is never mistaken for real data, plus a demo citizen login
   (`demo.citizen@smartwaste.local` / `Demo@1234`).
7. **(Optional) AI service**: without `AI_API_KEY` set, complaint analysis and the assistant use the
   built-in, clearly labelled **Rule-Based Fallback** — the site is fully functional either way. To connect
   a real AI model, set `AI_API_KEY` (and optionally `AI_MODEL`) in `.env`; the app calls it over HTTPS and
   automatically falls back to the rule-based analysis if the call fails.

## Environment variables (`.env`)
See `.env.example` for the full list with comments: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`ADMIN_NAME`/`ADMIN_EMAIL`/`ADMIN_PASSWORD`, `AI_API_KEY` (optional), `DEMO_DATA` (optional),
`UPLOAD_DIR` / `SERVER_PORT` (optional). Nothing sensitive is hard-coded in the source; `.env` is
git-ignored so it never reaches GitHub.

## Pages
`/` `/login` `/register` `/forgot-password` `/dashboard` `/report` `/complaints` `/complaints/{id}` `/track`
`/profile` `/assistant` `/notifications` `/admin/login` `/admin/dashboard` `/admin/complaints`
`/admin/complaints/{id}` `/admin/analytics` `/admin/decision-support` `/admin/officers`

## API
Full endpoint list in `docs/api-reference.md`.

## AI implementation
For every AI feature: **input** is the complaint's title, description, location, area and citizen-chosen
category → **processing**: sent to the configured AI model over HTTPS, or (when no key is set, or the call
fails) the transparent, keyword-based `RuleBasedAnalyzer` → **output**: category, priority, a short summary,
a suggested action, a reason, and — only when a real AI model reports one — a confidence level → **storage**:
one row per complaint in `complaint_ai_analysis`, tagged `AI_MODEL` or `RULE_BASED_FALLBACK` → **display**:
the AI panel on the complaint detail pages (citizen and staff) and right after submission → **use**: staff
treat it as advice; they can re-run it, and can override the priority with a required reason, which is
logged. The fallback is never presented as machine learning, and no accuracy percentage is claimed anywhere
because none has been measured.

## Security
- Passwords hashed with BCrypt (`spring-security-crypto`), never stored or logged in plain text.
- All SQL goes through `JdbcTemplate` with `?` placeholders — no string-concatenated SQL anywhere.
- Every state-changing request must carry `X-Requested-With: XMLHttpRequest` (checked by `AuthInterceptor`)
  as a CSRF guard, since a request forged from another site cannot add that header.
- Server-side sessions; the session ID is regenerated on login (session-fixation protection).
- Role separation: `AuthInterceptor` blocks `/api/admin/**`, `/api/analytics/**`, `/api/reports/**` from
  anyone who is not staff; each controller also re-checks with `AuthContext.requireStaff` /
  `requireUser`, and every citizen query is scoped to `user_id = ?` so citizens can only ever see and edit
  their own complaints.
- Image uploads are checked for extension, declared content type, **and** the file's real byte signature,
  size-limited to 5 MB, and stored under a random file name (the original name is discarded).
- Login is rate-limited (5 failed attempts per identifier per 10 minutes).
- User-facing errors never include a stack trace; details are only written to the server log.

## Testing
Automated: `src/test/java/.../ai/RuleBasedAnalyzerTest.java` — unit tests for the fallback analyzer
(category detection, priority scoring, labelling). Run with `mvn test`.

Suggested manual test cases (see also `docs/viva-prep.md`):

| Test case | Input | Expected result |
|---|---|---|
| Registration | Valid details | Account created |
| Registration | Existing email | "An account with this email already exists." |
| Login | Correct credentials | Redirected to dashboard |
| Login | Wrong password | "Incorrect email or password." |
| Complaint | Valid data | Complaint created with an ID like SWM-2026-00001 |
| Complaint | Description under 20 characters | Validation error |
| Image | Valid JPG/PNG under 5 MB | Upload succeeds |
| Image | A renamed non-image file | "This file is not a valid image." |
| Tracking | Valid ID | Complaint shown with a timeline |
| Tracking | Unknown ID | "Complaint not found." |
| Admin | Change status without notes on a closing status | Blocked until notes are added |
| AI | Any complaint text | Analysis returned and labelled with its source |

This system has **not** been claimed to pass any test that was not actually run; only the automated unit
tests above have been executed as part of building this project. Run the manual cases yourself once MySQL
is available in your environment.

## Advantages
Every report gets a traceable ID and status; staff get a searchable, filterable, prioritised queue instead
of scattered phone calls; analytics and decision support come straight from real data, not estimates.

## Limitations
Password reset is email+phone verification rather than a one-time link/OTP (documented in the UI as a
prototype trade-off); no SMS/email notifications yet (in-app only); no image-based (computer vision) waste
recognition; single-server file storage for photos.

## Future enhancements
Computer-vision waste classification from the photo, SMS/email notifications, a mobile app, IoT bin
sensors, collection-route optimisation, multilingual support — see `Section 42` of the original brief and
`docs/viva-prep.md`.

## Team
Add your team members' names/roll numbers here before submission.

## License
Academic project — for coursework submission at Chennai Institute of Technology.
