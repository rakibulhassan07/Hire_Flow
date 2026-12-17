# HireFlow Schema Changelog

> Policy: Until an automated migration tool (Flyway/Liquibase) is explicitly approved by the owner, all schema changes must be documented here and paired with reviewed SQL scripts in `docs/database/changes/` applied via the direct PostgreSQL connection (`DB_DIRECT_URL`). Never rely on production `ddl-auto=update`.
>
> Full ER diagram & Hibernate compatibility contract: [SCHEMA_DESIGN.md](./SCHEMA_DESIGN.md).

| Change ID | Phase | Description | SQL Script | Local Applied | Neon Dev Applied | Neon Prod Applied |
|---|---|---|---|---|---|---|
| `000_baseline` | Phase 0 | Baseline (`users`, `user_auth_accounts`, `applicant_profiles`) | [000_baseline_snapshot.sql](./changes/000_baseline_snapshot.sql) | Pending | Pending | Applied (`2026-12-16`) |
| `001_phase1_auth_tokens` | Phase 1 | `users` (`token_version`, `last_login_at`, `uk_users_email_lower`), `email_verification_tokens`, `password_reset_tokens` | [001_phase1_auth_tokens.sql](./changes/001_phase1_auth_tokens.sql) | Pending | Pending | Applied (`2026-12-16`) |
| `002_phase2_applicant_profile_resumes` | Phase 2 | `applicant_profiles` extensions + `applicant_educations`, `applicant_experiences`, `applicant_skills`, `applicant_certifications`, `resumes` | [002_phase2_applicant_profile_resumes.sql](./changes/002_phase2_applicant_profile_resumes.sql) | Pending | Pending | Applied (`2026-12-16`) |
| `003_phase3_companies` | Phase 3 | `companies`, `company_verifications` | [003_phase3_companies.sql](./changes/003_phase3_companies.sql) | Pending | Pending | Applied (`2026-12-16`) |
| `004_phase4_jobs_discovery` | Phase 4 | `job_categories`, `skills`, `jobs`, `job_skills` + search indexes | [004_phase4_jobs_discovery.sql](./changes/004_phase4_jobs_discovery.sql) | Pending | Pending | Applied (`2026-12-16`) |
| `005_phase5_applications` | Phase 5 | `applications` (`uk_applications_job_applicant`), `application_status_history` | [005_phase5_applications.sql](./changes/005_phase5_applications.sql) | Pending | Pending | Applied (`2026-12-17`) |
| `006_phase6_saved_interviews_notifications` | Phase 6 | `saved_jobs`, `interviews`, `notifications` | [006_phase6_saved_interviews_notifications.sql](./changes/006_phase6_saved_interviews_notifications.sql) | Pending | Pending | Applied (`2026-12-17`) |
| `007_phase7_admin_moderation_audit` | Phase 7 | `reports`, `audit_logs` | [007_phase7_admin_moderation_audit.sql](./changes/007_phase7_admin_moderation_audit.sql) | Pending | Pending | Applied (`2026-12-17`) |
