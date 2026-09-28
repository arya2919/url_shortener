# Architecture

```mermaid
flowchart LR
  C[Client] --> N[NGINX load balancer]
  N --> A1[API instance 1]
  N --> A2[API instance 2]
  A1 --> P[(PostgreSQL 16)]
  A2 --> P
  A1 --> R[(Redis 7 cache and Streams)]
  A2 --> R
  R --> W[Analytics worker consumer group]
  W --> P
  Pr[Prometheus] -. scrape .-> A1
  Pr -. scrape .-> A2
  Pr -. scrape .-> W
  G[Grafana] --> Pr
```

Redirects use Redis cache-aside, fall back to PostgreSQL on cache miss or Redis failure, then enqueue a click event asynchronously. The worker aggregates events per code and UTC day and acknowledges the stream only after the database transaction commits.
