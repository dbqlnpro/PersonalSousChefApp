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

## Gemini Vision: Photos to Inventory

The app uses **Gemini** (`gemini-2.5-flash`) to turn unstructured photos into structured inventory rows: ingredient name, quantity, and unit. Names are constrained to the standard catalog (`ref_standard_ingredients`); units are corrected against each item’s allowed units; only catalog-backed rows are persisted.

### End-to-end flow

1. **Capture / upload** — `frontend-app/lib/features/add_item/pages/add_item_page.dart` (`_handleCloudRecognition` / Cloud Expert tab) picks an image and calls `CloudVisionService.identifyIngredients`.
2. **Vision + structured JSON** — `frontend-app/lib/services/ai/cloud_vision_service.dart`:
   - Sends the image as a Gemini `DataPart` plus a strict prompt.
   - Forces `responseMimeType: application/json`.
   - Injects the full standard name list (`standardIngredientNames` in `frontend-app/lib/core/config/ingredient_icon_config.dart`) and forbids invented names or unlisted synonyms except closest catalog matches.
   - Requires per-item `name`, `quantity` (number), and `unit`, with unit rules (liquids → `L`/`ml`, countable → `pcs`, bulk solids → `kg`/`g`).
   - Strips markdown fences and parses the JSON list into `Ingredient` objects (quantity defaults to `1.0` if missing).
3. **Review, map, and correct** — `frontend-app/lib/features/add_item/pages/review_ingredients_page.dart`:
   - Alias + singular/plural normalization (`_normalizeIngredientNameForLookup`) before catalog lookup.
   - Resolves `standardIngredientId` via `InventoryApiService.findStandardIngredientIdByName`.
   - Loads allowed units (`GET /api/inventory/standard-ingredients/{id}/allowed-units`) and rewrites illegal units to `primaryUnit` (or the first allowed unit).
   - `_saveIngredientsToDatabase` writes each row with name, quantity, unit, expiry, and `standardIngredientId`. Items that cannot be mapped to the catalog are skipped, not invented.
4. **Server-side gate** — `InventoryService.createIngredient` in `backend-calotter/.../inventory/service/InventoryService.java`:
   - Rejects missing `standardIngredientId`.
   - `UnitValidationService.validateUnit` checks the unit against `StandardIngredient` primary/secondary units before insert.

YOLO on-device recognition is a separate path; the Cloud Expert path above is the Gemini vision pipeline.

**Config:** frontend `ApiConfig.geminiApiKey`; backend catalog APIs under `/api/inventory/standard-ingredients`.

---

## Grounding Menus and Allergens (Anti-Hallucination)

Menu generation and allergen data are not free-form LLM text. Inputs are cleaned and **whitelisted against standard libraries**; Gemini is then bound to a **function-calling / structured-output schema**. Diet and allergy rules outrank “use leftover inventory.”

### 1. Data cleaning before the model runs

`AiMenuService.generateMenus` (`backend-calotter/.../cooking/service/AiMenuService.java`):

- Treats `allergies == null` as `[]` (no allergy).
- Maps `["none"]` to `[]`; strips the token `"none"` when mixed with real names.
- Does **not** merge `dietHabits` into `avoidIngredients` (hard diet vs soft avoid stay separate).
- Optionally fills inventory, cookware, and seasonings from the household so the model is not asked to invent kitchen state.

`DietaryStylesValidator` (`backend-calotter/.../user/service/DietaryStylesValidator.java`) strips empty values and Chinese characters from `DIET_HABITS` / `AVOID_INGREDIENT`, then lowercases remaining tokens.

### 2. Standard-library protocol (whitelist)

| Domain | Store | Enforcement |
|--------|--------|-------------|
| Allergens | `ref_standard_allergens` (`RefAllergen`) | `UserService.updateUserAllergies` rejects any name not in `findByNameIn`. `RecipeFilterValidationService` repeats the same check on menu filters. |
| Avoid ingredients | `ref_standard_ingredients` | Filter names must exist (`findFirstByNameIgnoreCase`). |
| Diet habits, cuisine, taste | `PreferenceStandardLibrary` | Invalid tokens throw `IllegalArgumentException`. |

`RecipeFilterValidationService.validate` runs **after** allergy cleaning and **before** the Gemini call. Invalid filters never reach the model.

### 3. Function-calling schema for menus

Default provider: Spring AI Gemini (`ai.api.mode: spring-ai-gemini`, `AiConfig`).

- `SpringAiGeminiMenuGenerationService` builds a compact context (`Urgent`/`Regular` inventory with amounts, `DishCount`, calories, time, difficulty, cookers, seasonings, `Allergies`, `DietHabits`, `Avoid`, cuisines, tastes).
- Empty cookware/seasoning lists are sent as explicit `NONE (...)` so the model cannot assume “no restriction.”
- System prompt: generate exactly 3 menus; **strictly honor Allergies / DietHabits / Avoid even if those items appear in urgent inventory**.
- Output is bound with Spring AI `ChatClient...entity(MenuGenerationFunction.class)` — a typed function schema in `MenuGenerationFunction.java` (`menus[]` → recipes with required `title`, servings, time, difficulty, category, nutrition, ingredients with `name`/`amountValue`/`amountUnit`, steps). Free-form prose is not accepted as the contract.

Model: `gemini-2.5-flash-lite` (`spring.ai.google.genai` in `application.yml`). Requires `GEMINI_API_KEY` (and `GEMINI_PROJECT_ID` as configured).

### 4. Pipeline summary

```
User / household profile
  → clean allergies ("none"/null) + DietaryStylesValidator
  → RecipeFilterValidationService (standard libraries)
  → SpringAiGeminiMenuGenerationService (schema-bound JSON)
  → MenuDTO list
```

Together, whitelist validation, input sanitization, and structured function output keep allergen and menu fields inside catalogs instead of unconstrained LLM text.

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
