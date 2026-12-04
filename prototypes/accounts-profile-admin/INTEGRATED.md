# Integrated into the main code

This folder is Mofe's original prototype, kept for reference. Its logic now lives in
`backend/src/main/java/com/kernel/account` on the shared PostgreSQL schema (Flyway `V3__accounts.sql`),
with the same endpoints, messages and validation. The prototype's own front end (Vite) is not yet merged
into the Next.js app in `frontend/`.
