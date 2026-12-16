# HireFlow — Phase 0 Baseline API & Auth Contract

> **Purpose:** Preserve all existing working endpoints, DTOs, roles, and Google OAuth2 behavior verified from source code before making Phase 1+ changes.

---

## 1. Existing Endpoints Inventory

| Method | Path | Current Security | Status | Notes / Phase 1 Action |
|---|---|---|---|---|
| `GET` | `/api/v1/health` | `permitAll()` (added in Phase 0) | Working | Returns `"HireFlow backend is running"` |
| `POST` | `/api/v1/auth/login` | `permitAll()` | Working | Accepts `LoginRequest(email, password)`, returns `LoginResponse(accessToken, "Bearer", userId, email, role)` |
| `GET` | `/oauth2/**`, `/login/**` | `permitAll()` | Working | Google OIDC login → `CustomOAuth2UserService` → `OAuth2AuthenticationSuccessHandler` |
| `POST` | `/api/v1/users` | Authenticated (no role check!) | **Risk** | Allows any authenticated user to create `ADMIN`; lock down to `ADMIN` in Phase 1 & add `POST /api/v1/auth/register` |
| `GET` | `/api/v1/users` | Authenticated (no role check!) | **Risk** | Lock down to `hasRole('ADMIN')` in Phase 1 |
| `GET` | `/api/v1/users/{id}` | Authenticated (no role/owner check!) | **Risk** | Lock down to `hasRole('ADMIN')` in Phase 1 |
| `PUT` | `/api/v1/users/{id}` | Authenticated (no role/owner check!) | **Risk** | Allows role/status self-escalation; lock down to `hasRole('ADMIN')` in Phase 1 |
| `DELETE` | `/api/v1/users/{id}` | Authenticated (no role check!) | **Risk** | Lock down to `hasRole('ADMIN')` in Phase 1 |
| `GET` | `/api/v1/users/me` | Authenticated | Working | Returns `UserResponse` for authenticated principal |
| `POST` | `/api/v1/applicants/me/profile` | `hasRole('APPLICANT')` | Working | Creates 1:1 `ApplicantProfile` for current user |
| `GET` | `/api/v1/applicants/me/profile` | `hasRole('APPLICANT')` | Working | Returns `ApplicantProfileResponse` for current user |
| `PUT` | `/api/v1/applicants/me/profile` | `hasRole('APPLICANT')` | Working | Updates `ApplicantProfile` for current user |
| `DELETE` | `/api/v1/applicants/me/profile` | `hasRole('APPLICANT')` | Working | Deletes `ApplicantProfile` for current user |

---

## 2. Preserved Google OAuth2 Contract

- **Entry & Service:** `CustomOAuth2UserService` (`OAuth2UserService<OidcUserRequest, OidcUser>`):
  - Extracts `email`, `givenName`, `familyName`, `sub` from Google OIDC user.
  - If `User` does not exist for `email`, creates a new `User` with `RoleType.APPLICANT`, `AccountStatus.ACTIVE`, `emailVerified = true`.
  - Links `UserAuthAccount(provider = GOOGLE, providerUserId = sub, providerEmail = email)`.
- **Success Handler:** `OAuth2AuthenticationSuccessHandler`:
  - Generates a JWT via `JwtService.generateToken(new CustomUserDetails(user))`.
  - Writes HTTP `200 OK` `application/json` body: `{"token": "<jwt>"}`.
  - **Protected Integration Point:** Do not alter this response format or redirect target without explicit owner approval (Section 5.1 & Section 12 of `AGENTIC_AI_BUILD_SPEC.md`).

---

## 3. Preserved JWT Contract

- **Claims:** `sub` = `user.email`, `userId` = `user.id`, `role` = `user.role.name()`, `iat`, `exp` (`jwt.expiration = 900000` ms = 15 minutes).
- **Transport:** `Authorization: Bearer <token>` header parsed by `JwtAuthenticationFilter`.
- **Phase 1 Fixes Queued:**
  1. Enforce `userDetails.isEnabled()` and `userDetails.isAccountNonLocked()` inside `JwtAuthenticationFilter` and `AccountStatus.ACTIVE` inside `OAuth2AuthenticationSuccessHandler`.
  2. Normalize emails (`trim().toLowerCase(Locale.ROOT)`) consistently across auth/user lookups.
  3. Add `tokenVersion` check to support logout/password-reset invalidation.
