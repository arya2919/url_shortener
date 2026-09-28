# Design decisions

* **Sequence + Base62:** collision-free IDs with a unique database constraint and no random-code retry loop. Codes are predictable; use random codes or a reversible scrambling/Hashids-like layer if enumeration becomes a concern.
* **302 redirects:** browsers and intermediaries are less likely to permanently cache the destination, allowing service-side analytics and deactivation to take effect on later requests. Redirects may be cached briefly by clients, so this is not a guarantee of every click being observed.
* **Redis Streams:** the cache already requires Redis and Streams provide a compact local event path. Kafka becomes reasonable when throughput, retention, replay, or independent consumer operations justify added infrastructure.
* **Negative cache:** absent short codes are cached for 60 seconds to protect PostgreSQL from repeated invalid lookups.
* **At-least-once analytics:** consumer group read → aggregate/upsert transaction commit → XACK. `XAUTOCLAIM` recovers stale pending records. A crash after commit and before ACK can cause a repeated increment; this is at-least-once, not exactly-once, so duplicate click increments are possible.
* **URL cache TTL:** capped at 24 hours and bounded by remaining URL lifetime. Deactivation evicts cached entries.
* **Security and abuse:** passwords are BCrypt hashed, JWT secrets are environment supplied, and ownership is checked. Add rate limits, suspicious-creation throttles/CAPTCHA, phishing scanning, and malicious URL review before public exposure.
