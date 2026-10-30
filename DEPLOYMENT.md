# FlexiStudent Management System — Deployment Guide

> **Vercel** (Vite frontend) + **Railway** (Java Servlet backend + MySQL)

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Prerequisites](#prerequisites)
3. [Database Schema Initialization](#database-schema-initialization)
4. [Backend Deployment (Railway)](#backend-deployment-railway)
5. [Frontend Deployment (Vercel)](#frontend-deployment-vercel)
6. [CORS, Sessions & CSRF Configuration](#cors-sessions--csrf-configuration)
7. [Environment Variables Reference](#environment-variables-reference)
8. [Post-Deployment Verification Tests](#post-deployment-verification-tests)
9. [Local Development (Unchanged)](#local-development-unchanged)
10. [Troubleshooting](#troubleshooting)

---

## Architecture Overview

```
┌─────────────────────────┐       HTTPS        ┌──────────────────────────────────┐
│   Vercel (Frontend)     │ ◀──────────────▶   │  Railway (Backend + DB)          │
│                         │                     │                                  │
│  Vite + TS + Tailwind   │  fetch w/           │  Tomcat 10.1 (Java 21)           │
│  Static SPA (dist/)     │  credentials:       │  WAR: /flexistudent              │
│                         │  'include'          │  API: /flexistudent/api/*        │
│  VITE_API_BASE_URL ─────┼──────────────────▶  │                                  │
│                         │                     │  MySQL 8.0                       │
│  *.vercel.app           │                     │  DB: dynamic_student_db          │
└─────────────────────────┘                     └──────────────────────────────────┘
```

**Key design decisions:**
- Frontend is a static SPA deployed on Vercel's CDN.
- Backend runs in a Docker container on Railway with the `Dockerfile` in repo root.
- Session cookies travel cross-origin with `SameSite=None; Secure; HttpOnly`.
- CORS origin allowlist is controlled via `CORS_ALLOWED_ORIGINS` env var.

---

## Prerequisites

- **GitHub** repo pushed (do NOT commit `config/db.properties` or `.env` files)
- **Railway** account ([railway.app](https://railway.app))
- **Vercel** account ([vercel.com](https://vercel.com))
- MySQL 8.0 database (Railway provides this as an add-on)

---

## Database Schema Initialization

Railway's MySQL plugin provides a blank database. You must initialize the schema before the backend starts serving traffic.

### Option A: Railway MySQL Console (recommended)

1. In your Railway project, click your MySQL service → **Data** tab → **SQL Editor**
2. Paste and execute the contents of [`database/schema.sql`](database/schema.sql)
3. Optionally paste and execute [`database/seed_demo.sql`](database/seed_demo.sql) for demo data

### Option B: Connect remotely with a MySQL client

```bash
# Railway provides a public hostname/port for MySQL
mysql -h <RAILWAY_MYSQL_HOST> -P <RAILWAY_MYSQL_PORT> \
      -u <RAILWAY_MYSQL_USER> -p<RAILWAY_MYSQL_PASSWORD> \
      < database/schema.sql

mysql -h <RAILWAY_MYSQL_HOST> -P <RAILWAY_MYSQL_PORT> \
      -u <RAILWAY_MYSQL_USER> -p<RAILWAY_MYSQL_PASSWORD> \
      dynamic_student_db < database/seed_demo.sql
```

---

## Backend Deployment (Railway)

### Step 1: Create a Railway Project

1. Go to [railway.app](https://railway.app) → **New Project** → **Deploy from GitHub repo**
2. Select your `FlexiStudent-Management-System` repository

### Step 2: Add MySQL

1. In your Railway project → **+ New** → **Database** → **MySQL**
2. Railway auto-provisions a MySQL 8.0 instance
3. Note the connection variables from the MySQL service **Variables** tab:
   - `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD`

### Step 3: Configure Environment Variables

In your Railway **web service** (the one deploying the Dockerfile), set these environment variables:

| Variable               | Value                                                                                                     |
|------------------------|-----------------------------------------------------------------------------------------------------------|
| `DB_URL`               | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/dynamic_student_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8` |
| `DB_USERNAME`          | `${{MySQL.MYSQLUSER}}`                                                                                    |
| `DB_PASSWORD`          | `${{MySQL.MYSQLPASSWORD}}`                                                                                |
| `DB_DRIVER`            | `com.mysql.cj.jdbc.Driver`                                                                                |
| `CORS_ALLOWED_ORIGINS` | `https://your-project.vercel.app` (set after Vercel deployment — see below)                               |
| `PORT`                 | Railway auto-injects this; no need to set manually                                                        |

> **Important:** Use Railway's template variable syntax `${{MySQL.VARIABLE}}` to reference the MySQL service variables dynamically.

### Step 4: Deploy

1. Railway auto-detects the `Dockerfile` and builds the Docker image
2. The multi-stage build compiles the WAR with Maven, then deploys it on Tomcat 10.1
3. The WAR is served under context path `/flexistudent`
4. Health check endpoint: `https://<railway-url>/flexistudent/api/health`

### Railway Build Settings Summary

| Setting            | Value                          |
|--------------------|--------------------------------|
| Builder            | Dockerfile                     |
| Dockerfile Path    | `./Dockerfile`                 |
| Watch Paths        | (default: entire repo)         |
| Health Check Path  | `/flexistudent/api/health`     |
| Restart Policy     | Always                         |

---

## Frontend Deployment (Vercel)

### Step 1: Import Project

1. Go to [vercel.com](https://vercel.com) → **Add New** → **Project** → Import your GitHub repo
2. Vercel auto-detects Vite

### Step 2: Build Settings

| Setting              | Value                                                              |
|----------------------|--------------------------------------------------------------------|
| Framework Preset     | Vite                                                               |
| Build Command        | `npm run build`                                                    |
| Output Directory     | `dist`                                                             |
| Install Command      | `npm install`                                                      |
| Node.js Version      | 20.x (or your project's version)                                  |

### Step 3: Environment Variables

| Variable             | Value                                                              |
|----------------------|--------------------------------------------------------------------|
| `VITE_API_BASE_URL`  | `https://<your-railway-url>/flexistudent/api`                      |

> **Note:** `VITE_` prefixed variables are embedded at build time by Vite. After setting or changing this variable, you must **redeploy** the Vercel project.

### Step 4: Deploy

Click **Deploy**. Vercel builds the static SPA and serves it globally via CDN.

### Post-Deploy: Update Railway CORS

After the Vercel deployment, copy the production URL (e.g., `https://flexistudent.vercel.app`) and update the Railway backend's `CORS_ALLOWED_ORIGINS` env var:

```
CORS_ALLOWED_ORIGINS=https://flexistudent.vercel.app
```

If you have a custom domain too, add it comma-separated:
```
CORS_ALLOWED_ORIGINS=https://flexistudent.vercel.app,https://your-custom-domain.com
```

The Railway service will restart and pick up the new CORS allowlist.

---

## CORS, Sessions & CSRF Configuration

### Cross-Origin Setup (Vercel → Railway)

Since the frontend and backend are on **different domains**, the following configurations are in place:

| Concern            | Configuration                                                                           |
|--------------------|-----------------------------------------------------------------------------------------|
| **CORS Origins**   | `CorsFilter` reads `CORS_ALLOWED_ORIGINS` env var. Only listed origins get `Access-Control-Allow-Origin`. Arbitrary origins are never reflected. Localhost dev origins are always allowed. |
| **Credentials**    | `Access-Control-Allow-Credentials: true` is set for allowed origins. Frontend sends `credentials: 'include'` on every `fetch()` call. |
| **Session Cookies**| `HttpOnly=true`, `Secure=true`, `SameSite=None` (required for cross-origin credentialed cookies over HTTPS). |
| **SameSite**       | Handled natively at container level via `META-INF/context.xml` (`CookieProcessor sameSiteCookies="none"`) and backed by `SameSiteCookieFilter` as a secondary guard. |
| **CSRF**           | `CsrfFilter` validates `X-CSRF-Token` header on state-changing requests (POST/PUT/DELETE). Token is issued in login response and via `GET /api/auth/csrf`. Login endpoint is exempt. |

### Security Notes

- **Never use `Access-Control-Allow-Origin: *` with `credentials: true`** — browsers reject this combination.
- The old CorsFilter reflected any `Origin` header, which is insecure. The new version uses an explicit allowlist.
- `Secure=true` cookies only work over HTTPS. Railway provides HTTPS by default. Local development over `http://localhost` will need `Secure=false` — see the [Troubleshooting](#troubleshooting) section.

---

## Environment Variables Reference

### Backend (Railway)

| Variable               | Required | Description                                          | Example                                                    |
|------------------------|----------|------------------------------------------------------|------------------------------------------------------------|
| `DB_URL`               | ✅       | JDBC connection string                               | `jdbc:mysql://host:3306/dynamic_student_db?useSSL=false...`|
| `DB_USERNAME`          | ✅       | MySQL username                                       | `root`                                                     |
| `DB_PASSWORD`          | ✅       | MySQL password                                       | (secret)                                                   |
| `DB_DRIVER`            | ❌       | JDBC driver class (defaults to `com.mysql.cj.jdbc.Driver`) | `com.mysql.cj.jdbc.Driver`                            |
| `CORS_ALLOWED_ORIGINS` | ✅       | Comma-separated list of allowed frontend origins     | `https://flexistudent.vercel.app`                          |
| `PORT`                 | Auto     | Railway injects this automatically                   | `8080`                                                     |

> `DB_USERNAME` and `DB_USER` are both supported by `DBConnection.java` (tries `DB_USERNAME` first, then `DB_USER`).

### Frontend (Vercel)

| Variable             | Required | Description                                          | Example                                                    |
|----------------------|----------|------------------------------------------------------|------------------------------------------------------------|
| `VITE_API_BASE_URL`  | ✅       | Full URL to the backend API                          | `https://your-app.railway.app/flexistudent/api`            |

---

## Post-Deployment Verification Tests

Run these tests after both services are live:

### 1. Backend Health Check

```bash
curl -s https://<railway-url>/flexistudent/api/health | jq .
```

Expected response:
```json
{
  "status": "success",
  "data": {
    "status": "UP",
    "database": "CONNECTED",
    "service": "FlexiStudent Backend",
    "version": "1.0.0"
  }
}
```

### 2. CORS Preflight Test

```bash
curl -v -X OPTIONS \
  -H "Origin: https://flexistudent.vercel.app" \
  -H "Access-Control-Request-Method: POST" \
  -H "Access-Control-Request-Headers: Content-Type, X-CSRF-Token" \
  https://<railway-url>/flexistudent/api/auth/login
```

Verify response headers include:
- `Access-Control-Allow-Origin: https://flexistudent.vercel.app`
- `Access-Control-Allow-Credentials: true`
- `Access-Control-Allow-Headers: ... X-CSRF-Token ...`

### 3. Login Flow Test

```bash
# Login and capture session cookie + CSRF token
curl -v -X POST \
  -H "Content-Type: application/json" \
  -H "Origin: https://flexistudent.vercel.app" \
  -c cookies.txt \
  -d '{"username":"admin","password":"admin123"}' \
  https://<railway-url>/flexistudent/api/auth/login
```

Verify:
- HTTP 200 with JSON body containing `user` and `csrfToken`
- `Set-Cookie` header includes `JSESSIONID` with `SameSite=None; Secure; HttpOnly`
- `X-CSRF-Token` header is present

### 3b. Student Login Flow Test

```bash
# Student login test (e.g. roll number 21cs001)
curl -v -X POST \
  -H "Content-Type: application/json" \
  -H "Origin: https://flexistudent.vercel.app" \
  -c cookies_student.txt \
  -d '{"username":"21cs001","password":"student123"}' \
  https://<railway-url>/flexistudent/api/auth/login
```

Verify:
- HTTP 200 with JSON body containing student profile (role `STUDENT`, `studentId`, `department`, `rollNumber`)
- Valid session cookie and CSRF token returned

### 4. Authenticated Request Test

```bash
# Use the session cookie and CSRF token from step 3
curl -s \
  -H "Origin: https://flexistudent.vercel.app" \
  -H "X-CSRF-Token: <csrf-token-from-step-3>" \
  -b cookies.txt \
  https://<railway-url>/flexistudent/api/requests | jq .
```

### 5. Frontend Smoke Test

1. Open `https://flexistudent.vercel.app` in a browser
2. Open DevTools → Network tab
3. Verify API calls to the Railway backend return 200
4. Login as admin (`admin` / `admin123`) and verify dashboard loads
5. Switch to student view and verify dynamic forms load

### 6. Cookie Verification

In DevTools → Application → Cookies, verify the `JSESSIONID` cookie has:
- `Secure`: ✅
- `HttpOnly`: ✅
- `SameSite`: `None`

---

## Local Development (Unchanged)

Local development continues to work exactly as before:

```bash
# Terminal 1: Start Vite frontend (port 3000)
npm run dev

# Terminal 2: Start Tomcat with the WAR (port 8080)
# (use your IDE or mvn tomcat:run)
```

The Vite dev server proxies `/flexistudent/api/*` to `http://localhost:8080` (configured in `vite.config.ts`), so `VITE_API_BASE_URL` defaults to `/flexistudent/api` and everything works same-origin.

> **Note:** For local development with `Secure=true` cookies, browsers may not send cookies over `http://localhost`. If you encounter session issues locally, temporarily set `<secure>false</secure>` in `web.xml` `<cookie-config>`. Do not commit this change.

---

## Troubleshooting

### Session cookies not being sent cross-origin

- Verify `SameSite=None` and `Secure=true` are set on the `JSESSIONID` cookie
- Verify `Access-Control-Allow-Credentials: true` header is present
- Verify the frontend uses `credentials: 'include'` on every `fetch()` call
- Verify `CORS_ALLOWED_ORIGINS` includes the exact Vercel domain (no trailing slash)

### CORS errors in browser console

- Check that `CORS_ALLOWED_ORIGINS` on Railway matches the exact origin (protocol + domain, no trailing slash)
- Verify the Railway service has restarted after setting the env var
- Check the CorsFilter allowlist in Railway logs: `CORS allowlist: [...]`

### 403 CSRF token validation failed

- Ensure the frontend fetches a CSRF token via `GET /api/auth/csrf` before making POST/PUT/DELETE requests
- Verify the `X-CSRF-Token` header is being sent on state-changing requests
- The login endpoint (`/api/auth/login`) is exempt from CSRF validation

### Database connection failures

- Verify `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` are set correctly on Railway
- Use Railway's template variable syntax to reference MySQL service variables
- Check the health endpoint: `GET /flexistudent/api/health`

### Local development: Secure cookie issues

If you see 401 errors locally because cookies aren't being sent:
1. Temporarily change `<secure>true</secure>` to `<secure>false</secure>` in `src/main/webapp/WEB-INF/web.xml`
2. Do **not** commit this change
3. Alternatively, use a local HTTPS proxy (e.g., `mkcert` + `caddy`)
