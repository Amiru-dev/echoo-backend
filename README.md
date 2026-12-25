# Echoo — Backend

REST + WebSocket backend for the **Echoo** mobile chat application, written in Java 8 and deployed on GlassFish 5.1 with Hibernate and MySQL.

> **Echoo has two repositories — you need both to run the app**
>
> | Repository | What it is |
> | --- | --- |
> | [echoo-react-native-app](https://github.com/Amiru-dev/echoo-react-native-app) | Mobile client (React Native + Expo, TypeScript) |
> | **echoo-backend** (this repo) | Backend REST + WebSocket API (Java, GlassFish, Hibernate, MySQL) |
>
> **Run order:** set up and start this backend first, then point the mobile app's `.env` at it (see [Connect the mobile app](#connect-the-mobile-app)).

## How the two repos fit together

```text
┌──────────────────────────────┐
│ echoo-react-native-app       │
│ (Expo / React Native / TS)   │
└──────────────┬───────────────┘
               │  REST  /Echoo/UserController, /AuthController, /ProfileController  (HTTPS)
               │  WS    /Echoo/chat?userId=<id>                                      (WSS)
               ▼
┌──────────────────────────────┐        JDBC         ┌────────────────────────────┐
│ echoo-backend (this repo)    │ ──────────────────▶ │ MySQL 8 — database `echoo` │
│ GlassFish 5.1 + Hibernate    │                     │ user, chat, friend_list    │
└──────────────────────────────┘                     └────────────────────────────┘
```

- The **mobile app** sends REST requests for sign-up, sign-in and profile photo upload, then keeps a WebSocket open for chat list, chat history, contacts and real-time messages.
- **This repo** stores everything in MySQL, keeps track of online WebSocket sessions, and returns JSON messages that the mobile app renders.
- This repo does **not** contain the mobile UI; the mobile repo does **not** contain the server code.

## Features

- Phone-number sign-up and sign-in (demo-level — see [Security notes](#security-notes))
- Profile photo upload (`web/profile-images/<userId>/profile1.png`)
- Contacts: add a contact by phone number, list contacts with profile image URLs and online/offline presence
- Real-time one-to-one messaging over WebSocket, persisted in MySQL
- Chat list summaries (last message, timestamp, unread count)
- Presence tracking (`ONLINE` / `OFFLINE`) and message status (`SENT` → `DELIVERED` → `READ`)
- JSON responses with Gson; Hibernate ORM 4.3 with c3p0 connection pool

## Tech stack

| Layer | Technology |
| --- | --- |
| Language / target | Java 8 (`javac.source=1.8`, `javac.target=1.8`) |
| Web / WebSocket | Servlet API + Java WebSocket API (`@WebServlet`, `@ServerEndpoint`) |
| Build / IDE | NetBeans Ant web project (`build.xml`, `nbproject/`) |
| Application server | GlassFish Server 5.1 (Java EE 8) |
| Persistence | Hibernate ORM 4.3.1 (c3p0, Ehcache), MySQL Connector/J 8.4.0 |
| Database | MySQL 8 (`utf8mb4`), database name `echoo` |
| JSON | Gson 2.12.1 |

## Prerequisites

- **JDK 8** (the project targets Java 8)
- **NetBeans IDE** (tested with NetBeans 20; the project is a NetBeans Ant web project)
- **GlassFish Server 5.1** registered in NetBeans (Java EE 8)
- **MySQL Server 8.x** running on `localhost:3306`
- **Git**
- Optional: an HTTPS tunnel such as [ngrok](https://ngrok.com/) (`ngrok http 8080`) — needed for the mobile app on a phone/Expo Go, because the app connects with `wss://` and REST over `https://`

## Project structure

```text
.
├── build.xml                    NetBeans Ant build script
├── nbproject/                   NetBeans project metadata (private/ is git-ignored)
├── db/
│   └── schema.sql               Database schema (structure only, no data)
├── lib/                         Bundled JAR dependencies (Hibernate, MySQL driver, Gson, ...)
├── src/
│   ├── conf/                    persistence.xml, MANIFEST.MF
│   └── java/
│       ├── controller/          REST servlets: AuthController, UserController, ProfileController
│       ├── socket/              WebSocket endpoint & services: ChatEndPoint, ChatService,
│       │                        UserService, ProfileService, ChatSummary
│       ├── entity/              Hibernate entities: User, Chat, FriendList, Status, BaseEntity
│       ├── dto/                 UserDTO (WebSocket payloads)
│       ├── util/                HibernateUtil (SessionFactory) + EnvLoader (.env reader)
│       └── hibernate.cfg.xml    Hibernate config (credentials are NOT stored here)
├── web/                         Web root (WEB-INF/glassfish-web.xml, index.html, runtime uploads)
├── .env.example                 Template for local database credentials
└── README.md
```

## Quick start

```bash
# 1. Clone
git clone https://github.com/Amiru-dev/echoo-backend.git
cd echoo-backend

# 2. Create the database (schema only, no data)
mysql -u root -p < db/schema.sql

# 3. Create your local environment file and fill in your MySQL credentials
cp .env.example .env      # Windows: copy .env.example .env

# 4. Open the project in NetBeans and press Run (F6).
#    It deploys to GlassFish at http://localhost:8080/Echoo

# 5. For the phone app, expose the backend over HTTPS:
ngrok http 8080
```

Then open the [mobile repository](https://github.com/Amiru-dev/echoo-react-native-app) and follow [Connect the mobile app](#connect-the-mobile-app) below.

## Getting started

### 1. Clone the repository

```bash
git clone https://github.com/Amiru-dev/echoo-backend.git
cd echoo-backend
```

### 2. Create the MySQL database

The schema lives in [`db/schema.sql`](db/schema.sql). It creates the `echoo` database and the three tables the app needs (`user`, `chat`, `friend_list`). It contains **structure only** — no sample users or messages.

```bash
mysql -u root -p < db/schema.sql
```

- **Windows PowerShell** does not support `<` redirection; run it from Command Prompt (`cmd`), or open `db/schema.sql` in MySQL Workbench and execute it.
- Hibernate's automatic DDL (`hibernate.hbm2ddl.auto`) is intentionally commented out in `hibernate.cfg.xml`; create the tables with the script above.
- If you already have an `echoo` database, you can drop it first or skip this step — the script uses `CREATE TABLE IF NOT EXISTS`.

### 3. Configure `.env`

Database credentials are **not** stored in this repository. Copy the template and edit it:

```bash
# macOS / Linux
cp .env.example .env

# Windows
copy .env.example .env
```

`.env` (project root, next to `build.xml`):

```dotenv
DB_URL=jdbc:mysql://localhost:3306/echoo?useSSL=false&allowPublicKeyRetrieval=true
DB_USERNAME=root
DB_PASSWORD=your-mysql-password
```

| Variable | Required | Default if omitted | Notes |
| --- | --- | --- | --- |
| `DB_URL` | No | `jdbc:mysql://localhost:3306/echoo?useSSL=false&allowPublicKeyRetrieval=true` (from `hibernate.cfg.xml`) | JDBC URL of the database |
| `DB_USERNAME` | No | `root` (from `hibernate.cfg.xml`) | MySQL user |
| `DB_PASSWORD` | **Yes** | — | MySQL password; startup fails with a clear error if missing |

How the `.env` file is loaded (`src/java/util/EnvLoader.java`):

1. `-Dechoo.env.file=<path>` JVM property or `ECHOO_ENV_FILE` environment variable (explicit path override)
2. `.env` in the compiled classes' ancestors — in NetBeans this is `build/web/WEB-INF/classes` → project root, so the server finds the project-root `.env` even when its working directory is elsewhere
3. `.env` in the current working directory or its parents
4. `.env` on the classpath

Values are injected into Hibernate by `src/java/util/HibernateUtil.java`. `.env` itself takes precedence; `DB_PASSWORD` / `DB_USERNAME` / `DB_URL` from the OS environment or JVM system properties (`-Ddb.password`, `-Ddb.username`, `-Ddb.url`) are only a fallback.

> **Important:** `.env` is listed in `.gitignore` and must never be committed. Only `.env.example` (placeholders) belongs in git.

### 4. Open and run in NetBeans

1. **Register GlassFish 5.1** (once): **Tools → Servers → Add Server… → GlassFish Server**, point it to your GlassFish installation and the `domain1` domain.
2. **Open the project**: **File → Open Project…** and select the cloned `echoo-backend` folder (it contains `build.xml`).
3. **Run**: press **F6** (or right-click the project → **Run**). NetBeans compiles the sources, copies them and `lib/*.jar` into `build/web`, and directory-deploys `build/web` to GlassFish at context root `/Echoo`.
4. The server starts on the default GlassFish ports: `8080` (HTTP), `8181` (HTTPS) and `4848` (admin console).

Check that the backend is up and can reach MySQL:

```bash
curl -X POST "http://localhost:8080/Echoo/AuthController" \
  -d "countryCode=%2B94" \
  -d "contactNo=0000000000"
```

Expected response (proves the servlet, Hibernate and MySQL are working):

```json
{"status":false,"message":"No account found with this phone number. Please sign up first."}
```

If you see `Server error occurred. Please try again.` or a `Database password is not configured` message, check the [Troubleshooting](#troubleshooting) table.

## Connect the mobile app

The mobile app lives in a separate repository: **[Amiru-dev/echoo-react-native-app](https://github.com/Amiru-dev/echoo-react-native-app)**. It expects:

- REST base URL → `${EXPO_PUBLIC_APP_URL}/Echoo/...` (an `https://` origin, no trailing slash)
- WebSocket → `wss://${EXPO_PUBLIC_WS_URL}/Echoo/chat?userId=<id>` (host **without** scheme)

Because the app's WebSocket code uses `wss://`, a plain `http://localhost:8080` backend is not enough for a phone/Expo Go. Put an HTTPS tunnel (or TLS reverse proxy) in front of GlassFish:

```bash
ngrok http 8080
```

Copy the `https://<something>.ngrok-free.app` address from ngrok, then in the mobile repo create its `.env` (from `.env.example`):

```dotenv
EXPO_PUBLIC_APP_URL=https://<something>.ngrok-free.app
EXPO_PUBLIC_WS_URL=<something>.ngrok-free.app
```

- Put the tunnel host in **both** variables — `EXPO_PUBLIC_APP_URL` with `https://` and no trailing slash, `EXPO_PUBLIC_WS_URL` without a scheme.
- Free ngrok URLs change every time the tunnel restarts. When it changes, update the mobile `.env` and restart the Expo dev server (`npx expo start -c`).
- Then, in the mobile repo: `npm install` and `npm start` (press `a` for Android, `i` for iOS, `w` for web, or scan the QR code with Expo Go).
- For same-machine/simulator testing, REST also works against `http://localhost:8080/Echoo` (Android emulator: `http://10.0.2.2:8080/Echoo`), but the current app's WebSocket still requires `wss://` — use the tunnel for the full chat flow.
- **Profile image URLs:** `src/java/socket/ChatService.java` contains `public static final String URL = "https://…ngrok-free.app"`, which is used to build the profile-image links sent over WebSocket. The checked-in value points to a development tunnel — replace it with your own public origin (e.g. `https://<something>.ngrok-free.app`, no trailing slash, no `/Echoo`), then rebuild/redeploy so contact and chat avatars resolve to your server.

The full mobile setup (Node.js, Expo Go, scripts, env vars) is documented in the mobile repository's README.

## Configuration reference

| File | Purpose |
| --- | --- |
| `.env` (git-ignored) | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` — loaded at startup by `EnvLoader` |
| `.env.example` | Committed template with placeholder values |
| `src/java/hibernate.cfg.xml` | Hibernate driver, default URL/username, MySQL dialect, `show_sql`, entity mappings. No credentials here. |
| `src/java/util/HibernateUtil.java` | Builds the `SessionFactory`, injects `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` from `.env` |
| `src/java/socket/ChatService.java` | WebSocket session registry + public base URL (`ChatService.URL`) for profile-image links |

`.env` is read once when `HibernateUtil` initializes (on the first request or WebSocket connection), so after changing it, redeploy/restart the application.

## Database schema

Full DDL: [`db/schema.sql`](db/schema.sql). Summary:

| Table | Purpose | Main columns |
| --- | --- | --- |
| `user` | Accounts | `id`, `first_name`, `last_name`, `country_code`, `contact_no` (unique), `status`, `created_at`, `updated_at` |
| `chat` | Messages | `id`, `from_user` → `user.id`, `to_user` → `user.id`, `message`, `files`, `status`, `created_at`, `updated_at` |
| `friend_list` | Per-user contacts | `id`, `user_id` → `user.id`, `friend_id` → `user.id`, `user_status`, `display_name` |

- Status values (`entity.Status`): `ACTIVE`, `BLOCKED`, `DELIVERED`, `READ`, `SENT`, `DELETED`, `ONLINE`, `OFFLINE`.
- Message lifecycle: a new message is `SENT`; when the recipient connects over WebSocket their pending messages become `DELIVERED`; when the recipient requests the chat history they become `READ`.
- Uploaded profile photos are runtime data stored under `web/profile-images/<userId>/profile1.png` and served at `/Echoo/profile-images/<userId>/profile1.png`. `web/profile-images/` is git-ignored.

## API reference

Base URL (local): `http://localhost:8080/Echoo` — context root `/Echoo` (from the deployed `Echoo` web module). Through ngrok: `https://<tunnel-host>/Echoo`.

### REST endpoints

| Method & path | Request format | Fields | Response |
| --- | --- | --- | --- |
| `POST /UserController` | `multipart/form-data` | `firstName`, `lastName`, `countryCode`, `contactNo`, `profileImage` (file) | `{ "status": true, "userId": <id>, "user": { … } }`, or `{ "status": false, "message": "…" }` (e.g. `This contact number already exists!`) |
| `POST /AuthController` | `application/x-www-form-urlencoded` | `countryCode`, `contactNo` | `{ "status": true, "userId": <id>, "message": "Sign in successful", "user": { id, firstName, lastName, countryCode, contactNo, status } }`, or `{ "status": false, "message": "No account found with this phone number. Please sign up first." }` |
| `POST /ProfileController` | `multipart/form-data` | `userId`, `profileImage` (file) | `{ "status": true, "message": "Profile image update successfully" }`, or `{ "status": false, "message": "…" }` |

All responses are JSON (`application/json`). There is no sign-up password: `AuthController` finds a user by `countryCode` + `contactNo`.

### WebSocket

```text
ws://localhost:8080/Echoo/chat?userId=<userId>          (direct, local)
wss://<tunnel-host>/Echoo/chat?userId=<userId>          (through ngrok / TLS proxy)
```

The connection identifies the user only by the `userId` query parameter. On open the backend registers the session, marks the user `ONLINE` and changes pending incoming messages to `DELIVERED`; on close/error it marks the user `OFFLINE`.

Messages are JSON objects with a `type` field (and `payload` or extra fields):

**Client → server**

| `type` | Extra fields | Effect |
| --- | --- | --- |
| `PING` | — | Replies `PONG` to the same user |
| `get_chat_list` | — | Sends `friend_list` (chat summaries with unread counts) |
| `get_single_chat` | `friendId` | Sends `single_chat` (message history) and `friend_list`; marks incoming `DELIVERED` messages as `READ` |
| `send_message` | `toUserId`, `message` | Saves the message, sends `new_message` to both users and refreshed `friend_list` to both |
| `get_friend_data` | `friendId` | Sends `friend_data` (that user's record) |
| `get_all_users` | — | Sends `all_users` (the caller's contacts with profile-image URLs and status) |
| `save_new_contact` | `user: { firstName, lastName, countryCode, contactNo }` | Adds/updates the contact, sends `new_contact_response_text` and `all_users` |
| `set_user_profile` | — | Sends `user_profile` (the caller's own profile data) |
| `send_chat` | `fromId`, `toId`, `message` | Alternate send path: persists a chat and broadcasts `{ "type": "chat", "payload": <Chat> }` plus `friend_list` to both users |

**Server → client**

| `type` | Payload |
| --- | --- |
| `PONG` | — |
| `friend_list` | Array of chat summaries: friend id, name, last message, timestamp, unread count, profile image URL |
| `single_chat` | Array of chat messages between the two users (newest first) |
| `new_message` | The saved `Chat` object |
| `chat` | The saved `Chat` object (from `send_chat`) |
| `friend_data` | The friend's `User` object |
| `all_users` | Array of contacts (`UserDTO`) |
| `user_profile` | The caller's `UserDTO` |
| `new_contact_response_text` | `{ responseStatus, message }` |

`createdAt` / `updatedAt` values inside payloads are serialized as `yyyy-MM-dd'T'HH:mm:ss`.

## Troubleshooting

| Symptom | Cause / fix |
| --- | --- |
| `Database password is not configured…` on first request | `.env` is missing, is not in the project root, or has no `DB_PASSWORD`. Copy `.env.example` → `.env` and set the password, then redeploy. |
| `Access denied for user '…'@'localhost'` or `Communications link failure` | Wrong `DB_USERNAME` / `DB_PASSWORD` in `.env`, or MySQL is not running on `localhost:3306`. |
| `Unknown database 'echoo'` or `Table 'echoo.user' doesn't exist` | Import the schema: `mysql -u root -p < db/schema.sql`. |
| Build fails with missing `lib/*.jar` classes | Make sure the `lib/` folder from the repo is present (the JARs are bundled in git); then run **Clean and Build**. |
| Port `8080`, `8181` or `4848` already in use | Stop the conflicting process, stop another GlassFish domain, or change the GlassFish listener/admin ports. |
| Mobile app cannot reach the backend / WebSocket disconnects | Start `ngrok http 8080`, put the tunnel host in the mobile `.env` (`EXPO_PUBLIC_APP_URL=https://<host>` and `EXPO_PUBLIC_WS_URL=<host>`), restart Expo with `npx expo start -c`. Remember the tunnel must stay running and its free URL changes on restart. |
| Phone shows no profile images / images point to another host | Change `ChatService.URL` in `src/java/socket/ChatService.java` to your own public origin (no `/Echoo`), rebuild and redeploy. |
| Profile image upload succeeds but image does not show | Uploads are written to `web/profile-images/<userId>/profile1.png` (NetBeans directory deployment from `build/web`). Make sure you run the project through NetBeans so `web/` and `build/web/` stay in sync, and do not deploy only a standalone WAR from another directory. |

## Security notes

This backend is **demo-level** and not hardened for production:

- Sign-in identifies users by phone number only. There is no password, OTP or session token, and the WebSocket accepts any `userId`. There is no server-side authorization.
- Do not expose it to the public internet with real user data without adding proper authentication (e.g. OTP/password + token verification), HTTPS everywhere, input validation and rate limiting.
- Phone numbers and chat messages are personal data. Protect your MySQL database and never commit database dumps containing real data — `.gitignore` excludes `*.sql` except the empty schema `db/schema.sql`. Removing a file in a later commit does not remove it from git history.
- `.env` is git-ignored; never commit real credentials. If a secret is ever committed, rotate it immediately and remove it from the entire git history (force-pushing is not enough on GitHub — delete/recreate the repository or ask GitHub Support to purge cached commits).
- Runtime uploads under `web/profile-images/` are not part of the repository.

## Related repository

- Mobile client: **[Amiru-dev/echoo-react-native-app](https://github.com/Amiru-dev/echoo-react-native-app)** — React Native + Expo app, environment variables, and the client-side API contract.
