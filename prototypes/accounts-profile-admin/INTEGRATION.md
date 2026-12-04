# Team integration notes

The requested base branch is develop. Proposed review branch: feature/kernel-accounts. Proposed repository location: prototypes/accounts-profile-admin/.

The team README and work-breakdown.md specify JWT authentication, PostgreSQL, and shared users/risk_profiles contracts. This standalone module currently uses HttpSession authentication and its own accounts/lessons schema, with H2 by default and optional PostgreSQL configuration. It is provided in the prototypes directory so it does not replace existing work or change shared contracts.

Before integrating into the main app, agree the following with affected module owners:

- Map account identities and profile fields to the shared users and risk_profiles tables and migration conventions.
- Adapt session authentication and CSRF handling to the team's agreed JWT contract. Public registration must continue to assign only the member role.
- Map risk categories and scoring to the recommendation engine's exact enum and assumptions.
- Confirm money units, planning currency, budget frequency, goal fields and API route names.
- Connect React screens to the shared frontend navigation and existing API client.
- Align admin authorization and moderation with the shared user, asset and transaction models. This prototype manages users and lessons only.
- Add PostgreSQL integration tests and shared-schema migrations before deployment.

API groups in this prototype: /api/auth/*, /api/me, /api/me/profile, /api/me/goals, /api/me/risk, /api/risk/questions, /api/lessons, /api/admin/users and /api/admin/lessons.

Suggested PR summary: Add the Kernel accounts/profile/admin standalone prototype for Member A review, including source, launchers, tests and integration notes. Existing team frontend, backend, migrations and credentials are not modified.