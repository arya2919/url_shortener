# API reference

Base URL: `http://localhost:8080`. JSON timestamps are UTC ISO-8601. Swagger UI: `/swagger-ui/index.html`.

## Authentication

### `POST /api/v1/auth/register`

Request: `{"email":"arya@example.com","password":"StrongPassword123!"}`

Returns `201` and `{ "token": "…", "tokenType": "Bearer", "expiresIn": 3600 }`. Passwords require at least 12 characters, are BCrypt hashed, and are never returned.

### `POST /api/v1/auth/login`

Accepts the same email/password fields and returns a bearer JWT. Invalid credentials return `401`.

Use `Authorization: Bearer <token>` for all URL management and stats endpoints.

## URL management

### `POST /api/v1/urls`

Request:

```json
{
  "longUrl": "https://example.com/some/path",
  "customAlias": "optional-link",
  "expiresAt": "2026-12-31T23:59:59Z"
}
```

`customAlias` and `expiresAt` are optional. Only valid HTTP(S) URLs up to 2048 characters are accepted. Aliases are case-sensitive, 3–32 characters, and allow letters, digits, `_`, and `-`. Reserved aliases include `api`, `admin`, `login`, `register`, `health`, `metrics`, `swagger`, `swagger-ui`, `favicon.ico`, and `actuator`.

Returns `201` with `shortCode`, `shortUrl`, `longUrl`, `createdAt`, `expiresAt`, and `active`. A duplicate alias returns `409`.

### `GET /api/v1/urls?page=0&size=20`

Lists the authenticated user's links newest first. `size` must be 1–100. Response uses Spring's paged JSON representation with URL fields per item.

### `DELETE /api/v1/urls/{code}`

Soft-deactivates a URL owned by the current user and evicts its Redis entry. Returns `204`; records are retained for analytics/audit.

## Redirect and analytics

### `GET /{code}`

Returns `302 Found` with a `Location` header. Unknown codes return `404`; inactive or expired links return `410`. Click events are published asynchronously, so analytics are eventually consistent. A Redis outage falls back to PostgreSQL for redirect resolution.

### `GET /api/v1/urls/{code}/stats`

Requires the owning user's JWT. Example:

```json
{
  "shortCode": "optional-link",
  "totalClicks": 2,
  "dailyClicks": [
    {"date": "2026-09-27", "count": 1},
    {"date": "2026-09-28", "count": 1}
  ]
}
```

Stats may lag redirects while the stream worker processes its batch. `/actuator/health`, `/actuator/info`, and `/actuator/prometheus` provide operations endpoints.
