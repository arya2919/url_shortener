# Capacity estimate (assumptions, not measurements)

Assume 10 million new URLs per month, a 100:1 read/write ratio, 2.6 million seconds per month, and roughly 500 bytes per URL before indexes and storage overhead.

* Writes: 10M / 2.6M ≈ 4 per second.
* Redirects: 10M × 100 = 1B per month; 1B / 2.6M ≈ 385 per second average.
* 3× peak assumption: approximately 1,200 redirects per second.
* Five-year logical URL payload: 10M × 12 × 5 × 500 bytes ≈ 300 GB, excluding indexes, WAL, replicas, and filesystem overhead.

At this request profile, hot-key distribution matters more than the average. Redis memory depends on the active cache working set, URL length, allocator overhead, and expiry—not just URL rows. PostgreSQL can scale up initially, then use read replicas for miss/read-heavy traffic; URLs should remain indexed by unique short code, owner, and expiry. At higher data volumes, partition `click_stats` by day/month and retain aggregates by policy. Redis Cluster can expand cache capacity and throughput. API instances are stateless and scale horizontally behind NGINX. PostgreSQL sequence allocation is centralized in this implementation; range allocation can reduce sequence coordination if write throughput becomes material. Cache stampede controls (request coalescing or stale-while-revalidate) are future work.
