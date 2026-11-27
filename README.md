# VayuKavach AI — Indian Urban Smog & Air Quality Assistant (Free-Cloud Ready)

**VayuKavach AI** is a production-ready, **zero-cost cloud deployable** air quality and respiratory shield built with **Java 21 (Spring Boot 3.4)** and **React 18 (TypeScript + Vite + Tailwind CSS)**. Designed for multi-generational Indian households across **Delhi (Anand Vihar)**, **Bengaluru (Silk Board / Kengeri)**, **Mumbai (BKC)**, **Kolkata (Ballygunge)**, and **Pune (Shivajinagar)**, it combines **CPCB NAQI** telemetry, **GRAP Stage I–IV** advisories, **DPDP Act** privacy protections, and **Gemini GenAI** (with 100% deterministic offline/keyless fallback).

---

## Key Architecture & Features

- **512 MB Free-Tier Container Ready**:
  - Multi-stage `Dockerfile` using `eclipse-temurin:21-jre-alpine` and low-footprint JVM flags (`-XX:+UseSerialGC -XX:MaxRAMPercentage=75.0 -Xss512k`).
  - **Dual Deployment Modes**: Unified single-service JAR (`mvn clean package -Pbundle-frontend` or `Dockerfile`) serving both React UI and `/api/**` from one URL, OR split frontend/backend deployment using `VITE_API_BASE_URL` and `ALLOWED_ORIGINS`.
- **Zero-Cost Database & Cache**:
  - **PostgreSQL (Neon / Supabase / Render)** via Flyway migrations (`V1__init.sql`, `V2__seed_demo.sql`) with automatic `DATABASE_URL` (`postgres://` / `postgresql://`) -> `jdbc:postgresql://` translation and **indexed bounding-box + Haversine SQL distance queries** (no `postgis` extension required).
  - **Caffeine In-Memory Cache** (5-min TTL) for ephemeral GPS movement vectors and per-IP GenAI rate limiting (zero paid Redis required).
  - Zero-config embedded **H2 (PostgreSQL compatibility mode)** fallback when `DATABASE_URL` is omitted locally.
- **DPDP Act Privacy by Design**:
  - **300m Grid Fuzzing**: Raw GPS coordinates are snapped to a ~300m grid (`GeoHashUtil`) before persisting `telemetry_logs`; exact vectors live in Caffeine RAM for max 5 minutes.
  - **AES-256-GCM Field-Level Encryption**: Sensitive family health conditions are encrypted at rest via `AesGcmAttributeConverter`.
  - **PII-Stripping `PromptSanitizer`**: Strips names, emails, phone numbers, and exact coordinates before calling Gemini AI.
  - **DPDP Privacy & Data Vault Modal**: Toggle location tracking, inspect the exact anonymized JSON sent to Gemini, export household JSON, or execute **1-Click Hard Delete ("Forget My Family Data")**.
- **Multi-Generational Accessibility**:
  - **3-Second Glanceability Hero Card**: Current CPCB AQI & Status Pill, Plain-Language Safety Verdict, and Next Safe Outdoor Window.
  - **Senior / Easy View Toggle**: Scales base font +25%, converts 12-hour forecast charts into **GO / WAIT / AVOID** badges, and supports **1-Tap Hindi/English (`EN | हिं`)** + **Web Speech API Read Aloud**.
- **Instant Zero-Login Demo Mode**:
  - Automatically loads the pre-seeded **Sharma Family (Demo)** household with live **Demo Simulator** triggers (*Simulate Moving into Smog Hotspot* + *Simulate 7 PM Inversion Spike*) pushing real-time alerts over **SSE (`/api/v1/stream/alerts`)**.

---

## Option A: Fastest Free Cloud Deployment (1 Unified Service)

Deploy both frontend and backend from a **single free URL** using Neon.tech Free Postgres + Render (or Koyeb / Railway / Fly.io).

### 1. Create a Free PostgreSQL Database on Neon.tech
1. Sign in to [neon.tech](https://neon.tech) and create a free project (e.g., region `Singapore` or `Mumbai`).
2. Copy the PostgreSQL connection string (`postgresql://user:password@ep-...neon.tech/neondb?sslmode=require`).

### 2. Deploy on Render (Free Tier Web Service)
1. Push this repository to GitHub.
2. In Render Dashboard -> **New +** -> **Web Service** (or **Blueprint** using the included `render.yaml`).
3. Set Runtime to **Docker** (uses root `./Dockerfile`, Plan: **Free**).
4. Configure these Environment Variables:

| Variable | Required | Value / Notes |
| --- | --- | --- |
| `DATABASE_URL` | **Yes (Prod)** | Your Neon/Supabase/Render `postgresql://...` URI |
| `APP_ENCRYPTION_KEY` | **Yes** | 32+ char secret for AES-256-GCM health record encryption |
| `JWT_SECRET` | **Yes** | 32+ char secret for JWT signing |
| `GEMINI_API_KEY` | Optional | Google AI Studio key; omit to run Smart Rule Simulator |
| `SPRING_PROFILES_ACTIVE` | Recommended | `prod` |
| `ALLOWED_ORIGINS` | Recommended | Your Render URL (e.g., `https://vayukavach-ai.onrender.com`) |

5. Set Health Check Path to `/api/v1/health` and deploy!
   *(Same `Dockerfile` deploys identically on **Koyeb**, **Railway**, or **Fly.io**.)*

---

## Option B: Split Stack Deployment (Vercel Frontend + Render Backend)

### 1. Backend on Render + Neon Postgres
- Deploy the backend using the steps in Option A (or build `/backend` directly with Java 21).
- Set `ALLOWED_ORIGINS=https://your-app.vercel.app`.

### 2. Frontend on Vercel (Free Hobby Tier)
1. Import the repo in Vercel and set **Root Directory** to `frontend`.
2. Framework Preset: **Vite** (`npm run build`, output `dist`).
3. Add Environment Variable:
   - `VITE_API_BASE_URL=https://your-render-backend.onrender.com`
4. Deploy.

---

## Local Quickstart

### Zero-Setup Local Run (H2 + Smart Rule Simulator)
1. **Backend**:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
2. **Frontend** (in a second terminal):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Open `http://localhost:5173`.

### Unified Production JAR Build (Bundles React into Spring Boot)
```bash
cd backend
mvn clean package -Pbundle-frontend
java -XX:+UseSerialGC -XX:MaxRAMPercentage=75.0 -Xss512k -jar target/vayukavach-backend-1.0.0.jar
```
Open `http://localhost:8080`.

### Docker Compose (Local Postgres + Unified Container)
```bash
cp .env.example .env
docker compose up --build
```

---

## 2-Minute Shareable Demo Walkthrough

1. **Open the Shared Link (Zero-Login Demo Mode)**: The **Sharma Family (Delhi — Anand Vihar)** loads immediately at AQI 386 (`Very Poor` / `GRAP Stage III`), showing the 3-second Hero Verdict and Next Safe Outdoor Window.
2. **Switch Cities & Personas**: Click **Bengaluru**, **Mumbai**, **Kolkata**, or **Pune** in the top bar, and toggle between **All**, **Kids**, **Office**, and **Seniors** to see persona-adapted guidance.
3. **Test Moving Interception (Use Case 1)**: Click **"Simulate Moving into Smog Hotspot"** in the floating bottom pill -> triggers `POST /api/v1/telemetry/evaluate` -> fires a real-time **SSE Alert** and highlights the **Green Corridor vs. Polluted Highway** on the Leaflet map.
4. **Test 7 PM Inversion Spike (Use Case 2)**: Click **"Simulate 7 PM Inversion Spike"** -> pre-emptively pushes indoor protection remedies (*damp cloth draft-stoppers, wet-mopping, tadka exhaust*).
5. **Track Impact & Accessibility (Use Case 3)**: Click **"Done ✓"** on a remedy card to watch **PM2.5 Exposure Saved (µg)** and **CO2 Saved** update, tap **😊/😐/😷** wellness check-in, and toggle **Senior View** + **हिं | EN** + **Listen** for Hindi voice readout.
6. **Verify DPDP Privacy**: Click **DPDP Vault** in the header to inspect the exact anonymized JSON sent to Gemini, export household JSON, or test **Forget My Family Data** (with 1-click **Restore Sharma Demo Family**).
