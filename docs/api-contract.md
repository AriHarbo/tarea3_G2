# ASC WEB — Tarea 3 / G2 — API contract

**Status:** proposed integration contract (v0.1). Review with the team before implementation. Public API field names below are proposals, not assertions about SQL column names. Database mappings, field lengths, nullability and state transitions must be checked against the existing schema.

## 1. General conventions

- Base path: `/api/v1`. JSON requests and responses; UTF-8.
- JSON properties use camelCase; database columns retain snake_case. Identifiers and comments in source code are in English. Identifiers are serialized according to their database type (UUIDs as strings).
- Dates/timestamps in ISO 8601; audit timestamps set by the server. Audit actor comes from authenticated context, never from the client.
- Existing database `asc_dev_2`; tenant schema `tenant_risoflin`. JDBC with named parameters; no migrations or schema modifications. `ddl-auto: none` or `validate`.
- All master operations use the authenticated company. Ignore client-provided companyId, company_id, user or permissions as authorization input. Never use a client-provided tenant as a SQL identifier.
- Trim text before validation. Validate references against the authenticated company and require active, non-deleted references. SQL ORDER BY must use a fixed allowlist, not concatenated user input.

## 2. Authentication and session

Protected API requests use `Authorization: Bearer <JWE>`. The token contains a signed RS256 JWT encrypted as JWE. The backend decrypts it, validates the allowed algorithms, signature, issuer `ascweb`, scope `TENANT`, tenant `risoflin`, expiration and required claims, and checks the user/company and authorization against the database. Effective permissions and modules are restricted to the intersection of signed claims and current database grants. A role without a company must not be treated as global until its semantics are confirmed.

The signed claims follow the assignment: `iss`, `scope`, `sub`, `username`, `jti`, `iat`, `exp`, `tenant`, `company_id`, `permissions`, `modules`. Do not trust arbitrary request fields for any of these values. Private signing key and JWE key remain server-side. No login or token refresh is implemented for this task.

`GET /api/v1/session` — returns 200 for an authenticated session, including sessions with zero permissions. Resource-specific endpoints still require their read/action permissions. Proposed response:

```json
{
  "username": "example-user",
  "modules": ["configuration"],
  "permissions": ["configuration.establishments.read"]
}
```

The response exposes only UI-required context, not decrypted identifiers, private keys or the token. The frontend blocks options without `read` and disables action buttons without permission. Backend authorization is always enforced independently.

Test configuration: `backend/.env` holds one active `TEST_TOKEN` and the JWE key; `backend/.env.tokens` contains the seven test tokens (admin, editor, reader, no permissions, no read permission, expired, altered). Keys and real credentials must not be committed. The exact test-only startup mechanism must be agreed with the frontend/Docker owners. One possible option is a local frontend reverse proxy that attaches the configured token when forwarding browser API requests, while the backend itself still rejects requests without a bearer token. This is not a production authentication mechanism. Do not expose signing or encryption keys to the browser. Confirm the JWE algorithm/key encoding and RSA key configuration together.

## 3. Master endpoints

Proposed resource paths and permission prefixes:

| Resource path | Permission prefix |
|---|---|
| `/establishments` | `configuration.establishments` |
| `/emission-points` | `configuration.emission_points` |
| `/pos-terminals` | `configuration.pos_terminals` |
| `/warehouses` | `configuration.warehouses` |
| `/sri-document-sequences` | `configuration.sequences` |
| `/document-sequences` | `configuration.sequences` |

For each resource (prepend `/api/v1`):

| Method and path | Purpose | Permission suffix | Success |
|---|---|---|---|
| GET `/resource` | Paginated list | `.read` | 200 |
| GET `/resource/{id}` | Detail | `.read` | 200 |
| POST `/resource` | Create | `.create` | 201 |
| PUT `/resource/{id}` | Update | `.update` | 200 |
| DELETE `/resource/{id}` | Logical deletion only | `.delete` | 200 |
| PATCH `/resource/{id}/status` | Change state (where supported) | `.update` | 200 |
| PATCH `/resource/{id}/adjust` | Adjust sequence counter (sequence resources only) | `.adjust` | 200 |

Require read access to a resource in addition to any required mutation permission, so a token lacking read cannot access that resource. No DELETE endpoint for either sequence resource: G2's specific matrix does not grant `sequences.delete`. HTTP DELETE for other resources means an SQL UPDATE of deletion audit fields, never SQL DELETE. Deleted records are excluded from normal reads; inactive records remain visible under the appropriate state filter. Return 404 for missing/deleted/other-company records. PUT must not modify record IDs or company ownership. Sequence counters cannot be changed through ordinary PUT to bypass adjust permission. UI asks for confirmation before deletion, state changes and sequence adjustments.

## 4. Pagination, search and sorting

Example: `GET /api/v1/establishments?page=0&size=20&search=001&status=active&sort=code,asc`

| Parameter | Proposed convention |
|---|---|
| page | Zero-based, default 0 |
| size | Default 20, maximum 100 |
| search | Trimmed text; case-insensitive code/name search when those fields exist |
| status | `active`, `inactive`, `all` (default `active` for resources with active state). State-less resources omit it. POS MAINTENANCE remains distinguishable and is included in `all`. |
| sort | `field,asc` or `field,desc`; field allowlisted per resource; stable tie-break by ID |

For resources without code/name (e.g. some sequences), agree relevant searchable fields and sortable columns. Invalid query types/unsupported sort or status parameters return 400. Empty results return 200 with `items: []`. Pagination and count are computed server-side with the same filters.

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

## 5. Proposed DTO fields and business rules

| Resource | Create/update payload fields (subject to schema verification) |
|---|---|
| establishments | `code`, `name`, `address`, `phone`, `isHeadquarters` |
| emission-points | `establishmentId`, `code`, `name` |
| pos-terminals | `emissionPointId`, `code`, `name`, `status` |
| warehouses | `establishmentId`, `code`, `name`, `address`, `costCenterId`, `isMain` |
| sri-document-sequences | `emissionPointId`, `documentTypeId`, `currentNumber` |
| document-sequences | `documentType`, `establishmentId`, `prefix`, `padding`, `resetPolicy`, `nextNumber` |

Responses include `id` and the applicable resource fields, plus state if present. Example create request (proposed field names):

```json
{
  "code": "001",
  "name": "Matriz",
  "address": "Example address",
  "phone": "Example phone",
  "isHeadquarters": true
}
```

- Establishment code: three digits, 001–999; unique within company. Only one headquarters per company.
- Emission point code: three digits; unique per establishment; parent establishment must be active and in the same company.
- POS status: `ACTIVE`, `INACTIVE`, `MAINTENANCE`.
- SRI sequences: one per emission point/document type; current counter 0–999999999; adjustment requires `.adjust`.
- Internal sequences: establishment optional; reset policy `NEVER`, `YEARLY`, `MONTHLY`; adjusting next number requires `.adjust`. Validate bounds and database constraints.
- Warehouses: only one main warehouse per establishment; optional cost center must be valid for the company if supplied.
- For all resources: use existing uniqueness constraints and transactions; do not rely on a non-atomic pre-check alone for concurrent writes. Determine safe locking if existing constraints do not enforce a business rule.
- Lookup endpoints for establishments, emission points, SRI document types and cost centers: agree exact paths/permissions with team; only active, authorized references; public catalogs are read-only. Do not grant general access to another module just to implement lookups.

## 6. Errors

Existing template uses `application/problem+json`, `ErrorCode`, `Problems`, `ProblemWriter` (filters) and `GlobalExceptionHandler` (MVC). Clients branch on `code`, never on English `detail`.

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

| HTTP | code | Meaning |
|---|---|---|
| 400 | VALIDATION_FAILED | Malformed JSON, incorrect data type or request parameters |
| 401 | UNAUTHORIZED / TOKEN_EXPIRED | Missing, invalid, tampered or expired token |
| 403 | FORBIDDEN | Missing permission |
| 404 | NOT_FOUND | Record not found in authenticated company |
| 409 | CONFLICT | Duplicate code or existing-data conflict |
| 422 | UNPROCESSABLE_ENTITY | Valid request structure but invalid business data/rule |
| 500 | INTERNAL_ERROR | Unexpected error; generic safe message |

Validation errors can include `errors: {"code": ["Code must contain three digits"]}`. Adapt Bean Validation handler to return 422 and the matching code when body fields fail data/business validation; malformed requests remain 400. No SQL details, secrets or stack traces in responses. Trace ID may be absent if no trace context is available.

## 7. Open integration decisions

- Confirm exact SQL columns/types/constraints for all six masters and permission tables, and identify the designated G2 company and three test users. Confirm database-backed module authorization source and semantics of null-company role assignments.
- Confirm DTO names, state fields, reference lookup paths and permissions with all three developers; adjust this document before consumers depend on them.
- Confirm test-token startup transport and how the frontend proxy receives only the opaque test token, if using that approach; ensure direct backend calls without credentials return 401.
- Confirm actual JDK/dependency availability and run Maven tests; the template's declared versions are not a verified build.
- Preserve `NotationExample` and existing package organization (`api`, `application`, `domain`, `infrastructure`).

## 8. Minimum integration checks

Test all seven tokens, direct API calls, read/action permission enforcement, company isolation, audit fields, logical deletion, duplicates, business rules, server-side pagination/filter/sort, malformed input, and responsive UI. Test Docker startup with the two exported images and existing database. The designated test tokens and keys are shared only through the authorized delivery channel, not source control.
