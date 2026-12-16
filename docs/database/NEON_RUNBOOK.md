# Neon PostgreSQL Connection & Migration Runbook

Reference: Section 16 of [docs/AGENTIC_AI_BUILD_SPEC.md](../AGENTIC_AI_BUILD_SPEC.md).

## 1. Environment Variable Contract

- **Runtime application traffic (Neon pooled endpoint with `-pooler`, PgBouncer transaction mode):**
  - `DB_URL=jdbc:postgresql://<NEON_POOLER_HOST>/<DATABASE>?sslmode=require`
  - `DB_USERNAME=<NEON_APP_ROLE>`
  - `DB_PASSWORD=<NEON_APP_PASSWORD>`
- **Schema changes, `pg_dump`, and `pg_restore` (Neon direct endpoint without `-pooler`):**
  - `DB_DIRECT_URL=jdbc:postgresql://<NEON_DIRECT_HOST>/<DATABASE>?sslmode=require`

Never commit `.env`, database dumps, or real Neon credentials to Git.

## 2. Pooling & Hibernate Rules

- `spring.jpa.open-in-view=false` is enforced across `application.yml` and `application-test.yml`.
- Keep transactions short; do not rely on PostgreSQL session-level state (`SET`, temp tables, advisory session locks, `LISTEN/NOTIFY`) across pooled connections.
- Do not switch `spring.jpa.hibernate.ddl-auto` to `validate` in production until the live Neon schema has been reconciled against all JPA entities and recorded in [SCHEMA_CHANGELOG.md](./SCHEMA_CHANGELOG.md).

## 3. Schema Change Workflow (Pre-Migration-Tool Policy)

1. Author a versioned SQL change script in `docs/database/changes/<NNN>_<description>.sql` including purpose, preconditions, DDL, rollback notes, and verification queries.
2. Obtain owner review/approval before applying to any Neon branch.
3. Apply against the **direct** Neon endpoint (`DB_DIRECT_URL`), starting with the Neon development/staging branch.
4. Record the applied change in [SCHEMA_CHANGELOG.md](./SCHEMA_CHANGELOG.md).
