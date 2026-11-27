# VayuKavach AI — Indian Urban Smog & Air Quality Assistant (Free-Cloud Ready)

**VayuKavach AI** is a production-ready, **zero-cost cloud deployable** air quality and respiratory protection platform built with **Java 21 (Spring Boot 3.4.2)** and **React 18 (TypeScript + Vite + Tailwind CSS)**. Designed for multi-generational Indian households, it combines **CPCB NAQI** telemetry, **GRAP Stage I–IV** advisories, live GPS & location search, **DPDP Act** privacy protections, **Family Mode** per-member UI persistence, and **Gemini GenAI** (with 100% deterministic keyless fallback).

---

## Tech Stack

| Layer | Technologies Used |
| --- | --- |
| **Backend** | Java 21, Spring Boot 3.4.2 (Web, Data JPA, Validation, Cache, Security, Server-Sent Events), Maven |
| **Frontend** | React 18, TypeScript, Vite 6, Tailwind CSS, Lucide Icons, Leaflet, Web Speech API (`en/hi/kn/ta/mr/bn-IN`) |
| **Database & Migrations** | PostgreSQL (Neon Free Tier), H2 (PostgreSQL-mode zero-config local fallback), Flyway (`V1`–`V4`), HikariCP |
| **Caching & Spatial** | Caffeine In-Memory Cache (5-min TTL ephemeral GPS vectors, weather, rate limits), Pure-SQL Haversine + Bounding-Box (no PostGIS) |
| **GenAI & Weather/Map APIs** | Google Gemini API (`gemini-2.5-flash` structured JSON) + `IndianSmogRuleEngine`, Open-Meteo (Weather & Geocoding), OpenStreetMap & Esri Dark Gray |
| **Security & DPDP Privacy** | Stateless JWT (`jjwt`), BCrypt, AES-256-GCM field encryption, PII-stripping `PromptSanitizer`, CSP & Permissions-Policy headers |
| **Testing** | JUnit 5, Spring Boot Test / MockMvc, Spring Security Test (14 unit, integration & penetration security tests) |
| **Cloud & DevOps** | Multi-stage Docker (`node:22-alpine`, `maven:3.9-eclipse-temurin-21-alpine`, `eclipse-temurin:21-jre-alpine`), Render (`render.yaml`), Docker Compose |

---

## 1. Chosen Vertical
- **Vertical:** **ClimateTech, Public Health & Civic Resilience (India Urban Air Quality)**
- **Target Audience:** Multi-generational Indian households (children, daily office commuters, and senior citizens with respiratory sensitivities) navigating winter smog across Indian metros (**Delhi-NCR**, **Bengaluru**, **Mumbai**, **Kolkata**, **Pune**, and any searched location).

---

## 2. Approach & Core Logic

1. **Strict Indian CPCB NAQI & CAQM GRAP Engine (`CpcbAqiCalculator`):**
   - Evaluates air quality strictly on India's **CPCB 0–500 scale**: `0–50` Good, `51–100` Satisfactory, `101–200` Moderately Polluted, `201–300` Poor, `301–400` Very Poor, and `401–500` Severe, with official CPCB breakpoint interpolation for `PM2.5` & `PM10` (`µg/m³` for particulates/gases, `mg/m³` for `CO`, and IMD metric weather in `°C`, `%`, `km/h`, `km`, `IST`).
   - Automatically triggers **CAQM GRAP Stages I–IV** (`201–300` Stage I, `301–400` Stage II, `401–450` Stage III, `>450` Stage IV) and computes a 12-hour thermal-inversion curve (solar mixing midday vs. morning/evening boundary-layer trapping) to identify the **Next Safe Outdoor Window**.
2. **Geospatial Interception & Pure-SQL Spatial Queries (`GeoHashUtil` + `AqiHotspotRepository`):**
   - **No PostGIS required:** Uses an indexed bounding-box pre-filter (`lat BETWEEN ... AND lon BETWEEN ...`) combined with pure SQL Haversine trigonometry (`6371.0 * ACOS(LEAST(1.0, GREATEST(-1.0, ...)))`) compatible with Neon/Render PostgreSQL and H2.
   - **Use Case 1 (Moving User):** Evaluates speed/heading (`POST /api/v1/telemetry/evaluate`), detects `>250 AQI` hotspots within a forward cone/1.8 km, recommends a buffered Green Corridor, and pushes a real-time **SSE alert** (`/api/v1/stream/alerts`).
   - **Use Case 2 (Static Predictive Spike):** Projects 1–4 hour evening inversion spikes and pre-emptively pushes indoor protection checklists before indoor AQI degrades.
   - **Use Case 3 (Adaptive Action & Impact Tracking):** Marking actions `COMPLETED` (`PATCH /api/v1/actions/{id}/status`) recalculates **PM2.5 Avoided (µg)** and **CO2 Saved (kg)**, while `😐` / `😷` wellness check-ins (`POST /api/v1/wellness/checkin`) adapt future recommendations.
3. **Privacy-First GenAI Pipeline (`PromptSanitizer` + `GeminiGenAiService`):**
   - Strips PII (names, emails, phones, raw coordinates) before calling **Gemini (`gemini-2.5-flash`)** with structured JSON output (`responseMimeType: "application/json"`).
   - If `GEMINI_API_KEY` is absent or rate-limited, seamlessly falls back to `IndianSmogRuleEngine` + frontend `i18n.ts` covering **6 Indian languages (`English`, `Hindi`, `Kannada`, `Tamil`, `Marathi`, `Bengali`)** with practical remedies (wet-mopping, damp-cloth door draft-stoppers, kitchen exhaust during tadka, steam/saline rinse, N95 fit checks, AC Metro switches).
4. **Live Weather, Location Search & 7-Day/3-Day Forecasting (`LocationWeatherService`):**
   - Defaults to browser GPS (snapped to a ~300m DPDP grid) and supports global/Indian search via keyless **Open-Meteo Geocoding & Weather APIs** (cached 5 minutes in Caffeine) with seasonal Indian fallback.
   - Computes a **7-Day History** breakdown and **3-Day Future Outlook** with proactive multilingual recommendations.
5. **Family Mode Per-Member State (`FamilyMemberController` + `V3__family_ui_state.sql`):**
   - Households can add/remove members with AES-256-GCM encrypted health sensitivities; each member stores their own UI layout & state (`seniorMode`, `lang` across `en`/`hi`/`kn`/`ta`/`mr`/`bn`, `activeTab`, `commuteKm`, `compactMap`, `preferredCity`) in PostgreSQL (`ui_preferences_json`) and `localStorage`, plus Web Speech API voice readout (`*-IN`).

---

## 3. How the Solution Works (Architecture Flow)

```text
React 18 UI (TypeScript + Tailwind + Leaflet OSM)
   ├── Auto GPS / Location Search / Glossy Weather Header
   ├── 3-Zone Live Shield  <──SSE──  /api/v1/stream/alerts
   ├── 7-Day History & 3-Day Outlook Tab
   ├── Family Mode (Per-Member Layout & AES-256 Health Profiles)
   └── DPDP Privacy Vault (Prompt Inspector, JSON Export, Forget Me)
            │
            ▼  REST + Stateless JWT + Per-IP Rate Limiter
Spring Boot 3.4.2 (Java 21, 512 MB Container Optimized)
   ├── Caffeine RAM Cache (5-min Ephemeral GPS Vectors, Weather, Rate Limits)
   ├── PromptSanitizer ──► Gemini 2.5 Flash (or IndianSmogRuleEngine fallback)
   └── JPA + Flyway (V1–V4) ──► Neon PostgreSQL (or H2 PostgreSQL-mode locally)
```

---

## 4. Assumptions Made

- **Keyless Operation by Default:** If `GEMINI_API_KEY` or `WAQI_API_KEY` are not supplied, the system uses curated CPCB station baselines and deterministic Indian smog simulation rules so reviewers never encounter blank screens or crashes.
- **Location Privacy Granularity:** Raw GPS coordinates are never stored in PostgreSQL; snapping to a ~300m grid (`~0.0027°`) provides sufficient hyperlocal accuracy for neighborhood smog interception while preventing exact home-address tracking.
- **Historical & Weather Baselines:** Live weather and location search use keyless **Open-Meteo** APIs with 5-minute Caffeine caching and deterministic Indian seasonal fallbacks when offline; the 7-day history combines current station dynamics with household exposure logs for immediate demo clarity.
- **Single-Container Free Tier Budget:** Production JVM flags target **512 MB RAM** containers (`-XX:MaxRAMPercentage=55.0 -XX:MaxMetaspaceSize=128m`), using Caffeine in-memory cache instead of an external Redis instance.
- **Browser Capabilities:** Voice readout uses the browser's native **Web Speech API** (`en-IN` / `hi-IN` / `kn-IN` / `ta-IN` / `mr-IN` / `bn-IN`); geolocation defaults cleanly to curated city presets if the user declines browser GPS permission.

---

## 5. Alignment with Evaluation Focus Areas

| Focus Area | Implementation in VayuKavach AI |
| --- | --- |
| **Code Quality** | Clean layered architecture (`controller` -> `service` -> `repository` -> `domain`/`dto`/`security`), strict TypeScript types (`frontend/src/types.ts`), centralized `GlobalExceptionHandler` (no leaked stack traces), and Flyway versioned migrations (`V1`–`V4`). |
| **Security** | **AES-256-GCM** field encryption (`AesGcmAttributeConverter`), PII-stripping `PromptSanitizer`, stateless **JWT** + BCrypt, `Content-Security-Policy` + `Permissions-Policy` headers, DOM-safe Leaflet popups (`textContent` preventing Stored XSS), per-IP Caffeine rate limiting (`429`), strict `401` post-deletion JWT rejection, and DPDP 1-click **Forget My Family Data**. |
| **Efficiency** | Multi-stage Alpine `Dockerfile` tuned for 512 MB RAM (~63–71 MB idle JVM heap), Hikari pool capped at 5 connections, Caffeine 5-minute TTL caches eliminating Redis, indexed bounding-box Haversine queries eliminating PostGIS, and Google Maven Central CDN mirror for fast builds. |
| **Testing** | **14/14 automated JUnit 5 tests** across `VayuKavachSecurityAndDomainTests` (5), `VayuKavachIntegrationTests` (4), and `VayuKavachPenetrationSecurityTests` (5: CSP headers, cross-household IDOR, forgotten-JWT `401`, XSS stripping, `429` brute-force throttling), plus `tsc && vite build`. |
| **Accessibility** | 3-second glanceability Hero card, `44px–48px` touch targets, **Senior / Easy View** (`+25%` root font scaling + **GO / WAIT / AVOID** badges), **6-Language Indian Localization (`English`, `हिन्दी`, `ಕನ್ನಡ`, `தமிழ்`, `मराठी`, `বাংলা`)**, **Web Speech API Read Aloud** (`en-IN`, `hi-IN`, `kn-IN`, `ta-IN`, `mr-IN`, `bn-IN`), and per-member saved UI state. |
| **Problem Alignment** | Built specifically for Indian urban winter smog (CPCB NAQI, GRAP Stages I–IV, thermal inversion, tadka/wet-mopping/damp-cloth/AC Metro remedies, multi-generational family profiles, and zero-login demo mode). |

---

## 6. Deployment Guide (Zero-Cost Cloud)

### Option A: Fastest Single-Service Deploy (Neon.tech Free Postgres + Render Free Web Service)
1. **Neon.tech:** Create a free PostgreSQL project (region **Singapore** `ap-southeast-1`) and copy the `postgresql://...?sslmode=require` connection string.
2. **Render.com:** Click **New + → Blueprint**, connect this repo (reads `render.yaml` with `region: singapore`, `plan: free`, `healthCheckPath: /api/v1/health`).
3. **Environment Variables:**

| Variable | Required | Notes |
| --- | --- | --- |
| `DATABASE_URL` | **Yes (Prod)** | Neon/Supabase/Render `postgresql://...` URI (`channel_binding` auto-sanitized) |
| `APP_ENCRYPTION_KEY` | **Yes** | Auto-generated by `render.yaml` (`generateValue: true`) |
| `JWT_SECRET` | **Yes** | Auto-generated by `render.yaml` (`generateValue: true`) |
| `GEMINI_API_KEY` | Optional | Google AI Studio key (`GOOGLE_API_KEY` also supported); omit for Smart Rule Simulator |
| `ALLOWED_ORIGINS` | Recommended | Set to your deployed Render URL (e.g., `https://vayukavach-ai.onrender.com`) |

*(Keep-alive tip: schedule a free 10-minute `GET` ping to `/api/v1/health` via `cron-job.org` or UptimeRobot so Render's free tier stays warm for reviewers.)*

### Option B: Split Stack (Vercel Frontend + Render Backend)
- Deploy `/backend` on Render (`ALLOWED_ORIGINS=https://your-app.vercel.app`) and `/frontend` on Vercel (`Root Directory: frontend`, `VITE_API_BASE_URL=https://your-render-backend.onrender.com`).

---

## 7. Local Quickstart & Verification

### Zero-Setup Local Run (H2 PostgreSQL-Mode + Smart Rule Simulator)
```bash
# Terminal 1 (Backend)
cd backend && mvn spring-boot:run

# Terminal 2 (Frontend)
cd frontend && npm install && npm run dev
```

### Unified Production JAR + Test Suite
```bash
cd backend
mvn clean package -Pbundle-frontend
java -XX:+UseSerialGC -XX:InitialRAMPercentage=25.0 -XX:MaxRAMPercentage=55.0 -XX:MaxMetaspaceSize=128m -Xss512k -jar target/vayukavach-backend-1.0.0.jar
```
Open `http://localhost:8080`.

---

## 8. 2-Minute Demo Walkthrough

1. **Zero-Login Demo & Weather:** Open the app to see your current GPS (or **Sharma Family, Delhi**) with the **Glossy Weather Header**, **3-Second CPCB Hero Verdict**, and **OpenStreetMap Safe Corridor Map**.
2. **Search & Tabs:** Search any Indian locality (e.g., *Indiranagar*, *Dwarka*), then switch to **7-Day History & 3-Day Outlook** to inspect weekly trends and proactive future recommendations.
3. **Family Mode:** Click **Dada Ji (72)** or **Add / Manage** to add a member and see per-member UI layout & state (`Senior View`, `EN / हिन्दी / ಕನ್ನಡ / தமிழ் / मराठी / বাংলা`, active tab, commute distance) persist automatically, with native **Read Aloud** voice output in the chosen regional language.
4. **Live SSE Simulator:** Click **Simulate Moving into Smog Hotspot** or **Simulate 7 PM Inversion Spike** in the bottom pill to trigger real-time SSE alerts and recalculated action cards.
5. **DPDP Privacy Vault:** Click **DPDP Vault** to inspect the PII-stripped JSON sent to Gemini, export household JSON, or test **Forget My Family Data** (with 1-click **Restore Sharma Demo Family**).
