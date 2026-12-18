# 🔗 URL Shortener at Scale

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/) [![Spring Boot](https://img.shields.io/badge/Spring_Boot-3-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot) [![CI](https://github.com/arya2919/url_shortener/actions/workflows/ci.yml/badge.svg)](https://github.com/arya2919/url_shortener/actions/workflows/ci.yml) [![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

A multi-module Java 21 / Spring Boot service demonstrating URL creation and 302 redirects, PostgreSQL persistence, Redis cache-aside, JWT authentication, and asynchronous click analytics with Redis Streams.

## Architecture

```mermaid
flowchart LR
  Client --> NGINX
  NGINX --> API1[API 1]
  NGINX --> API2[API 2]
  API1 --> Redis[(Redis cache and stream)]
  API2 --> Redis
  API1 --> DB[(PostgreSQL)]
  API2 --> DB
  Redis --> Worker[Analytics worker]
  Worker --> DB
  Prometheus --> API1
  Prometheus --> API2
  Prometheus --> Worker
  Grafana --> Prometheus
```

See [architecture](docs/architecture.md), [design decisions](docs/design-decisions.md), and [capacity estimation](docs/capacity-estimation.md).

## Highlights

* PostgreSQL sequence IDs encoded as Base62; custom case-sensitive aliases and uniqueness constraints.
* Redis cache-aside, 24-hour maximum expiration-aware TTL, negative cache, and database fallback when Redis is unavailable.
* JWT auth with BCrypt, URL expiration, soft deletion, ownership checks, and bounded pagination.
* Non-blocking click publishing to Redis Streams; consumer groups aggregate by UTC day, commit upserts before ACK, and reclaim stale pending events with `XAUTOCLAIM`.
* Docker Compose with PostgreSQL 16, Redis 7, two API instances, NGINX, worker, Prometheus, and provisioned Grafana dashboard.
* Actuator, Micrometer, OpenAPI/Swagger UI, JUnit, Testcontainers dependencies, GitHub Actions, and k6 scripts.

## Run locally

Prerequisites: Docker Compose, Java 21, Maven 3.9+, and (for load tests) k6. Copy `.env.example` to `.env` and replace the example values. `JWT_SECRET` must be at least 32 bytes.

```bash
cp .env.example .env
# Edit .env with private values
docker compose up --build
```

Entry points: API via NGINX at <http://localhost:8080>, Prometheus at <http://localhost:9090>, Grafana at <http://localhost:3000> (admin / `GRAFANA_PASSWORD`). Swagger UI is <http://localhost:8080/swagger-ui/index.html>. Health is <http://localhost:8080/actuator/health>.

For local Maven validation, `mvn clean verify` builds both modules and runs tests. Compose publishes only NGINX, Prometheus, and Grafana ports; service/database/cache ports remain on the Compose network.

## API

All timestamps are UTC ISO-8601. Custom aliases are case-sensitive and must match `[A-Za-z0-9_-]{3,32}`; reserved names include `api`, `admin`, `login`, `register`, `health`, `metrics`, `swagger`, `swagger-ui`, `favicon.ico`, and `actuator`.

| Method | Path | Auth | Description |
|---|---|---:|---|
| POST | `/api/v1/auth/register` | No | Create account and return JWT |
| POST | `/api/v1/auth/login` | No | Authenticate and return JWT |
| POST | `/api/v1/urls` | Yes | Create short URL |
| GET | `/api/v1/urls?page=0&size=20` | Yes | List own URLs newest first (size max 100) |
| DELETE | `/api/v1/urls/{code}` | Yes | Soft-deactivate own URL |
| GET | `/api/v1/urls/{code}/stats` | Yes | Eventually consistent daily click counts |
| GET | `/{code}` | No | 302 redirect, 404 unknown, 410 inactive/expired |

Validation errors return structured JSON; stack traces and database messages are not exposed. URLs must be valid HTTP(S), at most 2048 characters. Expiry must be in the future.

### Example requests

```bash
curl -X POST http://localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"arya@example.com","password":"StrongPassword123!"}'
curl -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"arya@example.com","password":"StrongPassword123!"}'
curl -X POST http://localhost:8080/api/v1/urls -H 'Authorization: Bearer TOKEN' -H 'Content-Type: application/json' \
  -d '{"longUrl":"https://example.com","customAlias":"my-link"}'
curl -i http://localhost:8080/my-link
curl http://localhost:8080/api/v1/urls/my-link/stats -H 'Authorization: Bearer TOKEN'
```

## Redirect and analytics behavior

Redirects use **302**, which discourages permanent browser/intermediary caching and lets later requests observe deactivation and service-side analytics. The handler checks Redis first; a miss reads PostgreSQL and fills cache. A negative cache hit returns 404. If Redis is unavailable, PostgreSQL remains the redirect fallback and cache errors are metered. Click publication runs asynchronously; if Redis is down, analytics events may be lost while redirects continue. This is an explicit reliability trade-off, not guaranteed delivery.

The worker uses `XREADGROUP`, aggregates up to 500 events per batch, commits PostgreSQL upserts, then `XACK`s. `XAUTOCLAIM` recovers old pending messages after worker failure. This provides at-least-once processing. A crash between DB commit and ACK may double count on replay. Stats are eventually consistent.

## Tests and CI

```bash
mvn clean verify
```

Unit tests cover Base62 and URL validation. The Maven setup includes PostgreSQL and Redis Testcontainers dependencies for integration tests; CI runs `mvn verify` on Docker-capable GitHub-hosted runners. The local environment used to author this project did not have Docker available, so a full Compose/Testcontainers end-to-end run remains unverified.

## k6 load testing

Create a URL and set `SHORT_CODE` and (for writes) `TOKEN` from your own run:

```bash
k6 run -e BASE_URL=http://localhost:8080 -e SHORT_CODE=my-link loadtest/redirect-test.js
k6 run -e BASE_URL=http://localhost:8080 -e TOKEN=... loadtest/create-test.js
k6 run -e BASE_URL=http://localhost:8080 -e SHORT_CODE=my-link -e TOKEN=... loadtest/mixed-test.js
```

The redirect workload is read-heavy; mixed workload targets roughly 99 reads per write. Run against explicitly documented deployment configurations to compare no-cache (disable Redis externally), Redis with one API, and Redis with two APIs behind NGINX. **Performance measurements:**

| Scenario | Throughput | p95 | p99 | Cache hit rate |
|---|---|---|---|---|
| No cache | Not measured yet | Not measured yet | Not measured yet | N/A |
| Redis, 1 API | Not measured yet | Not measured yet | Not measured yet | Not measured yet |
| Redis, 2 APIs | Not measured yet | Not measured yet | Not measured yet | Not measured yet |

## Failure checks

* **Redis outage:** stop Redis and request a known code. It should resolve from PostgreSQL; click events can fail and the failure metric/log records this. Restart Redis and subsequent cache fills resume.
* **Worker crash:** pending entries remain in the consumer group. Restart a worker after the claim idle threshold; `XAUTOCLAIM` makes them available. Verify aggregate stats after processing and account for possible replay increments.

These operational checks are documented but were not executable in the current environment because Docker is unavailable.

## Results

No throughput, latency, cache-hit, or coverage results are claimed before running the benchmark and test environment. See [capacity assumptions](docs/capacity-estimation.md); those are estimates, not observed production facts.

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
