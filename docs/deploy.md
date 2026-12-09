# Deploying Kernel

Three pieces: a PostgreSQL database, the Spring Boot back end on Render, and the Next.js front end on Vercel.
The front end forwards every `/api/*` request to the back end (`frontend/next.config.mjs`), so there is no CORS setup and the session cookie works as normal.

## 1. Database (Supabase or Render Postgres)

Supabase (free, does not expire):

1. Create a project, then open **Connect** and copy the **Session pooler** connection details (port 5432). Do not use the transaction pooler (port 6543): Flyway and Hibernate need session mode.
2. Build the JDBC URL: `jdbc:postgresql://<pooler-host>:5432/postgres?sslmode=require`.
3. The user is `postgres.<project-ref>` and the password is the one you set when creating the project.

Render Postgres works too (free databases expire after 30 days). Use its **Internal Database URL** details the same way.

## 2. Back end on Render

1. In Render choose **New > Blueprint** and select this repository. It reads `render.yaml`.
2. Fill in the prompts: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` (12 or more characters).
3. Deploy. Flyway creates the tables on first start. Open `https://<service>.onrender.com/api/health` and expect `{"status":"UP"...}`.

Keep the back end in the region nearest the database (`region` in `render.yaml`; Frankfurt for a Supabase project in London). A service in another continent makes every query slow. Render cannot move an existing service, so change the region by deleting the service and creating the Blueprint again.

The free plan sleeps after about 15 minutes without traffic, so the first request afterwards takes up to a minute. Open the site once before a demo.

Optional variables: `USD_NGN_RATE` (a current naira-per-dollar rate), `AUTOMATION_ENABLED=true` (due auto-invest plans run each hour), `KERNEL_AI_KEY` (Gemini key for the AI explanations).

## 3. Front end on Vercel

1. Import the repository and set **Root Directory** to `frontend`.
2. Add the environment variable `BACKEND_URL` = `https://<service>.onrender.com` (no trailing slash).
3. Deploy, then open the Vercel address, create an account and work through the app.

## Checks after deploying

- `/api/health` on the back end answers UP.
- The landing page shows live prices in the sample mix.
- You can create an account, take the risk quiz, add money, build a portfolio and finish a lesson.
