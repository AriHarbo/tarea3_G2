# ASC WEB — Tarea 3 / G2 — API contract

**Version:** 0.2 — 2026-12-17  
**Status:** Persona 1 implementation baseline. Authentication, authorization, session, establishments and emission points are implemented and manually tested in the local environment. The remaining four masters retain the proposed group contract until their owners confirm the actual implementation. Final team integration and Docker startup are not certified by this document.

## 1. General conventions

- Base path: `/api/v1`. JSON requests and responses; UTF-8.
- JSON properties use camelCase; database columns retain snake_case. Source identifiers and comments are in English. UUIDs are serialized as strings.
- Dates and timestamps use ISO 8601 when exposed. Audit timestamps are set by the server; audit actors come from the authenticated username, never from the client.
- Existing PostgreSQL database `asc_dev_2`, tenant schema `tenant_risoflin`. The implemented masters use JDBC with named parameters. No migrations or schema modifications; `ddl-auto: none` or `validate`.
- Master queries and mutations are scoped to the authenticated company. Client-provided company, tenant, user and permission fields are not authorization inputs. Do not use client-provided tenant values as SQL identifiers.
- Trim text before validation. Validate references against the authenticated company; references used on creation/update must be active and not logically deleted. Use an allowlist for SQL sorting, not raw user input.
- Keep the existing template and its `NotationExample` conventions. Backend packages use `api`, `application`, `domain` and `infrastructure` layers; the React frontend reuses a shared API client and layout.

## 2. Authentication and session

### 2.1 Token validation and authorization

Protected API requests use `Authorization: Bearer <JWE>`. The token contains an RS256-signed JWT encrypted as JWE (direct encryption, `dir`, with `A256GCM`). The backend decrypts and verifies the token, checks the allowed algorithms, issuer `ascweb`, scope `TENANT`, tenant `risoflin`, expiration and required claims, and validates the user/company and permissions against the database.

Signed claims: `iss`, `scope`, `sub`, `username`, `jti`, `iat`, `exp`, `tenant`, `company_id`, `permissions`, `modules`.

Permissions are restricted to the intersection of token claims and current database grants. The authorization layer requires the relevant module and resource read permission, plus the action permission for mutations. The current database-backed module resolution is derived from permission grants; an independent company-module entitlement source and the general semantics of null-company role assignments still require group verification. Do not treat an arbitrary null-company role as globally authorized.

Private signing material and the JWE encryption key remain outside the frontend and source control. No login or token refresh is implemented for this task. Missing, expired, altered or otherwise invalid tokens are rejected with HTTP 401; valid sessions without sufficient resource permissions receive HTTP 403 for protected resource operations.

### 2.2 Session endpoint

`GET /api/v1/session` — HTTP 200 for a valid authenticated session, including a session without resource permissions.

Example response (permissions abbreviated):

```json
{
  "username": "admin",
  "modules": ["configuration", "accounting"],
  "permissions": [
    "configuration.establishments.read",
    "configuration.establishments.create",
    "configuration.establishments.update",
    "configuration.establishments.delete"
  ]
}
```

The actual response contains `username`, `modules` and `permissions`; it does not contain nested `user` or `company` objects, private keys, or the token. The tested administrator session returned 20 G2 permissions.

The frontend loads the real session through `fetchSession()` and `useSession()`. An invalid session blocks access instead of granting a demo identity. Menu options without read permission are disabled; restricted routes are guarded and unavailable CRUD actions are disabled. The backend independently enforces every API permission.

### 2.3 Local test configuration and startup

- `backend/.env`: database configuration, token configuration, one active `TEST_TOKEN`, and required encryption/verification configuration.
- `backend/.env.tokens`: `TOKEN_ADMIN`, `TOKEN_EDITOR`, `TOKEN_READER`, `TOKEN_NO_PERMISSIONS`, `TOKEN_NO_READ`, `TOKEN_EXPIRED`, `TOKEN_TAMPERED`.
- Keep these files and `.env.keys` out of Git. Commit only placeholder values in `.env.example`.
- The implemented React `apiClient.ts` obtains the opaque test token from browser storage (`asc.token`) or, if absent, `VITE_API_TOKEN`. It sends the token in the Authorization header. For local development, Vite proxies `/api` to `http://localhost:8080` without replacing the header.
- Start the frontend at `http://localhost:5173` with the configured test token; the backend runs on port 8080. The configured CORS origin must match the browser origin. `127.0.0.1` and `localhost` are different origins; the local POST 403 issue was resolved by using `localhost`.
- Clear `asc.token` from browser storage when switching environment-provided test tokens. Restart Vite after changing `VITE_API_TOKEN`.
- `VITE_` variables are browser-visible and may be embedded in a build. This is a development-only token mechanism, not production authentication. Never expose RSA private keys, the JWE encryption key or database credentials to the browser. Build without embedding real test credentials in distributable assets; agree the required runtime token transport with the Docker owner.

Example local PowerShell startup from `frontend/` (does not print the token):

```powershell
$line = Get-Content ..\backend\.env.tokens |
    Where-Object { $_ -match '^TOKEN_ADMIN=' } |
    Select-Object -First 1
if (-not $line) { throw 'TOKEN_ADMIN not found' }
$env:VITE_API_TOKEN = ($line -split '=', 2)[1].Trim()
npm run dev
```

## 3. Master endpoints

### 3.1 Resource paths and permissions

All paths below are relative to `/api/v1`.

| Resource path | Permission prefix | Implementation scope |
|---|---|---|
| `/establishments` | `configuration.establishments` | Persona 1 — implemented |
| `/emission-points` | `configuration.emission_points` | Persona 1 — implemented |
| `/pos-terminals` | `configuration.pos_terminals` | Team contract; verify owner's implementation |
| `/warehouses` | `configuration.warehouses` | Team contract; verify owner's implementation |
| `/sri-document-sequences` | `configuration.sequences` | Team contract; verify owner's implementation |
| `/document-sequences` | `configuration.sequences` | Team contract; verify owner's implementation |

### 3.2 Common operations

| Method and path | Purpose | Required action suffix | Success |
|---|---|---|---|
| GET `/resource` | Paginated list | `.read` | 200 |
| GET `/resource/{id}` | Detail | `.read` | 200 |
| POST `/resource` | Create | `.create` | 201 |
| PUT `/resource/{id}` | Update | `.update` | 200 |
| PATCH `/resource/{id}/status` | Change state, where supported | `.update` | 200 |
| DELETE `/resource/{id}` | Logical deletion, where supported | `.delete` | 200 |
| PATCH `/resource/{id}/adjust` | Adjust sequence counter (sequence resources only; team contract) | `.adjust` | 200 |

The first six operations are implemented for establishments and emission points. All require the corresponding read permission in addition to the action permission and module access. No DELETE endpoint is authorized for either sequence resource in the group contract.

For the two implemented masters:

- POST, PUT and PATCH return the resource representation; POST creates an active record.
- PATCH `/resource/{id}/status` accepts `{"isActive": false}` or `{"isActive": true}`.
- DELETE returns HTTP 200 with `{"deleted": true}`. It is implemented as an SQL UPDATE of deletion and update audit fields, never an SQL DELETE. The record remains physically present and is excluded from API reads regardless of its `isActive` value.
- A missing, deleted or other-company resource is not available through the authenticated resource endpoint (404 when authorized to perform the operation).
- PUT preserves the resource ID and company ownership. UI confirmation is required before state changes and logical deletion.

For the remaining masters, preserve the sequence adjustment rule: counters cannot be changed through ordinary PUT to bypass `.adjust`. Confirm their exact response payloads and state transitions with the responsible developers.

## 4. Pagination, search and sorting

### 4.1 Implemented wire contract

Example:

```http
GET /api/v1/establishments?page=0&size=20&search=001&status=ACTIVE&sortBy=code&direction=ASC
```

| Parameter | Implemented convention for both Persona 1 masters |
|---|---|
| `page` | Zero-based; default 0; nonnegative |
| `size` | Default 20; range 1–100 |
| `search` | Trimmed, case-insensitive substring search by code or name; default empty; max 150 characters |
| `status` | `ALL`, `ACTIVE`, `INACTIVE`; default `ALL` |
| `sortBy` | Allowlisted field; default `code` |
| `direction` | `ASC` or `DESC`; default `ASC` |
| `establishmentId` | Optional UUID filter, emission points only |

Sortable fields: establishments — `code`, `name`, `isMain`, `isActive`; emission points — `code`, `name`, `isActive`. Sorting uses ID as a stable tie-break. Pagination and total count use the same server-side filters. Malformed parameter types receive HTTP 400; unsupported query values are rejected by query validation. Confirm the precise error-code mapping for invalid query values during integration.

Example empty page (HTTP 200):

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "total": 0,
  "totalPages": 0
}
```

Example emission point filter (illustrative UUID):

```http
GET /api/v1/emission-points?establishmentId=11111111-1111-4111-8111-111111111111&status=ALL&page=0&size=20
```

### 4.2 Frontend compatibility

The shared TypeScript `createResourceClient<T>()` adapts the backend page envelope (`items`, `total`) to the frontend envelope (`content`, `totalElements`) and preserves `page`, `size`, `totalPages`. The frontend query property `sort` is serialized as `sortBy`; `direction`, `status`, `search` and `establishmentId` are passed as query parameters. The implemented masters do not expose an `includeDeleted` listing option.

`changeStatus(id, isActive)` targets `PATCH /{id}/status`; the existing generic `patch()` method is kept for compatibility. The current `remove()` client does not consume the deletion response body.

The two pages use server-side filtering and sorting, with 10 records per page. The emission point selector retrieves the establishment list in pages (up to 100 per request), and only active establishments may be selected for new or changed references.

These wire conventions replace the preliminary `sort=code,asc`, `totalElements` and default active-only listing. The remaining four masters must adopt or explicitly adapt their contracts before group integration. POS `MAINTENANCE`, sequence-specific searchable fields and sortable columns remain subject to the owner's implementation.

## 5. DTO fields and business rules

### 5.1 Establishments — implemented

Database table: `tenant_risoflin.establishments`.

| Create/update field | Type | Validation |
|---|---|---|
| `code` | string | Exactly three digits, `001`–`999`; unique per company among non-deleted records |
| `name` | string | Required, trimmed, 1–150 characters |
| `address` | string | Required, nonblank |
| `phone` | string or null | Optional; maximum 20 characters; blank normalized to null |
| `isMain` | boolean | Required; at most one headquarters per company among non-deleted records, including inactive records |

Example POST or PUT payload:

```json
{
  "code": "001",
  "name": "Matriz",
  "address": "Example address",
  "phone": null,
  "isMain": true
}
```

Example resource representation:

```json
{
  "id": "11111111-1111-4111-8111-111111111111",
  "code": "001",
  "name": "Matriz",
  "address": "Example address",
  "phone": null,
  "isMain": true,
  "isActive": true
}
```

`isMain` maps to `is_main`; `isActive` maps to `is_active`. `isHeadquarters` is not the implemented JSON field. Duplicate codes return 409; a second headquarters returns 422. A headquarters is not automatically created and is a company-level property, not a user-level property. Status changes use the separate status endpoint.

### 5.2 Emission points — implemented

Database table: `tenant_risoflin.emission_points`.

| Create/update field | Type | Validation |
|---|---|---|
| `establishmentId` | UUID string | Required; reference must exist, belong to the authenticated company, be active and not deleted |
| `code` | string | Exactly three digits, `001`–`999`; unique per establishment among non-deleted records |
| `name` | string | Required, trimmed, 1–100 characters |

Example POST or PUT payload:

```json
{
  "establishmentId": "11111111-1111-4111-8111-111111111111",
  "code": "001",
  "name": "Main emission point"
}
```

Example resource representation:

```json
{
  "id": "22222222-2222-4222-8222-222222222222",
  "establishmentId": "11111111-1111-4111-8111-111111111111",
  "code": "001",
  "name": "Main emission point",
  "isActive": true
}
```

`code` maps to `emission_point_code`; `establishmentId` maps to `establishment_id`. The same code may exist in different establishments. A duplicate within the same establishment returns 409. An unavailable parent reference returns 422. Updating an emission point may change its parent only to a valid reference; reactivation also checks that its parent is available.

### 5.3 Persistence and audit — implemented masters

- Use UUIDs and existing database constraints. Creation/update/state/deletion operations run transactionally with named JDBC parameters.
- The two repositories use the same company-scoped PostgreSQL advisory transaction lock for cooperating writes and perform business uniqueness checks within the transaction. Existing partial unique indexes protect non-deleted codes. The single-headquarters rule also uses a transactional check; no schema change was introduced.
- On creation, set `created_at`, `created_by`, `updated_at`, `updated_by`; on modification and status changes, update `updated_at` and `updated_by`. On logical deletion, set `deleted_at`, `deleted_by` and the update audit fields. Actor is the authenticated username; times are generated by the server/database operation.
- IDs, company ownership and audit fields are not writable through the DTOs. Standard response representations do not expose audit columns.
- The current reference check prevents saving or reactivating an emission point with an unavailable parent. A cross-master policy for deactivating/deleting a parent that already has dependent records (block, cascade, or another agreed rule) has not been certified; no cascade is implemented in these two repositories.

### 5.4 Remaining masters — proposed group DTOs

The following are retained from v0.1 as coordination proposals, not verified implementations by Persona 1.

| Resource | Proposed create/update fields |
|---|---|
| pos-terminals | `emissionPointId`, `code`, `name`, `status` |
| warehouses | `establishmentId`, `code`, `name`, `address`, `costCenterId`, `isMain` |
| sri-document-sequences | `emissionPointId`, `documentTypeId`, `currentNumber` |
| document-sequences | `documentType`, `establishmentId`, `prefix`, `padding`, `resetPolicy`, `nextNumber` |

- POS status: `ACTIVE`, `INACTIVE`, `MAINTENANCE`.
- SRI sequences: one per emission point/document type; current counter 0–999999999; adjustment requires `.adjust`.
- Internal sequences: optional establishment; reset policy `NEVER`, `YEARLY`, `MONTHLY`; adjusting next number requires `.adjust`. Confirm bounds and database constraints.
- Warehouses: one main warehouse per establishment; optional cost center must be valid for the company when supplied.
- Public catalogs are read-only. Agree lookup endpoints and their permissions with the responsible developers.

Current reference-lookup limitation: the emission point UI uses the establishments listing endpoint and therefore needs `configuration.establishments.read` to select a parent. A token without this permission can still access emission points when independently authorized, but the UI disables creation because it cannot load the selector. Do not grant unrelated permissions to bypass this; agree a least-privilege lookup contract. When establishment labels cannot be loaded, the UI falls back to displaying the parent UUID.

## 6. Errors

The backend uses `application/problem+json`, `ErrorCode`, `Problems`, `ProblemWriter` and `GlobalExceptionHandler`. Clients use the HTTP status and machine-readable `code` for decisions, not the English detail text.

Illustrative response (optional trace ID shown):

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "Establishment code already exists",
  "instance": "/api/v1/establishments",
  "code": "CONFLICT",
  "traceId": "example-trace-id"
}
```

| HTTP | Error code / category | Meaning |
|---|---|---|
| 400 | `VALIDATION_FAILED` / malformed request | Invalid JSON, incorrect data type or malformed parameter |
| 401 | `UNAUTHORIZED` / `TOKEN_EXPIRED` | Missing, invalid, altered or expired token |
| 403 | `FORBIDDEN` | Insufficient authorization; CORS may separately reject an origin |
| 404 | `NOT_FOUND` | Resource not available in the authenticated company |
| 409 | `CONFLICT` | Duplicate code or data conflict |
| 422 | `UNPROCESSABLE_ENTITY` | Invalid business data or rule, e.g. duplicate headquarters or unavailable parent |
| 500 | `INTERNAL_ERROR` | Unexpected internal error; generic safe message |

The exact error code for each malformed input or token failure is determined by the implemented error handler. The client can consume an optional `errors` map such as `{"code": ["Code must contain three digits"]}` when the backend provides field-level errors. Domain exceptions may provide only a general `detail` instead. The frontend validates required fields and lengths locally and maps duplicate-code responses to the code field. No SQL details, secrets or stack traces should appear in public responses. Trace IDs and field errors are optional; a CORS rejection may not use the JSON problem envelope.

## 7. Open integration decisions

- Confirm the remaining four masters' DTOs, paths, state fields, sort/filter conventions, lookup paths and response envelopes against their actual implementations. Review shared `apiClient.ts`, `types.ts`, routing and permission changes before merging.
- Confirm company-module entitlement resolution independently of grants and the semantics of null-company roles. Test company isolation using authorized test fixtures; do not modify another group's data.
- Agree the parent deactivation/deletion policy across establishments, emission points, POS, warehouses and sequences. Agree a least-privilege reference lookup for users lacking parent-master read permissions.
- Confirm Docker runtime token transport with the responsible teammate, including the assignment's backend `.env` startup configuration, CORS and same-origin proxy. The current Vite mechanism is only for local development. The backend must continue to reject direct calls without a token.
- Review final Maven verification, frontend production build without embedded credentials, automated/regression checks and merge results. Preserve template naming and structure.

## 8. Minimum integration checks and current status

### 8.1 Token matrix

Expected and manually exercised in local backend/frontend tests according to the Persona 1 development report. POST refers to an intentionally invalid body so no extra records are created; 422 means the request passed authorization and reached business validation.

| Token | Session | Establishments GET | Establishments invalid POST | Emission points GET | Emission points invalid POST |
|---|---:|---:|---:|---:|---:|
| ADMIN | 200 | 200 | 422 | 200 | 422 |
| EDITOR | 200 | 200 | 422 | 200 | 422 |
| READER | 200 | 200 | 403 | 200 | 403 |
| NO_PERMISSIONS | 200 | 403 | 403 | 403 | 403 |
| NO_READ | 200 | 403 | 403 | 200 | 422 |
| EXPIRED | 401 | 401 | 401 | 401 | 401 |
| TAMPERED | 401 | 401 | 401 | 401 | 401 |

`NO_READ` omits establishments read permission; it does not imply the absence of emission points read permission. Editor cannot logically delete either master; reader can consult but cannot mutate. No-permission sessions retain access to the session endpoint only as far as the protected configuration resources are concerned. Expired/altered tokens block the frontend session. The frontend `NO_READ` reference-selector limitation is described in section 5.4.

### 8.2 Persona 1 delivery status

| Component / check | Status |
|---|---|
| JWE/RS256 authentication filter, database-backed permissions and session | Implemented; local token tests reported successful |
| Seven-token generator and local test configuration | Implemented |
| Shared JDBC CRUD pattern, pagination, error handling, logical deletion and audit | Implemented for both assigned masters |
| Establishments backend and frontend | Implemented; local functional tests reported successful |
| Emission points backend and frontend | Implemented; local functional tests reported successful |
| Frontend session, restricted navigation and action permissions | Implemented; all seven token scenarios reported successful |
| Documentation | Updated in this version |
| Full automated test evidence, cross-company isolation and concurrency verification | Verify in final review; not certified by manual-test reports |
| Integration of all six masters, Docker images and final merge to `main` | Pending group verification |

Before delivery, run/review the final builds and regression tests, verify 400/401/403/404/409/422 responses, company isolation, audit values, logical deletion, duplicate handling, active-reference rules, server-side filters/pagination/sorting, responsive layouts and the complete Docker startup using the existing database. Use only designated test data for mutations. Share test tokens and keys exclusively through the authorized delivery channel, never through Git.
