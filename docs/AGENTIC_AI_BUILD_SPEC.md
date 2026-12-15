# HireFlow — Agentic AI Implementation Specification

> **Purpose:** This document is the source of truth for an AI coding agent (Antigravity, Cursor, Claude Code, Codex, or another agent) that will continue the existing HireFlow repository. The agent must inspect the repository before acting, preserve working behavior, implement the platform incrementally, and prove each change with tests.
>
> Repository: https://github.com/rakibulhassan07/Hire_Flow

---

## 1. Product vision

HireFlow is a professional job marketplace and recruitment management platform, inspired by established portals such as BDJobs. It connects:

1. **Applicants / job seekers** — create professional profiles, manage resumes, discover jobs, apply, and track applications.
2. **Job providers / employers** — create and manage company profiles and job postings, review applicants, and manage recruitment stages.
3. **Administrators** — oversee users, employers, job postings, reports, moderation, and platform configuration.

The product must be a complete, responsive, secure recruitment platform—not merely a CRUD demonstration. Prioritize reliable recruitment workflows, clear user experience, data integrity, and maintainable code over adding many superficial features.

### Product principles

- Existing working authentication and account behavior must not be broken.
- The server is authoritative for identity, role, ownership, application status, and permissions.
- Applicants must never apply twice to the same job.
- A job provider may manage only its own company and job postings.
- An administrator has platform-wide moderation and management permissions.
- Public visitors can browse published, active jobs without logging in.
- Sensitive applicant information and resumes must not be exposed to unauthorized users.
- Every important workflow must have validation, authorization, error handling, and tests.
- Build in small, reviewable phases. Do not generate the entire application in one pass.

---

## 2. Repository baseline — inspect before changing

The repository currently uses:

| Area | Observed baseline |
|---|---|
| Build | Maven |
| Java | Java 21 |
| Spring Boot | 4.1.1 |
| Backend style | Conventional layered Spring MVC application |
| Persistence | Spring Data JPA / Hibernate |
| Database driver | PostgreSQL |
| Authentication | Spring Security, JWT, Google OAuth2 |
| Password hashing | BCrypt |
| Validation | Jakarta Bean Validation |
| Mapping | MapStruct |
| Main package | `com.example.hireflow` |
| API prefix | `/api/v1` |

### Existing source structure observed

```text
src/main/java/com/example/hireflow/
├── config/
│   └── SecurityConfig.java
├── controller/
│   ├── ApplicantController.java
│   ├── AuthController.java
│   ├── HealthController.java
│   └── UserController.java
├── dto/
│   ├── applicant/
│   ├── auth/
│   └── user/
├── entity/
│   ├── ApplicantProfile.java
│   ├── User.java
│   ├── UserAuthAccount.java
│   └── type/
├── exception/
├── mapper/
├── repository/
├── security/
│   ├── oauth2/
│   ├── CustomUserDetails.java
│   ├── CustomUserDetailsService.java
│   ├── JwtAuthenticationFilter.java
│   └── JwtService.java
└── service/
    ├── impl/
    ├── ApplicantService.java
    ├── AuthService.java
    └── UserService.java
```

The current repository includes a User entity with roles `APPLICANT`, `JOB_PROVIDER`, and `ADMIN`; account status; email verification; and linked authentication accounts. ApplicantProfile includes a headline, summary, location, expected salary, experience, availability, resume URL, portfolio URL, LinkedIn URL, and GitHub URL.

The repository does **not currently show** job, company, application, interview, saved-job, notification, or administrator-management domain modules. Treat these as planned work, not existing functionality.

### Mandatory baseline audit

Before implementing anything, the agent must:

1. Read the complete repository tree and all relevant source files.
2. Read `pom.xml`, `application.yml`, security configuration, JWT classes, OAuth2 classes, entities, DTOs, repositories, services, controllers, and tests.
3. Run the existing test suite and record the baseline result.
4. Run the application if environment variables and database access are available.
5. Inspect the actual database schema and existing records if a development database is available.
6. Identify existing API contracts and frontend integration assumptions.
7. Create a concise implementation inventory: existing, incomplete, missing, and risky.
8. Never assume that a feature exists just because it is described in this document.

Do not overwrite files or replace existing implementations merely to match a preferred template.

---

## 3. Non-negotiable technical decisions

### Backend

- Continue with Java 21 and the repository's Spring Boot version unless a compatibility issue is demonstrated and discussed first.
- Continue using Spring MVC, Spring Security, Spring Data JPA, Hibernate, PostgreSQL, Jakarta Validation, and MapStruct where appropriate.
- Use a conventional layered architecture: Controller → Service → Repository.
- Keep the current package root: `com.example.hireflow`.
- Do not convert the project into microservices or a modular-monolith architecture.
- Do not introduce a second persistence framework.
- Do not introduce Flyway or Liquibase without explicit approval. First inspect and document the current schema-management approach. Never rely on production `ddl-auto=update` as a deployment migration strategy.
- Keep secrets and credentials in environment variables. Never commit secrets.

### Frontend

The intended frontend is React. First inspect the repository to see whether a frontend exists in another directory or repository. If it does not exist, propose a separate `hireflow-frontend` application rather than mixing React files into the Spring Boot source tree.

Suggested frontend baseline (confirm before installing dependencies):
- React with TypeScript
- Vite
- React Router
- A consistent component system and responsive design tokens
- A typed API client
- Centralized authentication/session handling
- Form validation and accessible UI components

Do not assume a particular CSS framework or component library without checking existing work.

### Architecture

Use a clear layered structure, not an unnecessary architecture rewrite:

- `controller`: HTTP endpoints and request/response orchestration
- `dto`: request and response contracts
- `entity`: JPA entities
- `entity/type`: enums
- `repository`: persistence queries
- `service`: business interfaces and service implementations
- `mapper`: entity/DTO mapping
- `security`: authentication, authorization, JWT, OAuth2
- `config`: application configuration
- `exception`: domain exceptions and global error handling

Keep business rules in services, not controllers or entity setters. Avoid giant service classes. Introduce subpackages by domain only when the codebase becomes large enough to justify them.

---

## 4. User roles and authorization model

Use exactly these three roles:

| Role | Responsibility |
|---|---|
| `APPLICANT` | Job seeker |
| `JOB_PROVIDER` | Employer / recruiter |
| `ADMIN` | Platform administrator |

Do not add a separate `COMPANY`, `RECRUITER`, `SUPER_ADMIN`, or `MODERATOR` role unless the product owner explicitly requests it. Company is a business entity, not a user role.

### Registration rules

- Public registration must never allow the client to submit `ADMIN`.
- Define and enforce a safe public registration policy for applicant and job-provider accounts.
- The server assigns the allowed role; never trust a role supplied by the browser.
- If a user can choose between applicant and job provider during registration, validate that choice against an explicit allowlist.
- Admin accounts must be provisioned through a protected administrative process, not public registration.
- Prevent duplicate email accounts and normalize email addresses consistently.
- Passwords must be hashed with BCrypt; never store or log plaintext passwords.
- Google OAuth2 account linking must not silently grant elevated roles.

### Authorization matrix

| Capability | Public | Applicant | Job provider | Admin |
|---|---:|---:|---:|---:|
| Browse published jobs | Yes | Yes | Yes | Yes |
| View own profile | No | Yes | Yes | Yes |
| Manage applicant profile/resume | No | Yes | No | Controlled support |
| Save a job | No | Yes | No | No |
| Apply for a job | No | Yes | No | No |
| View own applications | No | Yes | No | Controlled support |
| Create/edit own company | No | No | Yes | Yes |
| Create/manage own jobs | No | No | Yes | Yes |
| Review applications to own jobs | No | No | Yes | Moderation/support |
| Manage all users/jobs | No | No | No | Yes |
| Moderate reported content | No | No | No | Yes |
| View platform analytics | No | Limited personal data | Own company data | Yes |

Enforce authorization at both route/method and service/domain levels where ownership matters. A hidden frontend button is not authorization.

### Ownership rules

- Derive the authenticated user ID from the security principal, not from a request body.
- For job-provider operations, verify that the requested company/job belongs to the authenticated provider.
- For applicant operations, verify that the application/profile belongs to the authenticated applicant.
- Return safe 403/404 responses without leaking another user's private data.
- Add tests for cross-user access attempts.

---

## 5. Functional scope

### 5.1 Authentication and account management

Preserve and improve the existing functionality:

- Applicant/job-provider registration according to the role policy.
- Email/password login.
- Google OAuth2 login.
- JWT-protected API access.
- Current-user endpoint.
- Account status and email verification.
- Password change and secure password reset.
- Logout/token invalidation strategy appropriate to the current JWT design.
- Optional refresh-token flow only after defining storage, rotation, revocation, and expiry.

Important: inspect the current OAuth2 success handler and frontend contract before changing it. The existing flow is a protected integration point. Do not casually replace its response format, redirect target, or token delivery mechanism. If a change is necessary, document the old and new contracts and update the frontend and tests together.

Security hardening to assess:
- CSRF configuration in relation to the actual token/cookie transport.
- CORS allowlist for known frontend origins.
- JWT expiry, signing-key strength, validation, and safe error handling.
- Rate limiting for login, registration, password reset, and verification.
- Avoid putting long-lived bearer tokens in unsafe browser storage.
- Do not log JWTs, passwords, OAuth secrets, or private resume links.

### 5.2 Applicant profile and resume

Extend the existing ApplicantProfile rather than creating a duplicate profile model.

Applicant capabilities:
- Create and update profile.
- Professional headline and summary.
- Contact and location details.
- Education history.
- Work experience.
- Skills and proficiency.
- Certifications and training.
- Projects and portfolio links.
- Resume upload, replacement, and deletion.
- Expected salary and availability.
- Profile completeness indicator.

Use child entities for repeatable structured sections such as education, experience, skills, and certifications when justified. Do not store a complex relational profile as one unvalidated JSON blob.

Resume requirements:
- Validate file type and size on the server.
- Use private object/file storage, not a public static directory.
- Store metadata and a storage key in the database, not the binary file itself.
- Use authorized download endpoints or short-lived signed URLs.
- Prevent path traversal and unsafe file names.
- Do not allow an employer to access a resume before the applicant has applied or otherwise granted permission.

### 5.3 Company / employer profiles

Create a Company entity owned by a JOB_PROVIDER user.

Suggested fields:
- id
- owner user reference
- company name
- unique slug
- description
- industry
- company size range
- website
- logo storage key/URL
- headquarters/location
- contact email and phone (with visibility policy)
- verification status
- createdAt / updatedAt

A provider may own one or more companies only if the product owner confirms that business rule. If the intended MVP is one company per provider, enforce that with a unique constraint. Do not guess silently.

Company verification should be an admin-controlled workflow. Do not present an unverified employer as verified.

### 5.4 Job management

Create a Job entity associated with a Company and the provider who owns it.

Suggested fields:
- id
- company
- createdBy / provider
- title
- slug
- description
- responsibilities
- requirements
- qualifications
- employment type
- workplace type (onsite, remote, hybrid)
- experience range
- salary range (minimum, maximum, currency, visibility)
- location
- category / industry
- required skills
- number of vacancies
- application deadline
- publication status
- moderation status
- publishedAt
- createdAt / updatedAt

Suggested job statuses:
- `DRAFT`
- `PENDING_REVIEW`
- `PUBLISHED`
- `PAUSED`
- `CLOSED`
- `REJECTED`

Define allowed status transitions in the service layer. A provider cannot publish a job that has been rejected or closed without satisfying the relevant rules. Expired jobs must no longer accept applications.

Features:
- Create, edit, preview, publish, pause, close, and archive own jobs.
- Public job listing and detail pages.
- Search by keyword, location, category, employment type, workplace type, and experience.
- Salary and date filters.
- Sorting and pagination.
- Related jobs (later phase).
- Admin moderation before publication if enabled.

Use database indexes for frequently filtered columns. Avoid loading every job and filtering in Java.

### 5.5 Job applications and recruitment pipeline

Create an Application entity connecting one applicant to one job.

Suggested fields:
- id
- job
- applicant user
- resume reference / snapshot
- cover letter
- answers to optional screening questions
- status
- appliedAt
- updatedAt
- withdrawnAt

Enforce a unique database constraint on (job_id, applicant_id). Application creation must be transactional and must verify:
- the current user is an applicant;
- the job exists and is accepting applications;
- the deadline has not passed;
- the applicant has not already applied;
- required resume/answers are present.

Suggested application statuses:
- `SUBMITTED`
- `UNDER_REVIEW`
- `SHORTLISTED`
- `INTERVIEW`
- `OFFERED`
- `HIRED`
- `REJECTED`
- `WITHDRAWN`

Define legal status transitions and record who changed the status, when, and optionally a reason. Applicants may view their own status but must not change employer-controlled review decisions. Providers may review only applications for jobs they own.

Provider workflow:
- View applications by job.
- Filter and sort applicants.
- View permitted applicant profile/resume details.
- Move applicants through the recruitment pipeline.
- Add private internal notes.
- Record interview schedules and outcomes.
- Send status notifications.

Applicant workflow:
- Apply with a selected resume and cover letter.
- View application history.
- Track current status and timeline.
- Withdraw an application if policy permits.
- Receive notifications when status changes.

### 5.6 Saved jobs and job alerts

Saved jobs:
- Applicant can save/unsave a job.
- Unique constraint on applicant + job.
- Do not allow saving deleted or inaccessible jobs.
- Provide a paginated saved-jobs list.

Job alerts (later phase):
- Applicants configure keyword, location, category, and frequency.
- Match only published jobs.
- Prevent duplicate alert deliveries.
- Provide unsubscribe and notification preferences.

### 5.7 Interviews and communication

Interview scheduling (after core applications):
- Application reference.
- Interview type (online, phone, onsite).
- Scheduled start/end and timezone.
- Meeting location/link with access control.
- Status (scheduled, rescheduled, cancelled, completed).
- Created by and audit timestamps.

Do not expose private meeting links to unrelated users. Notifications should be sent for scheduling, rescheduling, and cancellation.

A full real-time chat system is optional and must not delay the core recruitment workflow. If added, define conversation membership, message access, retention, abuse reporting, and notification rules first.

### 5.8 Notifications

Implement in-app notifications first, then email delivery.

Events:
- Application submitted.
- Application status changed.
- New application received.
- Job approved/rejected.
- Job deadline approaching.
- Interview scheduled/changed/cancelled.
- Employer verification result.

Requirements:
- Notification belongs to a recipient.
- Read/unread state and read timestamp.
- Paginated inbox.
- Never include sensitive resume content in email.
- Email delivery should be asynchronous and retryable.
- Avoid sending duplicate messages when a job is retried.

### 5.9 Admin console

Admin capabilities:
- Dashboard metrics.
- Search, view, suspend, reactivate, and manage users.
- Verify or reject companies.
- Review, approve, reject, pause, or remove job postings.
- Review user reports.
- View application/job activity at an appropriate support level.
- Manage categories and skills taxonomy.
- View audit logs.
- Configure platform-level settings.

Admin actions must be protected by `hasRole('ADMIN')` and audited. Never create public admin registration. Destructive actions should require confirmation and preferably use soft deletion or reversible status changes.

### 5.10 Search, filtering, and discovery

MVP: PostgreSQL-backed search with Spring Data JPA specifications or explicit repository queries, pagination, sorting, and indexes.

Potential future enhancement: PostgreSQL full-text search or a dedicated search engine only if scale and relevance justify it.

Search must:
- validate allowed sort fields;
- cap page size;
- use normalized filters;
- return only published and non-expired public jobs;
- avoid exposing private provider/applicant data;
- have tests for combined filters and pagination.

---

## 6. Recommended database model

This is a target design proposal, not a claim about existing tables. Inspect current entities and schema before creating or modifying tables.

Core entities:
1. `User` — existing; shared identity for all roles.
2. `UserAuthAccount` — existing; linked authentication provider accounts.
3. `ApplicantProfile` — existing; extend carefully.
4. `ApplicantEducation`
5. `ApplicantExperience`
6. `ApplicantSkill`
7. `ApplicantCertification`
8. `Resume`
9. `Company`
10. `JobCategory`
11. `Skill` (shared skill taxonomy, if useful)
12. `Job`
13. `JobSkill`
14. `Application`
15. `ApplicationStatusHistory`
16. `SavedJob`
17. `Interview`
18. `Notification`
19. `CompanyVerification` (or verification fields/history)
20. `JobReport` / `UserReport`
21. `AuditLog`

### Data integrity rules

- Use foreign keys and database unique constraints for invariants.
- Use `BigDecimal` for money, never float/double.
- Use explicit precision/scale for salary fields.
- Use UTC for persisted timestamps; use `Instant` or `OffsetDateTime` for time-sensitive events where appropriate.
- Use enums stored as strings.
- Add created/updated timestamps consistently.
- Add indexes for foreign keys, unique lookups, status filters, job search, and date ordering.
- Use optimistic locking (`@Version`) where concurrent updates are likely.
- Use transactions for multi-step operations.
- Avoid eager loading large object graphs; use lazy relations and DTO projections.
- Do not serialize JPA entities directly from controllers.
- Avoid cascading deletes that could erase application history or audit evidence.
- Define soft-delete/retention policy for users, companies, jobs, and resumes.
- Do not store uploaded resume binaries in PostgreSQL unless explicitly justified.

### Important constraints

- One application per applicant per job.
- One saved-job record per applicant per job.
- Unique company slug.
- Unique job slug (globally or within company—choose and enforce consistently).
- Email unique after normalization.
- A company must have a valid provider owner.
- A job must have a valid company and provider ownership relationship.
- Application status history must be append-only from normal user workflows.

---

## 7. API conventions

Use versioned REST endpoints under `/api/v1`.

### Response conventions

Use consistent JSON contracts. Example success response:

```json
{
  "data": {
    "id": 101,
    "title": "Backend Engineer"
  },
  "message": "Job created successfully",
  "timestamp": "2026-01-01T10:00:00Z"
}
```

For paginated endpoints, return content plus page metadata. Use a consistent error format, ideally based on Spring Problem Details (`ProblemDetail`) or an established project-wide equivalent.

Never expose:
- password hashes;
- JWT signing secrets;
- OAuth client secrets;
- internal stack traces;
- private resume storage keys;
- another user's private contact details;
- internal moderation notes.

### Suggested endpoint map

#### Authentication and users
- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- Existing Google OAuth2 entry point (preserve the configured flow)
- `GET /api/v1/users/me`
- `PATCH /api/v1/users/me`
- `POST /api/v1/auth/forgot-password`
- `POST /api/v1/auth/reset-password`
- `POST /api/v1/auth/verify-email`

#### Applicant
- `GET /api/v1/applicants/me/profile`
- `PUT /api/v1/applicants/me/profile`
- `GET /api/v1/applicants/me/resumes`
- `POST /api/v1/applicants/me/resumes`
- `DELETE /api/v1/applicants/me/resumes/{resumeId}`
- `GET /api/v1/applicants/me/applications`
- `POST /api/v1/applicants/me/applications`
- `GET /api/v1/applicants/me/applications/{applicationId}`
- `POST /api/v1/applicants/me/applications/{applicationId}/withdraw`
- `GET /api/v1/applicants/me/saved-jobs`
- `PUT /api/v1/applicants/me/saved-jobs/{jobId}`
- `DELETE /api/v1/applicants/me/saved-jobs/{jobId}`

#### Public jobs
- `GET /api/v1/jobs`
- `GET /api/v1/jobs/{jobIdOrSlug}`
- `GET /api/v1/jobs/categories`
- `GET /api/v1/companies/{companySlug}`

#### Job provider
- `POST /api/v1/provider/companies`
- `GET /api/v1/provider/companies`
- `PUT /api/v1/provider/companies/{companyId}`
- `POST /api/v1/provider/jobs`
- `GET /api/v1/provider/jobs`
- `GET /api/v1/provider/jobs/{jobId}`
- `PUT /api/v1/provider/jobs/{jobId}`
- `POST /api/v1/provider/jobs/{jobId}/publish`
- `POST /api/v1/provider/jobs/{jobId}/close`
- `GET /api/v1/provider/jobs/{jobId}/applications`
- `PATCH /api/v1/provider/applications/{applicationId}/status`
- `POST /api/v1/provider/applications/{applicationId}/interviews`

#### Notifications
- `GET /api/v1/notifications`
- `PATCH /api/v1/notifications/{notificationId}/read`
- `PATCH /api/v1/notifications/read-all`

#### Admin
- `GET /api/v1/admin/dashboard`
- `GET /api/v1/admin/users`
- `PATCH /api/v1/admin/users/{userId}/status`
- `GET /api/v1/admin/companies/pending`
- `PATCH /api/v1/admin/companies/{companyId}/verification`
- `GET /api/v1/admin/jobs/pending`
- `PATCH /api/v1/admin/jobs/{jobId}/moderation`
- `GET /api/v1/admin/reports`
- `GET /api/v1/admin/audit-logs`

These are proposed contracts. Check existing routes and naming before implementation; do not duplicate or break current endpoints. Use HTTP methods and status codes correctly. Use DTOs for every external request/response.

---

## 8. Frontend experience and design requirements

Build a polished, consistent, responsive recruitment portal.

### Public experience
- Home page with a clear search hero.
- Featured/recent jobs.
- Job categories and trusted companies.
- Search results with filters, sort, and pagination.
- Job detail with company information, salary visibility rules, requirements, deadline, and apply CTA.
- Login and registration.
- About/help/contact and legal pages as appropriate.

### Applicant dashboard
- Overview of profile completeness and recent activity.
- Profile editor.
- Resume manager.
- Saved jobs.
- Application history and status timeline.
- Notifications.
- Account settings.

### Job-provider dashboard
- Company profile and verification state.
- Job posting wizard/editor.
- Job list with draft/published/closed states.
- Applicant pipeline and applicant detail.
- Interview management.
- Recruitment activity metrics.

### Admin dashboard
- Platform summary.
- User and company management.
- Job moderation queue.
- Reports and audit history.

### UX quality bar
- Mobile-first responsive layout.
- Accessible labels, keyboard navigation, focus states, and contrast.
- Loading, empty, success, validation, and error states for every major screen.
- Confirmation before destructive actions.
- No fake metrics or hardcoded production data.
- Use realistic seed data only in development.
- Do not expose controls that the current user's role cannot use.
- Keep a consistent design system: spacing, typography, colors, buttons, forms, tables, dialogs, badges, and navigation.

---

## 9. Testing and quality requirements

Every feature must include appropriate tests.

### Backend tests
- Unit tests for business rules and status transitions.
- Repository tests for constraints and queries.
- Controller/API tests for request validation and response contracts.
- Security tests for unauthenticated, wrong-role, and wrong-owner access.
- Integration tests for registration/login and OAuth-sensitive behavior where feasible.
- Tests for duplicate applications and saved jobs.
- Tests for job deadline and publication rules.
- Tests for resume access control.
- Tests for admin-only operations.
- Tests for pagination, filtering, and sorting.

Use the existing test framework and project conventions. Prefer deterministic tests and isolated test data. Do not weaken or delete a failing test just to get a green build.

### Frontend tests
- Component and form validation tests.
- Route protection by role.
- API error/loading state tests.
- Critical end-to-end flows: register/login, browse jobs, apply, create job, review applicant.

### Required verification after each task
Run the relevant tests and then the full backend build, for example:

```bash
./mvnw test
./mvnw clean verify
```

Run frontend lint, type-check, tests, and production build when a frontend exists.

Report exact commands and results. If a test cannot run because a database or secret is unavailable, state that clearly; do not claim it passed.

---

## 10. Security, privacy, and operational requirements

- Validate all input on the server.
- Enforce least privilege and ownership checks.
- Use parameterized repository queries; avoid unsafe dynamic SQL.
- Configure CORS for known origins only.
- Revisit CSRF based on whether authentication uses Authorization headers or cookies.
- Apply rate limits to authentication and abuse-prone endpoints.
- Use secure, HttpOnly, SameSite cookies if cookies are used for tokens.
- Keep access tokens short-lived and define refresh/revocation behavior before implementing it.
- Use strong environment-provided signing keys.
- Never commit `.env`, credentials, private keys, or real user data.
- Limit file upload size and validate actual file content, not just the extension.
- Keep resumes private and use authorization-controlled access.
- Add audit records for admin actions, job moderation, company verification, and application status changes.
- Avoid logging personal data unnecessarily.
- Define retention and account deletion behavior.
- Add health/readiness checks without exposing sensitive configuration.
- Use structured logs and production-safe error responses.

---

## 11. Delivery roadmap — implement in phases

Do not start all phases at once. Finish and verify each phase before moving on.

### Phase 0 — Repository audit and stabilization
- Inspect all source and configuration.
- Run baseline tests/build.
- Document current API routes and auth flow.
- Identify security gaps and incomplete code.
- Confirm frontend location and database setup.
- Deliver an audit report and proposed file plan.

**Exit criteria:** no code rewrite; baseline and risks documented; owner approves any breaking changes.

### Phase 1 — Identity, authentication, and authorization
- Stabilize registration and role assignment.
- Secure user endpoints and admin provisioning.
- Preserve Google OAuth2 and JWT integration.
- Complete current-user/account operations.
- Add authorization and ownership tests.

**Exit criteria:** all three roles work; public registration cannot create admins; cross-user access tests pass.

### Phase 2 — Applicant profile and resume
- Complete structured profile sections.
- Add secure resume storage/access.
- Add profile completeness and validation.
- Test private document access.

**Exit criteria:** applicant can maintain a complete profile and safely manage resumes.

### Phase 3 — Company and employer onboarding
- Company entity and provider ownership.
- Company profile CRUD.
- Verification workflow.
- Admin verification controls.

**Exit criteria:** provider can manage only their own company; admin can verify/reject.

### Phase 4 — Job posting and public discovery
- Job entity, categories, skills.
- Job lifecycle and moderation.
- Public job search/detail/filtering.
- Provider job dashboard APIs.

**Exit criteria:** providers can manage own jobs; public users see only eligible published jobs.

### Phase 5 — Applications and recruitment pipeline
- Application entity and unique constraint.
- Apply/withdraw.
- Provider applicant list and status transitions.
- Application history and audit trail.

**Exit criteria:** no duplicate applications; ownership and status transition tests pass end-to-end.

### Phase 6 — Saved jobs, notifications, and interviews
- Saved jobs.
- In-app notifications.
- Asynchronous email.
- Interview scheduling and timeline.

**Exit criteria:** all relevant events generate correct, non-duplicated notifications.

### Phase 7 — Admin console and reporting
- Admin dashboard.
- User/job/company moderation.
- Reports and audit logs.
- Basic platform analytics.

**Exit criteria:** admin operations are role-protected and audited.

### Phase 8 — Frontend integration and UX completion
- Public pages.
- Applicant dashboard.
- Provider dashboard.
- Admin dashboard.
- Responsive and accessible states.
- API integration and end-to-end testing.

**Exit criteria:** critical user journeys work in the browser against the real backend.

### Phase 9 — Production readiness
- Environment profiles and secret management.
- Database backup and migration/release strategy.
- Logging, health checks, monitoring.
- Rate limits and security review.
- CI pipeline.
- Deployment documentation.

**Exit criteria:** reproducible build, tested deployment procedure, no committed secrets, documented operational checks.

---

## 12. Agentic AI execution protocol

The coding agent must behave like a careful senior engineer, not an uncontrolled code generator.

### Before every task

1. Restate the exact task and acceptance criteria.
2. Inspect the relevant existing files.
3. Trace the request through controller, DTO, service, repository, entity, and security.
4. Identify compatibility risks and affected endpoints.
5. Propose the smallest safe implementation plan.
6. List files expected to change.
7. Check whether a database/schema change is needed.

### While implementing

- Make one coherent change at a time.
- Reuse existing conventions and code where sound.
- Do not create duplicate entities, DTOs, services, or endpoints.
- Do not change unrelated modules.
- Do not replace the authentication mechanism.
- Do not change the OAuth2 success contract without explicit approval.
- Do not remove existing working features.
- Do not add dependencies without explaining why.
- Do not invent repository files, test results, endpoints, or database state.
- Do not use placeholder implementations for production-critical behavior.
- Do not silently change roles, business rules, or API contracts.
- Use transactions for multi-step business operations.
- Add tests with the implementation, not as an afterthought.
- Keep secrets out of source code and generated logs.

### After every task

Return a concise implementation report containing:

1. **Completed:** what was implemented.
2. **Files changed:** exact paths and purpose.
3. **Database changes:** entities, fields, indexes, constraints.
4. **API changes:** methods, paths, authorization, request/response behavior.
5. **Security:** role and ownership rules enforced.
6. **Tests:** exact commands and pass/fail results.
7. **Manual verification:** steps the developer should perform.
8. **Known limitations:** anything not completed.
9. **Next task:** one recommended next step.

Do not mark a phase complete until its exit criteria are evidenced by code and tests.

### Stop and ask the owner before

- Changing the OAuth2 login/token/redirect contract.
- Changing role names or registration policy.
- Replacing PostgreSQL or the persistence approach.
- Introducing microservices, a modular monolith, Flyway, or Liquibase.
- Making a breaking API change.
- Deleting existing data or performing destructive schema operations.
- Choosing a paid third-party service or committing to a hosting provider.
- Adding AI-based automated rejection/ranking of applicants.
- Changing resume visibility or applicant privacy rules.

---

## 13. Definition of done

A feature is complete only when:

- Its business requirements are implemented.
- Request validation and error handling exist.
- Role authorization and record ownership are enforced.
- Database constraints protect important invariants.
- DTOs prevent accidental exposure of internal fields.
- Tests cover success, failure, and unauthorized cases.
- Existing features still work.
- The application builds successfully.
- API documentation is updated.
- Frontend states are implemented when applicable.
- The implementation report identifies any remaining limitations.

A phase is complete only when all of its exit criteria are satisfied. A generated class or a successful compile alone does not prove a feature is complete.

---

## 14. First prompt to give your coding agent

Paste the following prompt after adding this specification to the repository:

```text
You are the senior software engineer responsible for continuing HireFlow.

Read AGENTIC_AI_BUILD_SPEC.md completely. Then inspect the entire existing repository before writing or modifying any code.

This is an existing Java 21 + Spring Boot 4.1.1 + Spring Security + JWT + Google OAuth2 + PostgreSQL application. Do not rebuild it from scratch.

Your first task is PHASE 0 ONLY: repository audit and stabilization.

1. Inspect the complete source tree, configuration, dependencies, entities, DTOs, controllers, services, repositories, security classes, and tests.
2. Run the current test suite/build and report the exact result.
3. Document the existing API endpoints and actual authentication/OAuth2 behavior from source code.
4. Identify missing recruitment domains and security/authorization gaps.
5. Check whether a frontend exists and identify its technology if present.
6. Check database configuration and schema-management behavior.
7. Create a feature inventory with Existing / Incomplete / Missing / Risk status.
8. Propose a phased implementation plan with exact files likely to change in Phase 1.
9. Do not implement Phase 1 or any feature yet.
10. Do not delete, rewrite, or replace existing code.

Important:
- Preserve the existing Google OAuth2 and JWT flow.
- Keep exactly APPLICANT, JOB_PROVIDER, and ADMIN as the roles.
- Keep the conventional layered Spring MVC architecture.
- Do not introduce microservices, modular monolith, Flyway, or Liquibase without approval.
- Never claim a feature or test exists unless you verify it.

Finish with an evidence-based Phase 0 audit report and wait for approval before coding.
```

---

## 15. Product success criteria

HireFlow should ultimately allow a complete journey:

1. An applicant registers or signs in.
2. The applicant completes a professional profile and uploads a resume.
3. A job provider registers, creates a company profile, and completes verification.
4. The provider creates and publishes a job.
5. A visitor discovers the job through search and filters.
6. An applicant applies once, using a resume and cover letter.
7. The provider reviews the application and advances its status.
8. The applicant tracks the recruitment progress.
9. Interview scheduling and notifications keep both parties informed.
10. An administrator can moderate the platform and audit important actions.

**The priority is a trustworthy, fully working recruitment lifecycle.** Advanced AI recommendations, resume matching, analytics, and chat can be introduced after the core platform is secure and reliable.


---

## 16. Neon PostgreSQL deployment and migration specification

This section extends the existing PostgreSQL design. **Neon is a managed PostgreSQL hosting platform, not a database-engine replacement.** Continue using PostgreSQL, the PostgreSQL JDBC driver, Spring Data JPA, and Hibernate. Do not introduce a Neon-specific ORM or rewrite persistence code.

### 16.1 Target environments

Keep environments isolated:

| Environment | Database target | Purpose |
|---|---|---|
| Local development | Existing local PostgreSQL | Developer work and safe experiments |
| Neon development | Dedicated Neon development branch/database | Remote integration testing |
| Neon staging (recommended) | Separate Neon branch/database | Release verification |
| Neon production | Protected production branch/database | Real users and live data |

Never point local tests, seeders, destructive scripts, or agent experiments at production. Use separate credentials for each environment. Prefer Neon branches for isolated development and staging. Confirm the selected Neon project, branch, database, and role before any database write.

The agent must not create, delete, reset, restore, or promote Neon branches on the owner's behalf unless explicitly instructed. Branching is a safety boundary, not permission to access production.

### 16.2 Connection string handling

Obtain credentials from the Neon Console's **Connect** dialog. Do not invent hostnames, database names, usernames, or passwords.

Neon provides:
- A pooled endpoint whose hostname includes `-pooler`.
- A direct endpoint whose hostname does not include `-pooler`.

Use the pooled endpoint for normal application traffic when appropriate. Neon uses PgBouncer transaction pooling; session-level state does not persist between transactions. Use the direct endpoint for schema operations, database dumps/restores, and other operations requiring a stable PostgreSQL session.

Spring Boot requires a JDBC URL, not a raw libpq URL. Convert the Neon connection details to the PostgreSQL JDBC form while preserving the actual host, database, and required SSL setting. A typical shape is:

```text
jdbc:postgresql://<NEON_HOST>/<DATABASE>?sslmode=require
```

The application must continue to read credentials from environment variables. Do not paste real Neon credentials into source code, documentation, tests, screenshots, commit messages, or agent prompts.

Recommended environment variable contract:

```dotenv
# Normal runtime application connection (pooled Neon endpoint is preferred)
DB_URL=jdbc:postgresql://<NEON_POOLER_HOST>/<DATABASE>?sslmode=require
DB_USERNAME=<NEON_ROLE>
DB_PASSWORD=<NEON_PASSWORD>

# Separate direct connection, reserved for owner-approved schema/data operations
DB_DIRECT_URL=jdbc:postgresql://<NEON_DIRECT_HOST>/<DATABASE>?sslmode=require
```

The actual project currently uses `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in `src/main/resources/application.yml`. Preserve those names unless a documented reason requires a coordinated change. `DB_DIRECT_URL` is an optional operational variable and must never silently replace the runtime datasource.

Do not commit `.env`. Ensure `.env`, local secret files, database dumps, and credential-bearing files are excluded by `.gitignore`. If a credential is ever committed or exposed, tell the owner to rotate it; deleting the visible text from a later commit is not sufficient.

### 16.3 Spring Boot configuration requirements

The agent must first inspect the current configuration and confirm compatibility with the actual schema. Do not blindly replace the current configuration.

For a production-like Neon profile:
- Keep the PostgreSQL JDBC driver and Spring Data JPA.
- Use the environment-based datasource variables.
- Require TLS with `sslmode=require`.
- Use a bounded HikariCP pool sized for the selected Neon compute and expected application instances; do not choose a large pool by guesswork.
- Set `spring.jpa.open-in-view=false`.
- Disable SQL statement logging in production.
- Do not expose datasource URLs, credentials, SQL parameters containing personal data, or secrets in logs.
- After schema reconciliation, use `spring.jpa.hibernate.ddl-auto=validate` (or a stricter approved setting) rather than allowing production startup to mutate the schema.
- Keep development-only settings isolated in a development profile.
- Add connection and readiness checks that do not reveal credentials or internal configuration.

The current repository has `ddl-auto: update` and `show-sql: true`. Treat both as findings to address during the database stabilization task. Do not switch to `validate` until the agent has compared all existing JPA mappings with the target Neon schema and verified the schema is compatible. Never run `create`, `create-drop`, or destructive schema reset against a database containing data.

### 16.4 Connection pooling rules

Neon's pooled endpoint uses PgBouncer in transaction mode. The agent must:
- Use the pooler for ordinary web application traffic when connection scaling benefits the deployment.
- Keep transactions short and always use Spring's transaction boundaries correctly.
- Avoid relying on connection/session state that must survive across transactions.
- Avoid application logic that assumes temporary tables, session-level `SET` values, session advisory locks, or `LISTEN/NOTIFY` will persist on a pooled connection.
- Use a direct endpoint for schema changes, `pg_dump`, `pg_restore`, and operations requiring session affinity.
- Tune HikariCP `maximum-pool-size`, timeouts, and idle settings according to Neon limits and the number of application instances. Do not simply maximize the pool.
- Test application startup, normal reads/writes, transaction rollback, and concurrent requests against the selected endpoint.

If a connection issue occurs, inspect the actual JDBC URL shape (without printing its password), TLS, database/role selection, pooler suffix, Neon compute state, and connection limits. Do not solve connection errors by disabling SSL.

### 16.5 Local PostgreSQL to Neon data migration

The agent must distinguish **schema creation** from **data migration**. Do not assume the local database contains only disposable data.

Before any migration:
1. Ask the owner which local PostgreSQL database is authoritative and which Neon branch/database is the target.
2. Confirm whether the Neon target is empty or already contains data.
3. Inspect and report local PostgreSQL version, database name, schema, extensions, tables, constraints, indexes, sequences, and approximate row counts.
4. Inspect the Neon target using read-only queries.
5. Compare local and Neon schemas and report conflicts.
6. Create a backup of the local source.
7. Use a dedicated Neon development/staging branch for the first migration rehearsal.
8. Obtain explicit owner approval before importing, overwriting, truncating, dropping, or replacing any target data.

Use PostgreSQL-native tools where suitable:
- `pg_dump` against the local source.
- `pg_restore` or `psql` against the Neon **direct** endpoint.
- Use SSL and avoid placing passwords directly in shell history or process arguments. Prefer a protected `.pgpass` file or a short-lived environment mechanism with restrictive file permissions.
- Do not use the pooled endpoint for dump/restore operations.
- Do not commit database dump files to Git.

After import, verify:
- Table and schema inventory.
- Row counts for each migrated table.
- Primary keys, foreign keys, unique constraints, and indexes.
- Sequence/identity values are ahead of imported IDs.
- Enum/check constraints and extensions.
- Timezone and timestamp behavior.
- Representative reads and writes through the Spring Boot application.
- Referential integrity and application login behavior.
- No secrets or private user data were accidentally copied into logs or Git.

Provide a migration report with source, target, commands (redacted), backup location, counts, validation queries, discrepancies, and owner approval. Do not claim migration success based only on a successful `pg_restore` exit code.

### 16.6 Schema change policy without an approved migration framework

The repository currently has no Flyway or Liquibase dependency, and the owner has not approved either. Do not add one without asking.

Until the owner approves a migration framework:
- Inspect the existing schema and JPA mappings before each schema change.
- Prepare a versioned, reviewed SQL change script under `docs/database/changes/` (or another agreed repository location).
- Include the purpose, affected tables, preconditions, SQL, rollback/recovery notes, and post-change verification queries.
- Maintain `docs/database/SCHEMA_CHANGELOG.md` with applied change identifiers and environment/date, without secrets.
- Present the SQL and expected impact to the owner before applying it to Neon.
- Apply schema changes using the direct Neon endpoint, in the approved environment only.
- Verify the resulting schema and run the relevant tests.
- Never rely on production `ddl-auto=update` as a migration system.

If the project owner later approves Flyway or Liquibase, propose a separate adoption plan, baseline strategy, and reconciliation of the already-existing schema before adding dependencies. Never initialize a migration tool against a populated database without a reviewed baseline plan.

### 16.7 Neon branches, backup, and recovery

- Use separate Neon branches for development/staging where available.
- Never treat a branch as a substitute for an independently verified backup.
- Before risky schema/data operations, confirm the available recovery mechanism and retention window in the owner's Neon plan.
- Before a production release, document backup/export and recovery steps.
- Do not run point-in-time restore, branch reset, branch deletion, or production promotion without explicit owner approval.
- A restore can overwrite data and schema; verify the intended target and recovery point before the owner performs it.
- Record the last successful backup/export and a tested recovery procedure in release notes.

### 16.8 Database security and operational checks

- Use a least-privilege application database role; do not use an owner/admin role for normal runtime access when a restricted role is feasible.
- Keep development, staging, and production credentials separate.
- Rotate credentials after accidental exposure.
- Restrict access to Neon projects and branches.
- Do not return database exceptions, SQL, hostnames, or credentials to API clients.
- Monitor connection saturation, query latency, compute usage, and failed connections.
- Add indexes based on actual query patterns and verify query plans for important search endpoints.
- Use transactions for multi-step business operations and constraints for invariants.
- Test concurrent application submissions and other race-prone workflows against PostgreSQL, not only an in-memory substitute.

### 16.9 Neon acceptance checklist

The database integration task is complete only when all applicable checks are evidenced:

- [ ] Neon project, branch, database, and role are confirmed by the owner.
- [ ] Runtime configuration uses environment variables and SSL.
- [ ] Application starts against the intended Neon development/staging target.
- [ ] No credentials are committed or printed.
- [ ] Existing local PostgreSQL behavior remains available through a separate profile/configuration when required.
- [ ] Schema differences are documented and reconciled.
- [ ] Production schema auto-mutation is disabled after reconciliation.
- [ ] Pooled runtime connection and direct schema-operation connection are correctly separated where both are used.
- [ ] Read/write, transaction rollback, and concurrency tests pass.
- [ ] Data migration, if requested, has backup, approval, row-count, sequence, and integrity verification.
- [ ] Recovery and operational notes are documented.
- [ ] No production data was modified without explicit approval.

---

## 17. Neon-aware first task prompt

Use this updated prompt for the coding agent's first session:

```text
You are the senior engineer continuing the existing HireFlow repository.

Read AGENTS.md and docs/AGENTIC_AI_BUILD_SPEC.md completely before taking action.

This is an existing Java 21 + Spring Boot 4.1.1 + Spring Security + JWT + Google OAuth2 + Spring Data JPA + PostgreSQL application. The owner intends to use Neon as the hosted PostgreSQL provider. Neon is still PostgreSQL: do not replace the database engine, rewrite persistence, or rebuild the application.

FIRST TASK: PHASE 0 AUDIT ONLY. Do not implement features or modify the database.

1. Inspect the complete repository and all relevant source/configuration/tests.
2. Verify the actual auth, JWT, Google OAuth2, registration, role, and API behavior from code.
3. Run the existing tests/build and report exact output.
4. Inventory entities, repositories, schema assumptions, and existing database configuration.
5. Inspect application.yml. Specifically report the risks of ddl-auto=update and show-sql=true.
6. Confirm the project currently uses DB_URL, DB_USERNAME, and DB_PASSWORD.
7. Prepare a Neon connection plan that distinguishes pooled runtime URL from direct schema-operation URL. Do not ask the owner to paste secrets into chat.
8. Do not connect to, modify, migrate, reset, or seed any Neon database during this audit.
9. Do not assume the local PostgreSQL database is empty or disposable.
10. Do not add Flyway, Liquibase, microservices, or a modular monolith.
11. Preserve JWT authentication, the current Google OAuth2 success contract, and exactly APPLICANT, JOB_PROVIDER, ADMIN.
12. Keep the conventional layered Spring MVC architecture.
13. Identify missing job, company, application, interview, notification, and admin modules.
14. Produce a phased plan with exact files, database changes, API changes, security checks, and tests.
15. Stop after the audit and wait for owner approval.

Never invent files, endpoints, schema state, test results, or successful database operations.
```
