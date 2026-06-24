# Personal Sous Chef

A full-stack **Personal Sous Chef** app: Flutter frontend + Spring Boot backend, with inventory, recipes, AI menu generation, and optional YOLO ingredient recognition.

---

## Project Structure

```
PersonalSousChef/
├── .github/workflows/      # GitHub Actions auto-deployment
│   └── deploy.yml         # Push to configured branch → build and deploy to AWS server
├── frontend-app/          # Flutter app (Android / iOS)
├── backend-calotter/      # Spring Boot backend (Java 17, JPA, PostgreSQL)
├── yolo-training/         # Optional: YOLO ingredient recognition training scripts
├── docker-compose.yml     # Root-level database (optional)
└── .env.example           # Environment variable template (copy to .env)
```

---

## Prerequisites

| Purpose | Requirements |
|---------|--------------|
| Backend | Java 17+, Maven 3.6+, Docker & Docker Compose |
| Frontend | Flutter 3.x, Dart 3.x |
| Optional AI | GEMINI_API_KEY or GROQ_API_KEY |

---

## Quick Start

### 1. Configure environment

**Backend & database** (required):

```bash
# Project root: used by docker-compose
cp .env.example .env
# Edit .env and set at minimum: POSTGRES_PASSWORD=your_database_password

# Backend app: used by Spring Boot
cp backend-calotter/calotter-start/.env.example backend-calotter/calotter-start/.env
# Edit .env and set: DB_PASSWORD, JWT_SECRET (match the password above or use your own)
```

**Optional** (AI menu / nutrition estimation): set `GEMINI_API_KEY` or `GROQ_API_KEY` in `backend-calotter/calotter-start/.env`.

### 2. Start database

```bash
cd backend-calotter
docker-compose up -d
```

Ensure `POSTGRES_PASSWORD` is set in `.env`; otherwise docker-compose will fail. Database: `localhost:5432`, database name `calotter`, user `postgres`.

### 3. Start backend

```bash
cd backend-calotter/calotter-start
mvn spring-boot:run
```

On first run, tables are created automatically and `data.sql` seeds standard libraries (allergens, ingredients, seasonings, cookware).  
Backend URL: **http://localhost:8080**.

### 4. Start frontend

```bash
cd frontend-app
flutter pub get
flutter run
```

**Physical device debugging**: update `serverIp` in `frontend-app/lib/config/api_config.dart` to your machine's LAN IP (use `10.0.2.2` for the Android emulator).

---

## Common Commands

| Action | Command |
|--------|---------|
| Rebuild database (wipe data) | `cd backend-calotter` → `docker-compose down -v` → `docker-compose up -d`, then run `mvn spring-boot:run` again |
| Build backend only | `cd backend-calotter` → `mvn clean install` (add `-DskipTests` if needed) |
| Frontend dependencies | `cd frontend-app` → `flutter pub get` |

---

## Environment Variables

**Root / backend-calotter docker-compose** (`.env`):

- `POSTGRES_USER`: database user (default `postgres`)
- `POSTGRES_PASSWORD`: **required**, database password

**backend-calotter/calotter-start** (`.env`):

- `DB_USERNAME` / `DB_PASSWORD`: PostgreSQL credentials (must match Docker settings)
- `JWT_SECRET`: **required**, JWT signing key (≥32 characters recommended)
- `GEMINI_API_KEY`, `GEMINI_PROJECT_ID`, `GROQ_API_KEY`: optional, for AI features

---

## Automatic Deployment (GitHub Actions)

Pushing to the configured branch triggers GitHub Actions to build the backend and deploy to the server.

**Trigger**: Push to branch **`main`** (edit `branches` in `.github/workflows/deploy.yml` to use a different branch).

### One-time setup

#### 1. Server requirements

- A Linux server reachable via SSH (e.g. AWS EC2).
- **Java 17** installed and `java -version` works.
- **PostgreSQL** installed, serving database `calotter` on `localhost:5432` with user `postgres` (or matching `--spring.datasource.*` in the workflow).
- Directory **`/opt/calotter`** exists and the deploy user has write access (for jar files and logs).
- Port **8080** is free (or the workflow will run `fuser -k 8080/tcp` to release it).

#### 2. Configure repository secrets

In the GitHub repo: **Settings → Secrets and variables → Actions → New repository secret**, add these secrets (names must match exactly):

| Secret name | Required | Description |
|-------------|----------|-------------|
| `SERVER_HOST` | ✅ | Server IP or hostname |
| `SERVER_USER` | ✅ | SSH username (e.g. `ubuntu`, `ec2-user`) |
| `SSH_PRIVATE_KEY` | ✅ | Full SSH private key content (for server login) |
| `DB_PASSWORD` | ✅ | PostgreSQL password for the `postgres` user on the server |
| `GEMINI_API_KEY` | Optional | Google Gemini API key (omit if not using AI) |
| `GEMINI_PROJECT_ID` | Optional | Gemini project ID |
| `GROQ_API_KEY` | Optional | Groq API key |

**SSH private key**: generate locally with `ssh-keygen -t ed25519 -C "github-deploy"`, add the public key to the server's `~/.ssh/authorized_keys`, and paste the full private key (including `-----BEGIN ... KEY-----`) into `SSH_PRIVATE_KEY`.

#### 3. What the workflow does

1. **Trigger**: push to the **`main`** branch.
2. On GitHub, run `mvn -B clean install -DskipTests` with JDK 17 (in the `backend-calotter` directory).
3. SSH to the server: clean `/opt/calotter/*.jar` and apt cache to free disk space.
4. SCP the built `calotter-start/target/*.jar` to `/opt/calotter` on the server.
5. SSH again: inject `DB_PASSWORD`, `GEMINI_*`, `GROQ_*`, etc., stop any process on port 8080, then start the app with `nohup java -jar <jar> ... > app.log 2>&1 &` under `/opt/calotter`.

After deployment, the app runs at `http://<SERVER_HOST>:8080`. Point the frontend or Nginx reverse proxy to that address.

### Change trigger branch

Edit **`.github/workflows/deploy.yml`**:

```yaml
on:
  push:
    branches:
      - main     # Change to another branch, e.g. master / release
```

Save and push to the default branch for the change to take effect.

### Adding JWT_SECRET to deployment

If production requires a dedicated JWT secret:

1. Add `JWT_SECRET` under GitHub **Secrets**.
2. Open `.github/workflows/deploy.yml`, add `JWT_SECRET` to the **Restart Application** step's `env` and `envs`, and include `export JWT_SECRET=$JWT_SECRET` in the `script` export list.
3. If the app reads JWT via `java -jar` with `--jwt.key=...`, add the corresponding argument to the `nohup java -jar` line.

---

## Optional Modules

- **yolo-training/**: ingredient image recognition model training (Python). See scripts and data notes in that directory.
- **Root docker-compose.yml**: if using root-level PostgreSQL (e.g. `souschef_db`), also set `POSTGRES_PASSWORD` in the root `.env`.

---

## Tech Stack

- **Frontend**: Flutter, Dart  
- **Backend**: Java 17, Spring Boot 3.2, Spring Data JPA, PostgreSQL 15, JWT, Spring AI / Groq  
- **DevOps**: Docker Compose (PostgreSQL)

---

*Personal Sous Chef*
