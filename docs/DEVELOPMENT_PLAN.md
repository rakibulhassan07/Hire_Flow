# HireFlow — Phased Development Plan & Progress Tracker

> **Source of Truth:** [AGENTIC_AI_BUILD_SPEC.md](./AGENTIC_AI_BUILD_SPEC.md) & [AGENTS.md](../AGENTS.md)
> **Purpose:** Persistent project-level roadmap and phase completion tracker inside the repository. Update status checkboxes and verification evidence as each phase completes.

---

## Current Phase Status

| Phase | Title | Status | Gate / Blocker |
|---|---|---|---|
| **Phase 0** | Repository Audit, Stabilization & Local/Neon Setup | `DONE` | Completed; `./mvnw clean verify` green |
| **Phase 1** | Identity, Authentication & Authorization Hardening | `DONE` | Completed; `./mvnw clean verify` (`15/15`) & `JPA_DDL_AUTO=validate` on Neon green; `001` applied (`2026-12-16`) |
| **Phase 2** | Applicant Profile Enrichment & Private Resume Management | `DONE` | Completed; `./mvnw clean verify` (`18/18`) & `JPA_DDL_AUTO=validate` on Neon green; `002` applied (`2026-12-16`) |
| **Phase 3** | Company & Employer Onboarding | `DONE` | Completed; `./mvnw clean verify` (`19/19`) & `JPA_DDL_AUTO=validate` on Neon green; `003` applied (`2026-12-16`) |
| **Phase 4** | Job Posting, Taxonomy & Public Discovery | `DONE` | Completed; `./mvnw clean verify` (`21/21`) & `JPA_DDL_AUTO=validate` on Neon green; `004` applied (`2026-12-16`) |
| **Phase 5** | Job Applications & Recruitment Pipeline | `DONE` | Completed; `./mvnw clean verify` (`23/23`) & `JPA_DDL_AUTO=validate` on Neon green; `005` applied (`2026-12-17`) |
| **Phase 6** | Saved Jobs, In-App Notifications, Async Email & Interviews | `DONE` | Completed; `./mvnw clean verify` (`26/26`) & `JPA_DDL_AUTO=validate` on Neon green; `006` applied (`2026-12-17`) |
| **Phase 7** | Admin Console, Moderation & Audit Logging | `DONE` | Completed; `./mvnw clean verify` (`27/27`) & `JPA_DDL_AUTO=validate` on Neon green; `007` applied (`2026-12-17`) |
| **Phase 8** | Frontend Application (`hireflow-frontend`) & E2E Integration | `DONE` | React + TS Vite SPA in `../hireflow-frontend`, `app.oauth2.redirect-uri` fragment flow (`28/28` backend, `6/6` Vitest) |
| **Phase 9** | Neon PostgreSQL Migration, Hardening & Production Readiness | `PENDING` | Next phase — awaiting user approval |

---

## 1. Verified Repository Baseline Snapshot

### 1.1 Existing Stack & Architecture
- **Backend:** Java 21, Spring Boot `4.1.1`, Maven (`./mvnw`), Spring MVC, Spring Security, Spring Data JPA / Hibernate, PostgreSQL driver, Jakarta Validation, JJWT `0.13.0`, Lombok `1.18.34`, MapStruct `1.6.3` (existing `UserMapper` and `ApplicantProfileMapper` are hand-written `@Component` classes).
- **Frontend:** None present in `hireflow/` or parent directory. Planned as a separate `../hireflow-frontend` React + TypeScript + Vite application (Phase 8).
- **Existing Entities & Tables:**
  - `User` (`users`) — roles: `APPLICANT`, `JOB_PROVIDER`, `ADMIN`; `AccountStatus`: `ACTIVE`, `INACTIVE`, `SUSPENDED`, `DELETED`.
  - `UserAuthAccount` (`user_auth_accounts`) — `LOCAL`, `GOOGLE`, `GITHUB`.
  - `ApplicantProfile` (`applicant_profiles`) — 1:1 with `User`, flat profile fields + `resumeUrl`.
- **Existing Endpoints:**
  - `POST /api/v1/auth/login`
  - `GET /api/v1/health`
  - `POST /api/v1/users`, `GET /api/v1/users`, `GET /api/v1/users/{id}`, `PUT /api/v1/users/{id}`, `DELETE /api/v1/users/{id}`, `GET /api/v1/users/me`
  - `POST /api/v1/applicants/me/profile`, `GET /api/v1/applicants/me/profile`, `PUT /api/v1/applicants/me/profile`, `DELETE /api/v1/applicants/me/profile`
  - Google OAuth2 login (`CustomOAuth2UserService` + `OAuth2AuthenticationSuccessHandler` returning JSON `{"token": "..."}`).

### 1.2 Critical Baseline Findings & Immediate Risks
1. **Build/JDK Environment:** `JAVA_HOME` is unset on `PATH`. Running with IntelliJ's JBR (`25.0.5.1`) fails compilation (`com.sun.tools.javac.code.TypeTag :: UNKNOWN`) due to Lombok `1.18.34` incompatibility with JDK 25.
2. **Test Infrastructure Missing:** Only `HireflowApplicationTests.contextLoads()` existed, with no `application-test.yml` and no unit/MockMvc tests.
3. **Critical Authorization Vulnerabilities in `UserController`:**
   - Any authenticated user can call `POST /api/v1/users` (including `role = ADMIN`), `GET /api/v1/users`, `PUT /api/v1/users/{id}` (including `role`/`accountStatus`), and `DELETE /api/v1/users/{id}`.
   - No public registration endpoint (`POST /api/v1/auth/register`) exists yet.
4. **JWT Filter & OAuth2 Status Enforcement Gaps:**
   - `JwtAuthenticationFilter` populates `SecurityContextHolder` without checking `userDetails.isEnabled()` / `userDetails.isAccountNonLocked()`.
   - `OAuth2AuthenticationSuccessHandler` issues a JWT without verifying `AccountStatus.ACTIVE`.
   - Email normalization (`trim().toLowerCase(Locale.ROOT)`) is absent across registration, login, and OAuth2 lookup.
5. **Database & Neon Readiness Gaps:**
   - `application.yml` uses `ddl-auto: update` and `show-sql: true` unconditionally.
   - No `docs/database/changes/` SQL change-log structure existed prior to Phase 0.

---

## 2. Phase-by-Phase Execution Plan

### Phase 0 — Repository Audit, Stabilization & Local/Neon Setup
**Goal:** Establish a green, reproducible build/test baseline, document all existing contracts, and prepare safe environment/database conventions without adding domain features.

- [x] Upgrade `lombok.version` to `1.18.48` in `pom.xml` so `./mvnw test-compile` succeeds under JDK 25 (`JAVA_HOME=/opt/intellij-idea-2026.3.1/jbr`).
- [x] Update `.gitignore` to exclude `.env`, `.env.*`, `*.dump`, arbitrary `*.sql` dumps (preserving `docs/database/changes/*.sql`), private keys, `.neon`, and local upload directories.
- [x] Add `src/main/resources/application-dev.yml` and `src/test/resources/application-test.yml`, wire `optional:file:.env[.properties]` + bounded HikariCP settings in `application.yml`, and connect Neon PostgreSQL (`hire_flow` / `red-frost-63850706` / `production` / `neondb`).
- [x] Introduce `docs/database/SCHEMA_CHANGELOG.md`, `docs/database/changes/`, and `docs/database/NEON_RUNBOOK.md`.
- [x] Allow public `GET /api/v1/health` in `SecurityConfig`, configure `@ActiveProfiles("test")` on `HireflowApplicationTests`, add `HealthControllerTest`, `JwtServiceTest`, `CustomUserDetailsTest`, and document [API_BASELINE.md](./API_BASELINE.md).
- [x] Create full PostgreSQL 18 schema design ([SCHEMA_DESIGN.md](./database/SCHEMA_DESIGN.md)) and versioned SQL scripts ([000](./database/changes/000_baseline_snapshot.sql)–[007](./database/changes/007_phase7_admin_moderation_audit.sql)) matched to Hibernate 7 types.
- [x] Resolve `HireflowApplicationTests` isolated test database (`application-test.yml` using test-scoped H2 in `MODE=PostgreSQL`, overridable via `TEST_DB_URL`) — `./mvnw clean verify` green (`8/8` tests passing).

---

## 2A. Database Schema Blueprint & Error-Prevention Contract

Full ER diagram, column specifications, and scripts live in [SCHEMA_DESIGN.md](./database/SCHEMA_DESIGN.md) and [SCHEMA_CHANGELOG.md](./database/SCHEMA_CHANGELOG.md). Follow these mandatory rules in every phase so `spring.jpa.hibernate.ddl-auto=validate` and Neon PgBouncer pooling never fail:

1. **Exact JPA ↔ PostgreSQL Type Matching:**
   - `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` `Long` ↔ `BIGINT GENERATED BY DEFAULT AS IDENTITY`.
   - `@Version` `Long` ↔ `BIGINT NOT NULL DEFAULT 0` (on `applicant_profiles`, `companies`, `jobs`, `applications`, `interviews`).
   - `@Enumerated(EnumType.STRING)` ↔ `VARCHAR(...) NOT NULL` + explicit `CHECK` constraint matching Java enum names.
   - `BigDecimal` (salaries) ↔ `NUMERIC(12, 2)`.
   - Baseline `LocalDateTime` columns in `users`, `user_auth_accounts`, `applicant_profiles` remain `TIMESTAMP WITHOUT TIME ZONE`; all new timestamps (`Instant`) use `TIMESTAMPTZ`.
2. **Explicit Constraint & Index Names:** Every `@ForeignKey`, `@UniqueConstraint`, and `@Index` in new JPA entities must match the exact `fk_...`, `uk_...`, `idx_...` names defined in `docs/database/changes/001`–`007`.
3. **Non-Destructive Retention (`ON DELETE RESTRICT` + `deleted_at`):** Never cascade-delete `applications`, `application_status_history`, `interviews`, `resumes`, or `audit_logs`. Use soft deletion (`deleted_at`) on `applicant_profiles`, `resumes`, `companies`, and `jobs`.
4. **Apply Order & Neon Endpoint Separation:** Apply each phase's SQL script **before** (or alongside) introducing its JPA entities, using `DB_DIRECT_URL` (never `-pooler`), first on a Neon dev/test branch, and record it in [SCHEMA_CHANGELOG.md](./database/SCHEMA_CHANGELOG.md) before switching production to `ddl-auto: validate`.

**Exit Criteria:** `./mvnw test` passes deterministically; existing API & OAuth2 contracts documented; Neon connection separation documented; no secrets in Git.

---

### Phase 1 — Identity, Authentication & Authorization Hardening
**Goal:** Make identity, registration, RBAC, and account lifecycle production-safe while preserving JWT and Google OAuth2 contracts.

- **Database:** `email_verification_tokens`, `password_reset_tokens`, `token_version` / `last_login_at` on `users` (`docs/database/changes/001_phase1_auth_tokens.sql`).
- **Tasks:**
  - [x] Implement `POST /api/v1/auth/register` with role allowlist (`APPLICANT` / `JOB_PROVIDER` only; never `ADMIN`) and email normalization (`EmailNormalizer`, DTO trim).
  - [x] Implement email verification, forgot-password, reset-password, change-password, and logout/token invalidation (`token_version`, `EmailVerificationToken`, `PasswordResetToken`, `TokenHashUtil`).
  - [x] Lock down `POST/GET/PUT/DELETE /api/v1/users/**` with `@PreAuthorize("hasRole('ADMIN')")`; add `PATCH /api/v1/users/me` (`UserSelfUpdateRequest`).
  - [x] Harden `JwtAuthenticationFilter` (`isEnabled()` / `isAccountNonLocked()` / `tokenVersion`) and `OAuth2AuthenticationSuccessHandler` / `CustomOAuth2UserService` (`AccountStatus.ACTIVE` check & email normalization).
  - [x] Configure CORS allowlist, custom 401/403 JSON handlers, `GlobalExceptionHandler` coverage (`AccessDeniedException`, `DataIntegrityViolationException`, fallback `500`), and `AuthRateLimitFilter`.
  - [x] Add unit, MockMvc, and security tests (`AuthAndSecurityIntegrationTest`, `OAuth2SecurityTest`, `AuthRateLimitFilterTest`) — `15/15` passing (`./mvnw clean verify`).

**Exit Criteria:** All 3 roles enforced; public registration cannot create `ADMIN`; cross-user access & suspended-account tests pass; `./mvnw clean verify` green.

---

### Phase 2 — Applicant Profile Enrichment & Private Resume Management
**Goal:** Extend `ApplicantProfile` into a structured candidate profile with completeness scoring and secure private resume storage.

- **Database:** `applicant_educations`, `applicant_experiences`, `applicant_skills`, `applicant_certifications`, `resumes` (`docs/database/changes/002_phase2_applicant_profile_resumes.sql`).
- **Tasks:**
  - [x] Add structured child entities, repositories, DTOs, mappers, and endpoints under `/api/v1/applicants/me/profile/**`.
  - [x] Implement `FileStorageService` + `LocalPrivateFileStorageService` (UUID keys outside static web root, magic-byte/MIME validation for PDF/DOCX, size limit, path-traversal protection).
  - [x] Implement `ResumeService`, `ResumeAccessPolicy`, & endpoints (`GET/POST/DELETE /api/v1/applicants/me/resumes`, default toggle, authorized `GET /api/v1/resumes/{resumeId}/download`).
  - [x] Add `ProfileCompletenessCalculator` and ownership/file-validation tests (`LocalPrivateFileStorageServiceTest`, `ApplicantProfileAndResumeIntegrationTest`) — `18/18` passing (`./mvnw clean verify`).

**Exit Criteria:** Applicants manage full structured profiles and multiple resumes safely; private download access control verified.

---

### Phase 3 — Company & Employer Onboarding
**Goal:** Enable `JOB_PROVIDER` users to establish verified company profiles with strict ownership and admin verification workflows.

- **Database:** `companies`, `company_verifications` (`docs/database/changes/003_phase3_companies.sql`).
- **Tasks:**
  - [x] Implement `Company` & `CompanyVerification` entities, `SlugUtil` uniqueness, and 1:1 provider ownership rules.
  - [x] Implement `ProviderCompanyController` (`/api/v1/provider/companies/**`), logo upload (`LocalPrivateFileStorageService`), and `AdminCompanyController` (`/api/v1/admin/companies/**`) verification review.
  - [x] Implement `PublicCompanyController` (`GET /api/v1/companies/{companySlug}`, `/logo`) exposing only public fields + `verificationStatus`.
  - [x] Add ownership, role, logo validation, and verification-tampering tests (`CompanyIntegrationTest`, `LocalPrivateFileStorageServiceTest`) — `19/19` passing (`./mvnw clean verify`).

**Exit Criteria:** Providers manage only their own company; public company pages work; verification state is server-controlled.

---

### Phase 4 — Job Posting, Taxonomy & Public Discovery
**Goal:** Implement the core job marketplace: job lifecycle, categories/skills taxonomy, provider dashboard APIs, and indexed PostgreSQL public search.

- **Database:** `job_categories`, `skills`, `job_skills`, `jobs` with search/filter indexes (`docs/database/changes/004_phase4_jobs_discovery.sql`).
- **Tasks:**
  - [x] Implement `Job`, `JobCategory`, `Skill`, `JobSkill`, and `JobStatusTransitionPolicy` in the service layer.
  - [x] Implement `ProviderJobController` (`/api/v1/provider/jobs/**`: CRUD, publish, pause, close, archive) and `AdminJobController` moderation/taxonomy.
  - [x] Implement `PublicJobController` (`/api/v1/jobs`, `/api/v1/jobs/{jobIdOrSlug}`, `/api/v1/jobs/categories`, `/skills`) using `JobSpecification` with sort-field allowlist, page-size cap, `PUBLISHED` + non-expired filtering, and `salaryVisible` redaction.
  - [x] Add state-transition, combined-filter search, pagination, and ownership tests (`JobStatusTransitionPolicyTest`, `JobAndDiscoveryIntegrationTest`) — `21/21` passing (`./mvnw clean verify`).

**Exit Criteria:** Providers manage own jobs safely; public search returns only eligible published jobs with indexed queries.

---

### Phase 5 — Job Applications & Recruitment Pipeline
**Goal:** Deliver the core transactional hiring workflow with zero duplicate applications, resume snapshots, and append-only pipeline history.

- **Database:** `applications` with unique `(job_id, applicant_user_id)`, `application_status_history` (`docs/database/changes/005_phase5_applications.sql`).
- **Tasks:**
  - [x] Implement transactional `ApplicationService` (apply, withdraw, provider stage transitions via `ApplicationStatusTransitionPolicy`, private internal notes, append-only `ApplicationStatusHistory`).
  - [x] Implement `ApplicationResumeAccessPolicy` so owning providers can download resumes attached to applications for their jobs.
  - [x] Implement `ApplicantApplicationController` and `ProviderApplicationController`.
  - [x] Add duplicate/concurrent-submission, expired-job rejection, internal-notes redaction, and cross-user ownership tests (`ApplicationStatusTransitionPolicyTest`, `ApplicationPipelineIntegrationTest`) — `23/23` passing (`./mvnw clean verify`).

**Exit Criteria:** Zero duplicate applications; full pipeline transitions & append-only history tested end-to-end.

---

### Phase 6 — Saved Jobs, In-App Notifications, Async Email & Interviews
**Goal:** Complete candidate engagement and employer-candidate scheduling.

- **Database:** `saved_jobs`, `interviews`, `notifications` (`docs/database/changes/006_phase6_saved_interviews_notifications.sql`).
- **Tasks:**
  - [x] Implement `SavedJobService` & `/api/v1/applicants/me/saved-jobs/**` endpoints.
  - [x] Implement `InterviewService`, `ProviderInterviewController`, & `ApplicantInterviewController` with strict participant-only meeting-link access control.
  - [x] Implement `NotificationService`, `NotificationController`, `NotificationEventListener` (`AFTER_COMMIT`), and `AsyncNotificationEmailExecutor` (retryable async delivery + `dedup_key` idempotency).
  - [x] Add tests for saved-job uniqueness, interview access/time validation, email retry, and notification deduplication (`AsyncNotificationEmailExecutorTest`, `SavedJobsInterviewsNotificationsIntegrationTest`) — `26/26` passing (`./mvnw clean verify`).

**Exit Criteria:** Saved jobs, interviews, and deduplicated in-app/async email notifications verified.

---

### Phase 7 — Admin Console, Moderation & Audit Logging
**Goal:** Provide full platform governance, moderation queues, reporting, and immutable audit trails for `ADMIN`.

- **Database:** `job_reports` / `user_reports`, `audit_logs` (`docs/database/changes/007_phase7_admin_moderation_audit.sql`).
- **Tasks:**
  - [x] Implement `AuditLogService` and wire across admin moderation, company verification, application status changes, and user status actions.
  - [x] Implement `AdminController`, `ReportController`, `AdminService`, and `ReportService` (`/api/v1/admin/**`, `hasRole('ADMIN')`) for dashboard metrics, user status, company verification, job moderation, reports, taxonomy, and audit logs.
  - [x] Add strict 403 tests for non-admin roles and audit persistence tests (`AdminConsoleIntegrationTest`) — `27/27` passing (`./mvnw clean verify`).

**Exit Criteria:** All admin workflows role-protected, audited, and using real database metrics.

---

### Phase 8 — Frontend Application (`hireflow-frontend`) & E2E Integration
**Goal:** Build a responsive, accessible React + TypeScript portal in `../hireflow-frontend` integrated with the real Spring Boot API.

- **Tasks:**
  - [x] Preserve backward-compatible `OAuth2AuthenticationSuccessHandler` JSON response while adding `app.oauth2.redirect-uri` (`#token=<jwt>`) redirect support and `OAuth2SecurityTest` verification (`28/28` backend passing).
  - [x] Scaffold `../hireflow-frontend` (React 19 + TypeScript + Vite + React Router + CSS design tokens + typed API client + `AuthContext` + `ProtectedRoute`).
  - [x] Build Public pages (`HomePage`, `JobsPage`, `JobDetailPage`, `CompanyPublicPage`, `LoginPage`, `RegisterPage`, `OAuth2CallbackPage`, `NotificationsPage`), `ApplicantDashboardPage`, `ProviderDashboardPage`, and `AdminDashboardPage` with `ConfirmDialog` safeguards.
  - [x] Verify frontend with `oxlint`, `tsc -b`, Vitest (`6/6` passing), Vite production build, and live smoke integration against `hireflow` connected to Neon (`JPA_DDL_AUTO=validate`).

**Exit Criteria:** Complete recruitment lifecycle wired in `../hireflow-frontend` against real Spring Boot APIs with zero fake metrics.

---

### Phase 9 — Neon PostgreSQL Migration, Hardening & Production Readiness
**Goal:** Cut over safely to Neon PostgreSQL, lock down production runtime settings, and establish CI/CD and operational runbooks.

- **Tasks:**
  - [ ] Add `application-prod.yml` (`ddl-auto: validate`, `show-sql: false`, `open-in-view: false`, `sslmode=require`, bounded HikariCP pool, Actuator health/readiness).
  - [ ] Rehearse schema & data migration (if local data exists) against Neon dev/staging branch via `DB_DIRECT_URL`.
  - [ ] Finalize security/logging/rate-limit review and GitHub Actions CI pipeline.
  - [ ] Verify all Section 16.9 Neon acceptance checklist items and document backup/recovery procedures.

**Exit Criteria:** All Section 16.9 Neon checklist items verified; reproducible build & CI green; production `ddl-auto=validate`; zero committed secrets.
