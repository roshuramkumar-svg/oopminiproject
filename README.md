# Lumen

Lumen is a calm, local-first lifestyle planner built with Java 17+, JavaFX, SQLite, and a small embedded HTTP API. The JavaFX desktop client and responsive browser dashboard share one SQLite database; the web pages are served by the same Java process.

## Screenshots

- **Landing page:** _Screenshot placeholder ? add `docs/screenshots/landing.png`_
- **Planner dashboard:** _Screenshot placeholder ? add `docs/screenshots/dashboard.png`_
- **JavaFX desktop:** _Screenshot placeholder ? add `docs/screenshots/desktop.png`_

## Features

- Tasks with priorities, due dates, reminders, tags, nested subtasks, derived completion, and check-off.
- Dashboard forms for events (including overlap rejection), habit check-ins and streaks, health logs, expenses and monthly category budgets, meals and grocery ingredients, goals, and daily journal entries.
- A unified day/week/month timeline, recent habit heatmap, sustainable-pace and eco summaries, and an eight-area life-balance radar.
- JavaFX desktop and responsive browser planner with dedicated pages for tasks, schedule, habits, wellbeing, journal, finances, meals, goals, and personal insights; each page shares a persistent sidebar and account-scoped data.
- Daily log with date navigation, completed-task history, habit check-ins, sleep/mood, meals, events, spending, and the account's broader sleep/mood correlation.
- Dark mode, four accent palettes on the dashboard, keyboard focus styling, and browser speech capture where Web Speech API is supported.
- Local account creation and sign-in with private per-account planner data, plus a session-ending page.
- Wellbeing booster suggestions with per-account usage history and earned badges based on planner activity.
- Natural-language preview/capture for supported task reminders, expenses, sleep logs, and habits.
- Pearson correlation helper with a minimum sample requirement, sustainability helpers, and life-balance scoring.
- JSON/CSV export, CSV import, ZIP backup/restore, settings, and application logging.
- Embedded REST API with last-write-wins sync merging and conflict IDs.

Lumen is local-first. Accounts are stored in the local SQLite database; passwords are salted PBKDF2 hashes and browser sessions use HttpOnly cookies. Each account sees only its own planner items. On an existing installation, the first account created claims previously unowned planner entries so existing data is preserved; later accounts start with a private planner. Password recovery sends a six-digit, one-time code to the account email; the code expires after 15 minutes, permits at most five guesses, and can be requested once per minute. A successful reset invalidates existing sessions.

To enable password-reset email, configure SMTP environment variables before starting Lumen. For Gmail, use an app password rather than your regular account password:

```powershell
$env:LUMEN_SMTP_HOST = "smtp.gmail.com"
$env:LUMEN_SMTP_PORT = "587"
$env:LUMEN_SMTP_USER = "your-sender@gmail.com"
$env:LUMEN_SMTP_PASSWORD = "your-16-character-app-password"
$env:LUMEN_SMTP_FROM = "your-sender@gmail.com"
.\launch-lumen.cmd
```

Use the SMTP settings provided by your email provider. Never commit SMTP credentials or share them in source control. The password-reset page clearly reports when SMTP is not configured. The default local HTTP server is intended for trusted local use; configure HTTPS before exposing sign-in over an untrusted network.

Some planner workflows remain deliberately basic: recurring-event rules can be saved but occurrences are not expanded into the calendar; goals use manually entered progress rather than linked task/habit calculations; recurring bills, streak freezes, and historical balance trends are not fully automated. Sync is an API merge endpoint rather than an automatic device-to-device client. Boosters are logged wellbeing prompts rather than timed exercises, and badges are earned from planner milestones. Scheduled backups run in the background, but there is no backup-management UI; reminders do not yet have snooze or operating-system notification integration. CSV import and backup restore are available through the Java file-I/O service, not dashboard forms.

## Architecture

```mermaid
flowchart LR
  Web[HTML / CSS / vanilla JS] --> API[Javalin REST API]
  Desktop[JavaFX + FXML] --> Service[PlannerService]
  API --> Service
  API --> Auth[Account and session auth]
  API --> Rewards[Boosters and badges]
  Service --> DAO[JdbcPlannerItemDao]
  DAO --> DB[(SQLite)]
  API --> NLP[NaturalLanguageParser]
  API --> IO[ExportService]
  Analytics[Analytics engines] --> API
```

Packages under `src/main/java/com/lumen`:

- `model`: shared `PlannerItem` hierarchy and contracts.
- `dao`: JDBC database bootstrap, generic `Dao<T>`, and SQLite implementation.
- `service`: validation, task operations, and first-run sample data.
- `exception`: validation, database, parsing, backup, and sync exception types.
- `io`: JSON/CSV export/import and ZIP backup/restore.
- `analytics`, `nlp`: local correlation/balance/sustainability and text capture engines.
- `api`: embedded HTTP routes and static web resources.
- `auth`: local account sessions and password hashing.
- `ui`: JavaFX application/controller plus FXML/CSS.
- `util`: Jackson date configuration, typed item JSON, app config, and file logger.

## Data model / schema

`schema.sql` creates a version table, accounts and sessions, password-reset challenges, owner-scoped `planner_items`, earned badges, booster-use history, and normalized `task_tags` rows. `planner_items` stores common identity, type, owner, timestamps, sync version, and a JSON payload containing type-specific fields. Existing version-1 databases are migrated by adding the nullable owner column; the first registered account adopts legacy rows. The current schema version is 3.

## Requirements and running

- Java 17 or newer (`java -version`).
- Internet access for the first Maven Wrapper invocation; Maven and project dependencies are cached afterward.
- Windows (one-click desktop): double-click `launch-lumen.cmd`. It starts the JavaFX sign-in launcher and embedded web server; keep its terminal open while using the browser at `http://localhost:7070`.
- Windows (desktop): `mvnw.cmd clean javafx:run`
- macOS/Linux: `sh ./mvnw clean javafx:run`.

The desktop app starts the embedded API at `http://localhost:7070` and opens a sign-in launcher. On first launch, `lumen.db` and a small sample dataset are created in the working directory. Create an account at `/signup.html`, then sign in at `/login.html`. To run only the web server:

```powershell
.\mvnw.cmd -q exec:java "-Dexec.mainClass=com.lumen.Main" "-Dexec.args=--server 7070"
```

Then open `http://localhost:7070` (landing page), `/signup.html` (create account), or `/login.html` (sign in). Use the “Forgot your password?” link or `/forgot-password.html` for email-code recovery. The planner dashboard is at `/app.html` and requires authentication. Dedicated signed-in pages are `/tasks.html`, `/schedule.html`, `/habits.html`, `/wellbeing.html`, `/journal.html`, `/finance.html`, `/meals.html`, `/goals.html`, `/insights.html`, and `/daily-log.html`. The daily log is the last navigation entry and supports date-by-date review.

Run the tests with `mvnw.cmd test`; package the app with `mvnw.cmd clean package`.

## REST API

All routes are served from the same origin at port `7070`. JSON uses ISO-8601 dates/times.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/health` | Service health |
| POST | `/api/auth/register` | Create a local account and start a session |
| POST | `/api/auth/login` | Sign in and start a session |
| GET | `/api/auth/session` | Read the current account |
| POST | `/api/auth/logout` | End the current session |
| POST | `/api/auth/request-password-reset` | Email a one-time password recovery code |
| POST | `/api/auth/reset-password` | Verify a recovery code and set a new password |
| GET | `/api/items` | Read all polymorphic planner items |
| POST | `/api/items` | Create a typed planner item (including budgets); overlapping events return 409 |
| POST | `/api/habits/{id}/check-in` | Check in a habit for today |
| GET | `/api/items` | Also powers the dashboard day/week/month unified timeline |
| GET | `/api/tasks` | List tasks |
| POST | `/api/tasks` | Create a task (`title`, optional `priority`, `dueDate`, `tags`, `subtasks`) |
| PATCH | `/api/tasks/{id}/complete` | Mark a task complete |
| DELETE | `/api/items/{id}` | Delete an item |
| POST | `/api/capture/preview` | Parse `{ "text": "..." }` without saving |
| POST | `/api/capture` | Parse and save a supported quick capture |
| POST | `/api/sync` | Merge an array of typed items; response includes applied count and conflict IDs |
| GET | `/api/analytics/correlation` | Sleep/mood insight with a minimum sample requirement |
| GET | `/api/analytics/balance` | Eight life-area scores and a gentle nudge |
| GET | `/api/analytics/pace` | Current sustainable-pace summary |
| GET | `/api/analytics/eco` | Current eco summary |
| GET | `/api/boosters` | List wellbeing boosters and today's usage |
| POST | `/api/boosters/{id}/use` | Record a booster |
| GET | `/api/badges` | Read earned badges and milestone progress |
| GET | `/api/export/json` | Download planner JSON |
| GET | `/api/export/csv` | Download planner CSV |
| GET | `/api/export/backup` | Download ZIP backup |

Unsupported capture text returns HTTP 422; invalid task input returns 400; missing task completion returns 404. Sync uses the later `updatedAt` value to resolve a conflict and returns IDs when the server copy is newer.

## OOP concepts in the code

- **Inheritance:** abstract `PlannerItem` carries IDs and sync metadata; `Task`, `Event`, `Habit`, `Goal`, `Note`, `Expense`, `HealthEntry`, and `Meal` extend it. `RecurringEvent` extends `Event`, and recursive `Subtask` nodes support unlimited nesting.
- **Interfaces / polymorphism:** `Reminder`, `Exportable`, `Trackable`, `Syncable`, and `Searchable` describe shared capabilities; `Dao<T>` is generic. The DAO returns `List<PlannerItem>` for a unified timeline. `Exportable` demonstrates a default method.
- **Checked and unchecked exceptions:** `ValidationException`, `ParseException`, `BackupException`, `DatabaseException`, and `SyncConflictException` separate expected user errors from persistence failures.
- **Other language features:** enums represent priority; records represent capture and analytics results; `Optional` represents reminders; streams and collections implement timeline, tags, trends, and analytics.

## Configuration and files

The app writes `lumen.db`, `logs/lumen.log`, `config.properties`, and scheduled ZIP backups in `backups/` in the current working directory. The backup scheduler creates its first archive after 24 hours and then once per day; reminders are polled every minute and surfaced in the desktop app. `AppConfig` supplies `theme`, `appearance`, and `port` defaults and creates the settings file on first launch. Export helpers accept destination paths; ZIP restore merges items into the current database by item ID. CSV import reads the common export columns and imports rows as tasks.

## Tests

Focused JUnit 5 tests cover SQLite persistence, task validation/completion, natural-language parsing, Pearson correlation edge cases, ZIP backup/restore, account isolation, session handling, and booster/badge APIs. Run `mvnw.cmd test`.

## License

MIT. See [LICENSE](LICENSE).
