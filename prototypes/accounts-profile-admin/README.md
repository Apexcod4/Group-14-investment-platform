# Kernel — Accounts, Profile and Admin

Standalone implementation of the Member A module, supplied for team review. It includes registration and session authentication, profiles, a risk quiz, budgets and goals, a learning hub, and admin account/content management.

This prototype is not yet connected to the repository's primary application. Read INTEGRATION.md before merging code into the shared backend or frontend.

## Run locally

Prerequisites: JDK 21, Maven 3.9+, Node.js 22.12+ or 24. Set JAVA_HOME for your JDK and ensure mvn.cmd (Windows) or mvn (other systems) is on PATH. Downloaded development tools, node_modules, databases and credentials are excluded from this contribution.

From this module directory, open two terminals:

```text
cd backend
mvn spring-boot:run
```

```text
cd frontend
npm ci
npm run dev
```

Open http://127.0.0.1:5173 and register an account. The API listens on 127.0.0.1:8080. Run this separately from the repository's main app, which uses the same default API port.

Windows launchers are included: start-backend.cmd and start-frontend.cmd. They also accept optional project-local Java/Maven tools when present; otherwise they use system tools. The launchers apply only a process-scoped PowerShell script-policy override.

## Database and administrator

Default storage is persistent H2 SQL at backend/data/stockwise.mv.db. The old internal filename and Java package com.stockwise are retained for compatibility; the application branding is Kernel. Sessions are in memory and expire after 30 minutes of inactivity or a restart.

For a dedicated PostgreSQL database, set DB_URL (a JDBC PostgreSQL URL), DB_USER and DB_PASSWORD in the backend's environment. Do not reuse another project's database. H2 verification passed; PostgreSQL has not yet been tested for this module. Hibernate's ddl-auto=update is for local development and must be replaced by reviewed migrations for shared deployment.

To provision an administrator, set ADMIN_EMAIL to a new email and ADMIN_PASSWORD to a private passphrase of 12–72 characters before starting the backend. The account is created only if that email does not already exist. No default admin credentials are included, and an existing member is never automatically promoted.

## Verification

```text
cd backend
mvn test
```

```text
cd frontend
npm ci
npm run build
```

Previously verified locally: four backend tests passed, React production build passed, API health passed, frontend returned HTTP 200, and a CSRF-protected request passed through Vite's API proxy. Browser visual checks were unavailable.

The risk quiz is illustrative: five answers score 0–3 each; 0–5 Conservative, 6–10 Moderate, 11–15 Growth. These labels are educational, not validated investment suitability assessments. Money is stored as BigDecimal. Changing currency relabels saved amounts without conversion.

Email verification, password recovery, shared-schema integration, production migrations and deployment hardening remain pending. This prototype does not place trades or move money.